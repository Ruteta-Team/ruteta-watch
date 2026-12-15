package cat.ruteta.watch.recording

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DataTypeAvailability
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseState
import androidx.health.services.client.data.ExerciseTrackedStatus
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import cat.ruteta.watch.MainActivity
import cat.ruteta.watch.data.ActivityRepository
import cat.ruteta.watch.data.RouteDatabase
import cat.ruteta.watch.data.toSport
import cat.ruteta.watch.transfer.work.RouteTransferScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

class ExerciseService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val commands = Mutex()
    private val client by lazy { HealthServices.getClient(this).exerciseClient }
    private var registered = CompletableDeferred<Unit>()
    private var listening = false
    private var ending = false
    private var routeStorageFailed = false
    private var speedSince = 0L
    private val route by lazy { RouteRecording(this, ActivityRepository(RouteDatabase.get(this))) }
    private val preferences by lazy { getSharedPreferences("exercise", MODE_PRIVATE) }

    private val callback = object : ExerciseUpdateCallback {
        /** Confirma que Health Services ha registrat el callback i desbloqueja [listen]. */
        override fun onRegistered() { registered.complete(Unit) }
        /** Propaga l'error de registre de Health Services a la corrutina que espera a [listen]. */
        override fun onRegistrationFailed(throwable: Throwable) {
            registered.completeExceptionally(throwable)
        }
        /** Rep els resums de volta de Health Services. Ruteta encara no els utilitza. */
        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) = Unit
        /**
         * Quan Health Services indica que una dada ja no està disponible, esborra l'última lectura de
         * pols o velocitat de l'estat de pantalla.
         */
        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {
            // Do not keep displaying an old instantaneous value after sensor loss.
            if (availability == DataTypeAvailability.UNAVAILABLE ||
                availability == DataTypeAvailability.UNAVAILABLE_DEVICE_OFF_BODY) {
                val old = ExerciseSession.mutable.value
                ExerciseSession.mutable.value = when (dataType) {
                    DataType.HEART_RATE_BPM -> old.copy(heartRate = null)
                    DataType.SPEED -> old.copy(speed = null)
                    else -> old
                }
            }
        }
        /**
         * Envia l'actualització de Health Services a [handleExerciseUpdate] sota el mateix mutex que
         * protegeix les ordres.
         */
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            scope.launch {
                commands.withLock { handleExerciseUpdate(update) }
            }
        }
    }

    /**
     * Actualitza les mètriques de pantalla i desa les mostres amb [RouteRecording]. Quan Health
     * Services confirma el final, neteja la marca de recuperació i atura el servei.
     */
    private suspend fun handleExerciseUpdate(update: ExerciseUpdate) {
        val state = update.exerciseStateInfo.state
        val previousPhase = ExerciseSession.mutable.value.phase
        val phase = when {
            state.isEnded -> SessionPhase.FINISHED
            state.isPaused -> SessionPhase.PAUSED
            state == ExerciseState.ACTIVE -> SessionPhase.ACTIVE
            else -> previousPhase
        }
        val updateTime = update.elapsedMillis()
        if (phase == SessionPhase.ACTIVE && previousPhase != SessionPhase.ACTIVE) {
            speedSince = if (previousPhase == SessionPhase.PAUSED) {
                maxOf(speedSince, update.transitionElapsedMillis(updateTime) ?: updateTime)
            } else speedSince
        }
        val hr = update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value
        val speed = update.latestMetrics.getData(DataType.SPEED)
            .lastOrNull { it.timeDurationFromBoot.toMillis() >= speedSince }?.value
        val distance = update.latestMetrics.getData(DataType.DISTANCE_TOTAL)?.total

        if (!routeStorageFailed) {
            var completedId: String? = null
            saveRoute { completedId = route.onExerciseUpdate(update, userFinished = ending) }
            completedId?.let { id ->
                Log.i("RutetaTransfer", "Room COMPLETED/PENDING per $id; commit confirmat.")
                try {
                    RouteTransferScheduler.send(this, id).result.await()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    // La gravació ja és durable. Una fallada d'encuament no la converteix en interrompuda.
                    Log.w("ExerciseService", "Transferència pendent d'encuar per $id.", error)
                }
            }
        }
        if (state.isEnded && routeStorageFailed) {
            saveRoute { route.markInterrupted("No s'ha pogut desar tota la ruta.") }
        }
        val old = ExerciseSession.mutable.value
        ExerciseSession.mutable.value = old.copy(
            phase = phase,
            heartRate = hr?.takeIf { it.isFinite() && it > 0 } ?: old.heartRate,
            speed = if (phase == SessionPhase.ACTIVE) speed ?: old.speed else null,
            distance = distance ?: old.distance,
            busy = if (phase != previousPhase || state.isEnded) false else old.busy,
            message = when {
                routeStorageFailed -> "No s'ha pogut desar tota la ruta."
                state.isEnded && !ending -> "L'activitat s'ha interromput."
                else -> old.message
            }
        )
        if (state.isEnded) {
            preferences.edit().remove("active").apply()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    /**
     * Executa una operació de persistència. Registra els errors perquè la sessió pugui continuar amb
     * un avís i propaga les cancel·lacions de corrutina.
     */
    private suspend fun saveRoute(block: suspend () -> Unit) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            routeStorageFailed = true
            Log.e("ExerciseService", "Unable to save exercise route", error)
        }
    }

    /**
     * Anota l'ordre al gravador abans de demanar-la a Health Services. Si falla, desfà l'ordre pendent
     * i restaura el tall temporal de velocitat.
     */
    private suspend fun requestRouteCommand(type: RouteCommand, request: suspend () -> Unit) {
        val requestedAt = SystemClock.elapsedRealtime()
        val previousSpeedSince = speedSince
        if (type == RouteCommand.RESUME) speedSince = requestedAt
        route.onCommandRequested(type, requestedAt)
        try {
            request()
        } catch (error: Exception) {
            speedSince = previousSpeedSince
            route.onCommandFailed(type)
            throw error
        }
    }

    /** Indica que el servei no admet vinculació. La interfície hi envia ordres amb intents. */
    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Comprova permisos, activa la notificació i processa l'ordre de l'intent sota el mutex. Sense
     * acció explícita, intenta recuperar una sessió.
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: RECOVER
        try {
            check(ExercisePermissions.granted(this)) { "Cal permetre ubicació, activitat física i freqüència cardíaca." }
            startNotification()
        } catch (error: Exception) {
            fail(error, true)
            return START_NOT_STICKY
        }
        scope.launch {
            commands.withLock {
                if (ExerciseSession.mutable.value.busy && action != START && action != RECOVER) return@withLock
                try {
                    when (action) {
                        START -> start(Sport.valueOf(intent?.getStringExtra("sport") ?: Sport.RUNNING.name))
                        RECOVER -> recover()
                        PAUSE -> if (ExerciseSession.mutable.value.phase == SessionPhase.ACTIVE) {
                            pending()
                            requestRouteCommand(RouteCommand.PAUSE) { client.pauseExerciseAsync().await() }
                        }
                        RESUME -> if (ExerciseSession.mutable.value.phase == SessionPhase.PAUSED) {
                            pending()
                            requestRouteCommand(RouteCommand.RESUME) { client.resumeExerciseAsync().await() }
                        }
                        END -> {
                            pending()
                            ending = true
                            requestRouteCommand(RouteCommand.FINISH) { client.endExerciseAsync().await() }
                        }
                    }
                } catch (timeout: TimeoutCancellationException) {
                    fail(IllegalStateException("El sensor no respon. Torna-ho a provar."), action == START || action == RECOVER)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    ending = false
                    fail(error, action == START || action == RECOVER)
                }
            }
        }
        // Restart only to recover an existing exercise; never silently start a fresh one.
        return START_STICKY
    }

    /**
     * Marca el flux de pantalla com a ocupat i esborra el missatge anterior mentre s'espera la
     * confirmació.
     */
    private fun pending() {
        ExerciseSession.mutable.value = ExerciseSession.mutable.value.copy(busy = true, message = null)
    }

    /**
     * Registra una sola vegada el callback a Health Services i espera fins a 15 segons la confirmació.
     */
    private suspend fun listen() {
        if (listening) return
        registered = CompletableDeferred()
        listening = true
        client.setUpdateCallback(callback)
        withTimeout(15_000) { registered.await() }
    }

    // Health Services documents these constants, but 1.1.0 marks their IntDef as library-only.
    /**
     * Comprova que l'esport, el GPS i les mètriques són compatibles. Prepara el registre local abans
     * d'iniciar l'exercici o recupera el que ja té Ruteta.
     */
    @SuppressLint("RestrictedApi")
    private suspend fun start(sport: Sport) {
        val current = client.getCurrentExerciseInfoAsync().await()
        if (current.exerciseTrackedStatus == ExerciseTrackedStatus.OWNED_EXERCISE_IN_PROGRESS) {
            recover()
            return
        }
        check(current.exerciseTrackedStatus == ExerciseTrackedStatus.NO_EXERCISE_IN_PROGRESS) {
            "Una altra app està enregistrant una activitat. Finalitza-la abans de començar."
        }
        check(getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            "Activa la ubicació del rellotge abans de començar."
        }
        val type = when (sport) {
            Sport.RUNNING -> ExerciseType.RUNNING
            Sport.HIKING -> ExerciseType.HIKING
            Sport.CYCLING -> ExerciseType.BIKING
        }
        val capabilities = client.getCapabilitiesAsync().await()
        check(type in capabilities.supportedExerciseTypes) { "Aquest tipus d'activitat no és compatible." }
        val supported = capabilities.getExerciseTypeCapabilities(type).supportedDataTypes
        val requested = setOf(DataType.HEART_RATE_BPM, DataType.SPEED, DataType.DISTANCE_TOTAL, DataType.LOCATION)
        check(requested.all { it in supported }) { "El rellotge no ofereix totes les mesures necessàries, inclosa la ubicació." }
        route.markInterrupted("No s'ha trobat l'activitat anterior a Health Services.")
        route.prepare(sport)
        routeStorageFailed = false
        speedSince = SystemClock.elapsedRealtime()
        ending = false
        ExerciseSession.mutable.value = SessionSnapshot(SessionPhase.STARTING, sport, busy = true)
        try {
            listen()
            preferences.edit().putBoolean("active", true).putString("sport", sport.name).apply()
            client.startExerciseAsync(ExerciseConfig(
                exerciseType = type,
                dataTypes = requested,
                isAutoPauseAndResumeEnabled = false,
                isGpsEnabled = true
            )).await()
        } catch (cancelled: CancellationException) {
            if (cancelled !is TimeoutCancellationException) throw cancelled
            saveRoute { route.markInterrupted("El sensor no respon.") }
            preferences.edit().remove("active").apply()
            throw cancelled
        } catch (error: Exception) {
            saveRoute { route.markInterrupted(error.message ?: "No s'ha pogut iniciar l'activitat.") }
            preferences.edit().remove("active").apply()
            throw error
        }
    }

    /**
     * Consulta Health Services per saber si Ruteta encara té un exercici en curs. Si és així, recupera
     * el registre local i torna a escoltar les actualitzacions.
     */
    @SuppressLint("RestrictedApi")
    private suspend fun recover() {
        if (listening) return
        val current = client.getCurrentExerciseInfoAsync().await()
        if (current.exerciseTrackedStatus != ExerciseTrackedStatus.OWNED_EXERCISE_IN_PROGRESS) {
            route.markInterrupted("No s'ha trobat l'activitat anterior a Health Services.")
            preferences.edit().remove("active").apply()
            ExerciseSession.mutable.value = SessionSnapshot(
                phase = SessionPhase.ERROR,
                message = "No hi ha cap activitat en curs per recuperar."
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        val sport = Sport.valueOf(preferences.getString("sport", Sport.RUNNING.name)!!)
        var recoveredSport = sport
        saveRoute { recoveredSport = route.recover(sport)?.toSport() ?: sport }
        speedSince = SystemClock.elapsedRealtime()
        ExerciseSession.mutable.value = SessionSnapshot(SessionPhase.STARTING, recoveredSport, busy = true)
        listen()
    }

    /**
     * Mostra un error a la interfície i allibera l'estat d'espera. Si l'error és terminal, atura el
     * servei.
     */
    private fun fail(error: Exception, terminal: Boolean) {
        ExerciseSession.mutable.value = ExerciseSession.mutable.value.copy(
            phase = if (terminal) SessionPhase.ERROR else ExerciseSession.mutable.value.phase,
            busy = false,
            message = error.message ?: "No s'ha pogut completar l'acció. Torna-ho a provar."
        )
        if (terminal) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    /**
     * Publica la notificació de l'activitat, que obre [MainActivity] quan es toca. Activa el tipus de
     * servei d'ubicació i, des de l'API 34, també el de salut.
     */
    private fun startNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("exercise", "Activitat en curs", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, "exercise")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Ruteta")
            .setContentText("Activitat en curs · toca per obrir")
            .setContentIntent(open).setOngoing(true).setCategory(NotificationCompat.CATEGORY_WORKOUT).build()
        val types = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0
        ServiceCompat.startForeground(this, 1, notification, types)
    }

    /** Demana a Health Services que retiri el callback i cancel·la les corrutines del servei. */
    override fun onDestroy() {
        if (listening) client.clearUpdateCallbackAsync(callback)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val START = "cat.ruteta.watch.START"
        const val PAUSE = "cat.ruteta.watch.PAUSE"
        const val RESUME = "cat.ruteta.watch.RESUME"
        const val END = "cat.ruteta.watch.END"
        const val RECOVER = "cat.ruteta.watch.RECOVER"
        /**
         * Envia una ordre al servei en primer pla i comunica a la interfície qualsevol error en
         * iniciar-lo.
         */
        fun send(context: Context, action: String, sport: Sport = Sport.RUNNING) {
            try {
                ContextCompat.startForegroundService(context,
                    Intent(context, ExerciseService::class.java).setAction(action).putExtra("sport", sport.name))
            } catch (error: Exception) {
                ExerciseSession.mutable.value = ExerciseSession.mutable.value.copy(
                    busy = false, message = error.message ?: "No s'ha pogut iniciar el servei."
                )
            }
        }
    }
}
