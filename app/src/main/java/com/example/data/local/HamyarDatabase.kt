package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        ListingEntity::class,
        DriverEntity::class,
        TransportRequestEntity::class,
        DoctorEntity::class,
        DoctorSlotEntity::class,
        ChatMessageEntity::class,
        AppConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HamyarDatabase : RoomDatabase() {
    abstract fun dao(): HamyarDao

    companion object {
        @Volatile
        private var INSTANCE: HamyarDatabase? = null

        fun getInstance(context: Context): HamyarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): HamyarDatabase {
            return Room.databaseBuilder(
                appContext,
                HamyarDatabase::class.java,
                "hamyar_roosta.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            getInstance(appContext).dao().upsertConfig(AppConfigEntity())
                        }
                    }
                })
                .build()
        }
    }
}
