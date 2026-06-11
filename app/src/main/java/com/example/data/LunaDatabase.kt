package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. Entities
// ==========================================

@Entity(tableName = "cycle_records")
data class CycleRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val startDateMillis: Long,
    val endDateMillis: Long? = null,
    val intensity: String, // "Light", "Medium", "Heavy"
    val painLevel: Int = 0, // 0 to 5
    val mood: String = "",
    val notes: String = ""
)

@Entity(tableName = "daily_logs")
data class DailyLog(
    @PrimaryKey val dateString: String, // "yyyy-MM-dd"
    val timestamp: Long,
    val mood: String, // "Happy", "Calm", "Anxious", "Irritable", "Tired", "Sad"
    val symptomsString: String = "", // Comma-separated: "Cramps,Bloating,Headache,Nausea"
    val waterMl: Int = 0,
    val sleepMinutes: Int = 0,
    val notes: String = ""
) {
    fun getSymptomsList(): List<String> {
        return if (symptomsString.isBlank()) emptyList() else symptomsString.split(",")
    }
}

@Entity(tableName = "medical_reminders")
data class MedicalReminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val type: String, // "Medication", "Appointment"
    val dateTimeMillis: Long,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val medicationDose: String = "" // e.g. "1 pill", "500mg"
)

@Entity(tableName = "peer_posts")
data class PeerPost(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val author: String,
    val category: String, // "General Support", "Cycle Prep", "Sufferers with Endo", "Expert Wellness Q&A"
    val title: String,
    val content: String,
    val timestamp: Long,
    val likesCount: Int = 0,
    val commentCount: Int = 0
)

@Entity(tableName = "peer_comments")
data class PeerComment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val postId: Int,
    val author: String,
    val content: String,
    val timestamp: Long
)

// ==========================================
// 2. DAOs
// ==========================================

@Dao
interface LunaDao {
    // Cycle Records
    @Query("SELECT * FROM cycle_records ORDER BY startDateMillis DESC")
    fun getAllCycleRecords(): Flow<List<CycleRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycleRecord(record: CycleRecord)

    @Update
    suspend fun updateCycleRecord(record: CycleRecord)

    @Delete
    suspend fun deleteCycleRecord(record: CycleRecord)

    @Query("DELETE FROM cycle_records WHERE id = :id")
    suspend fun deleteCycleRecordById(id: Int)

    // Daily Logs
    @Query("SELECT * FROM daily_logs ORDER BY dateString DESC")
    fun getAllDailyLogs(): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE dateString = :dateString LIMIT 1")
    suspend fun getDailyLogByDate(dateString: String): DailyLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyLog(log: DailyLog)

    // Reminders
    @Query("SELECT * FROM medical_reminders ORDER BY dateTimeMillis ASC")
    fun getAllReminders(): Flow<List<MedicalReminder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: MedicalReminder)

    @Update
    suspend fun updateReminder(reminder: MedicalReminder)

    @Delete
    suspend fun deleteReminder(reminder: MedicalReminder)

    @Query("DELETE FROM medical_reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Int)

    // Peer Support Feed
    @Query("SELECT * FROM peer_posts ORDER BY timestamp DESC")
    fun getAllPeerPosts(): Flow<List<PeerPost>>

    @Query("SELECT * FROM peer_posts WHERE id = :postId LIMIT 1")
    fun getPostById(postId: Int): Flow<PeerPost?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PeerPost)

    @Query("UPDATE peer_posts SET likesCount = likesCount + 1 WHERE id = :postId")
    suspend fun incrementPostLikes(postId: Int)

    @Query("UPDATE peer_posts SET commentCount = commentCount + 1 WHERE id = :postId")
    suspend fun incrementCommentCount(postId: Int)

    // Peer Support Comments
    @Query("SELECT * FROM peer_comments WHERE postId = :postId ORDER BY timestamp ASC")
    fun getCommentsForPost(postId: Int): Flow<List<PeerComment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: PeerComment)
}

// ==========================================
// 3. Database
// ==========================================

@Database(
    entities = [
        CycleRecord::class,
        DailyLog::class,
        MedicalReminder::class,
        PeerPost::class,
        PeerComment::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LunaDatabase : RoomDatabase() {
    abstract val dao: LunaDao

    companion object {
        const val DATABASE_NAME = "luna_secure_health.db"
    }
}
