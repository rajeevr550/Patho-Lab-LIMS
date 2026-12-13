package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LabSettingsEntity::class,
        DoctorEntity::class,
        DoctorSettlementEntity::class,
        TestDefinitionEntity::class,
        PatientEntity::class,
        LabOrderEntity::class,
        TestResultEntity::class,
        InventoryEntity::class,
        ExpenseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LimsDatabase : RoomDatabase() {
    abstract fun limsDao(): LimsDao

    companion object {
        @Volatile
        private var INSTANCE: LimsDatabase? = null

        fun getInstance(context: Context): LimsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LimsDatabase::class.java,
                    "patholab_lims.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
