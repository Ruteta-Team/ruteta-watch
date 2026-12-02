package cat.ruteta.watch.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ActivityEntity::class, RouteSegment::class, TrackPointEntity::class, HeartRateSampleEntity::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)]
)
internal abstract class RouteDatabase : RoomDatabase() {
    /** Exposa la implementació d'[ActivityDao] que genera Room. */
    abstract fun activityDao(): ActivityDao

    companion object {
        @Volatile private var instance: RouteDatabase? = null

        /**
         * Retorna una única instància de la base de dades per procés. La inicialitza de manera
         * sincronitzada amb el context de l'aplicació.
         */
        fun get(context: Context): RouteDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                RouteDatabase::class.java,
                "ruteta-routes.db"
            ).build().also { instance = it }
        }
    }
}
