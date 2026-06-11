package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take

class LunaRepository(private val dao: LunaDao) {

    // Cycle Records
    val allCycleRecords: Flow<List<CycleRecord>> = dao.getAllCycleRecords()

    suspend fun insertCycleRecord(record: CycleRecord) = dao.insertCycleRecord(record)
    suspend fun updateCycleRecord(record: CycleRecord) = dao.updateCycleRecord(record)
    suspend fun deleteCycleRecord(record: CycleRecord) = dao.deleteCycleRecord(record)
    suspend fun deleteCycleRecordById(id: Int) = dao.deleteCycleRecordById(id)

    // Daily Logs
    val allDailyLogs: Flow<List<DailyLog>> = dao.getAllDailyLogs()

    suspend fun getDailyLogByDate(dateString: String): DailyLog? = dao.getDailyLogByDate(dateString)
    suspend fun insertDailyLog(log: DailyLog) = dao.insertDailyLog(log)

    // Reminders
    val allReminders: Flow<List<MedicalReminder>> = dao.getAllReminders()

    suspend fun insertReminder(reminder: MedicalReminder) = dao.insertReminder(reminder)
    suspend fun updateReminder(reminder: MedicalReminder) = dao.updateReminder(reminder)
    suspend fun deleteReminder(reminder: MedicalReminder) = dao.deleteReminder(reminder)
    suspend fun deleteReminderById(id: Int) = dao.deleteReminderById(id)

    // Peer Posts & Comments
    val allPeerPosts: Flow<List<PeerPost>> = dao.getAllPeerPosts()

    fun getPostById(postId: Int): Flow<PeerPost?> = dao.getPostById(postId)
    fun getCommentsForPost(postId: Int): Flow<List<PeerComment>> = dao.getCommentsForPost(postId)

    suspend fun insertPost(post: PeerPost) = dao.insertPost(post)
    suspend fun likePost(postId: Int) = dao.incrementPostLikes(postId)

    suspend fun insertComment(comment: PeerComment) {
        dao.insertComment(comment)
        dao.incrementCommentCount(comment.postId)
    }

    // Pre-populate data if empty
    suspend fun prepopulateForumIfEmpty() {
        val posts = dao.getAllPeerPosts().take(1).first()
        if (posts.isEmpty()) {
            val now = System.currentTimeMillis()
            // Sample expert Q&A and support groups
            val samplePosts = listOf(
                PeerPost(
                    author = "Dr. Sarah Jenkins (OBGYN)",
                    category = "Expert Wellness Q&A",
                    title = "Understanding Irregular Cycles post-Medication",
                    content = "Hello everyone! Irregularity after stopping birth control pills is very common. Usually, your regular rhythm should re-establish within 3 to 6 months. It's key to log daily basal temperatures or symptom patterns to help identify your ovulation peak.",
                    timestamp = now - 3600000 * 4,
                    likesCount = 18,
                    commentCount = 1
                ),
                PeerPost(
                    author = "Anonymous Butterfly",
                    category = "Sufferers with Endo",
                    title = "Managing severe cramps naturally - what works for you?",
                    content = "Hey friends, raw ginger tea and a weighted heating pad with chamomile oil have been my holy grail this month. Any other tips? My cramps get so bad during day 1-2.",
                    timestamp = now - 3600000 * 8,
                    likesCount = 12,
                    commentCount = 2
                ),
                PeerPost(
                    author = "Coach Maya (Nutritionist)",
                    category = "Cycle Prep & Nutrition",
                    title = "The power of Seed Cycling for hormone balance",
                    content = "To support your estrogen and progesterone levels naturally, try incorporating Pumpkin and Flax seeds during your follicular phase, and Sesame and Sunflower seeds during your luteal phase. I have seen great results with my clients!",
                    timestamp = now - 3600000 * 12,
                    likesCount = 22,
                    commentCount = 1
                ),
                PeerPost(
                    author = "Anonymous Lotus",
                    category = "Mental Health",
                    title = "The Day-28 teariness is real today...",
                    content = "Woke up feeling so emotional today for absolutely no reason. Checked my tracker, and yep - my cycle starts in 2 days. Sending warm virtual hugs to anyone else experiencing heavy PMS fatigue right now.",
                    timestamp = now - 3600000 * 20,
                    likesCount = 15,
                    commentCount = 0
                )
            )
            for (p in samplePosts) {
                dao.insertPost(p)
            }

            // Insert initial comments
            dao.insertComment(PeerComment(
                postId = 1,
                author = "EmpathyInAction",
                content = "Thank you Doctor, this is reassuring! Mine took around 4 months to return to normal.",
                timestamp = now - 3600000 * 3
            ))
            dao.insertComment(PeerComment(
                postId = 2,
                author = "WarmTeasOnly",
                content = "Raspberry leaf tea has been an absolute game changer for me too! Try it!",
                timestamp = now - 3600000 * 7
            ))
            dao.insertComment(PeerComment(
                postId = 2,
                author = "ActiveSisters",
                content = "Gentle yoga and child's pose help with the lower back tension. Hope you feel better soon!",
                timestamp = now - 3600000 * 6
            ))
            dao.insertComment(PeerComment(
                postId = 3,
                author = "HealthyVibes",
                content = "Fascinating! How much of each seed should we consume daily? Usually 1 tablespoon each is recommended.",
                timestamp = now - 3600000 * 10
            ))
        }
    }
}
