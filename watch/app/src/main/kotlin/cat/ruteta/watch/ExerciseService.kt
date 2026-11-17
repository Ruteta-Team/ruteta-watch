package cat.ruteta.watch

import android.app.*
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ExerciseService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val commands = Mutex()
    private val client by lazy { HealthServices.getClient(this).exerciseClient }
    private var registered = CompletableDeferred<Unit>()
    private var listening = false
    private var ending = false
    private val preferences by lazy { getSharedPreferences("exercise", MODE_PRIVATE) }

    private val callback = object : ExerciseUpdateCallback {
        override fun onRegistered() { registered.complete(Unit) }
        override fun onRegistrationFailed(throwable: Throwable) {
            registered.completeExceptionally(throwable)
        }
        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) = Unit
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
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val state = update.exerciseStateInfo.state
            val old = ExerciseSession.mutable.value
            val phase = when {
                state.isEnded -> SessionPhase.FINISHED
                state == ExerciseState.USER_PAUSED || state == ExerciseState.AUTO_PAUSED -> SessionPhase.PAUSED
                state == ExerciseState.ACTIVE -> SessionPhase.ACTIVE
                else -> old.phase
            }
            val hr = update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value
            val speed = update.latestMetrics.getData(DataType.SPEED).lastOrNull()?.value
            val distance = update.latestMetrics.getData(DataType.DISTANCE_TOTAL)?.total
            ExerciseSession.mutable.value = old.copy(
                phase = phase,
                heartRate = hr?.takeIf { it.isFinite() && it > 0 } ?: old.heartRate,
                speed = if (phase == SessionPhase.PAUSED) null else speed ?: old.speed,
                distance = distance ?: old.distance,
                busy = if (phase != old.phase || state.isEnded) false else old.busy,
                message = if (state.isEnded && !ending) "L'activitat s'ha interromput." else old.message
            )
            if (state.isEnded) {
                preferences.edit().remove("active").apply()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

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
                            client.pauseExerciseAsync().await()
                        }
                        RESUME -> if (ExerciseSession.mutable.value.phase == SessionPhase.PAUSED) {
                            pending()
                            client.resumeExerciseAsync().await()
                        }
                        END -> {
                            pending()
                            ending = true
                            client.endExerciseAsync().await()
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

    private fun pending() {
        ExerciseSession.mutable.value = ExerciseSession.mutable.value.copy(busy = true, message = null)
    }

    private suspend fun listen() {
        if (listening) return
        registered = CompletableDeferred()
        listening = true
        client.setUpdateCallback(callback)
        withTimeout(15_000) { registered.await() }
    }

    // Health Services documents these constants, but 1.1.0 marks their IntDef as library-only.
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
        val type = if (sport == Sport.RUNNING) ExerciseType.RUNNING else ExerciseType.HIKING
        val capabilities = client.getCapabilitiesAsync().await()
        check(type in capabilities.supportedExerciseTypes) { "Aquest tipus d'activitat no és compatible." }
        val supported = capabilities.getExerciseTypeCapabilities(type).supportedDataTypes
        val requested = setOf(DataType.HEART_RATE_BPM, DataType.SPEED, DataType.DISTANCE_TOTAL)
        check(requested.all { it in supported }) { "El rellotge no ofereix totes les mesures necessàries." }
        ExerciseSession.mutable.value = SessionSnapshot(SessionPhase.STARTING, sport, busy = true)
        listen()
        client.startExerciseAsync(ExerciseConfig(
            exerciseType = type,
            dataTypes = requested,
            isAutoPauseAndResumeEnabled = false,
            isGpsEnabled = true
        )).await()
        preferences.edit().putBoolean("active", true).putString("sport", sport.name).apply()
    }

    @SuppressLint("RestrictedApi")
    private suspend fun recover() {
        if (listening) return
        val current = client.getCurrentExerciseInfoAsync().await()
        if (current.exerciseTrackedStatus != ExerciseTrackedStatus.OWNED_EXERCISE_IN_PROGRESS) {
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
        ExerciseSession.mutable.value = ExerciseSession.mutable.value.copy(phase = SessionPhase.STARTING, sport = sport, busy = true)
        listen()
    }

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
