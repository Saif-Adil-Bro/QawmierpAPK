package com.qawmierp.apk.core.storage

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pending_attendance")
data class PendingAttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_hifz")
data class PendingHifzEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_kitab")
data class PendingKitabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portal_cache")
data class PortalCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface PendingAttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PendingAttendanceEntity)

    @Query("SELECT * FROM pending_attendance ORDER BY createdAt ASC")
    suspend fun getAll(): List<PendingAttendanceEntity>

    @Query("DELETE FROM pending_attendance WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM pending_attendance")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM pending_attendance")
    fun countFlow(): Flow<Int>

    @Query("DELETE FROM pending_attendance")
    suspend fun deleteAll()
}

@Dao
interface PendingHifzDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PendingHifzEntity)

    @Query("SELECT * FROM pending_hifz ORDER BY createdAt ASC")
    suspend fun getAll(): List<PendingHifzEntity>

    @Query("DELETE FROM pending_hifz WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM pending_hifz")
    suspend fun count(): Int

    @Query("DELETE FROM pending_hifz")
    suspend fun deleteAll()
}

@Dao
interface PendingKitabDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PendingKitabEntity)

    @Query("SELECT * FROM pending_kitab ORDER BY createdAt ASC")
    suspend fun getAll(): List<PendingKitabEntity>

    @Query("DELETE FROM pending_kitab WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM pending_kitab")
    suspend fun count(): Int

    @Query("DELETE FROM pending_kitab")
    suspend fun deleteAll()
}

@Dao
interface PortalCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cache: PortalCacheEntity)

    @Query("SELECT * FROM portal_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun get(key: String): PortalCacheEntity?

    @Query("DELETE FROM portal_cache")
    suspend fun deleteAll()
}

@Database(
    entities = [
        PendingAttendanceEntity::class,
        PendingHifzEntity::class,
        PendingKitabEntity::class,
        PortalCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QawmiDatabase : RoomDatabase() {
    abstract fun pendingAttendanceDao(): PendingAttendanceDao
    abstract fun pendingHifzDao(): PendingHifzDao
    abstract fun pendingKitabDao(): PendingKitabDao
    abstract fun portalCacheDao(): PortalCacheDao

    companion object {
        /**
         * v1 -> v2 adds the hifz/kitab offline queues only. Existing
         * pending_attendance and portal_cache rows are untouched, so a
         * queued attendance entry survives the upgrade. No destructive
         * fallback anywhere.
         */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_hifz` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`payloadJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_kitab` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`payloadJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
            }
        }
    }
}
