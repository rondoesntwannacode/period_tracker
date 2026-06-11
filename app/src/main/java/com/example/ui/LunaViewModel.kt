package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class LunaViewModel(application: Application) : AndroidViewModel(application) {

    private val database: LunaDatabase by lazy {
        Room.databaseBuilder(
            application,
            LunaDatabase::class.java,
            LunaDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()
    }

    val repository: LunaRepository by lazy {
        LunaRepository(database.dao)
    }

    // --- State Observables ---
    val cycleRecords: StateFlow<List<CycleRecord>> = flow {
        emitAll(repository.allCycleRecords)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyLogs: StateFlow<List<DailyLog>> = flow {
        emitAll(repository.allDailyLogs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<MedicalReminder>> = flow {
        emitAll(repository.allReminders)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val peerPosts: StateFlow<List<PeerPost>> = flow {
        emitAll(repository.allPeerPosts)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedPostId = MutableStateFlow<Int?>(null)
    val selectedPostId: StateFlow<Int?> = _selectedPostId.asStateFlow()

    val selectedPost: StateFlow<PeerPost?> = _selectedPostId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getPostById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedPostComments: StateFlow<List<PeerComment>> = _selectedPostId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getCommentsForPost(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Daily Logging View State ---
    private val _focusedDateString = MutableStateFlow(getCurrentDateString())
    val focusedDateString: StateFlow<String> = _focusedDateString.asStateFlow()

    private val _focusedLog = MutableStateFlow<DailyLog?>(null)
    val focusedLog: StateFlow<DailyLog?> = _focusedLog.asStateFlow()

    // --- AI Companion State ---
    private val _aiResponse = MutableStateFlow("")
    val aiResponse: StateFlow<String> = _aiResponse.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    // --- App Security & Privacy State ---
    private val _isAppLocked = MutableStateFlow(true) // Starts locked for secure privacy
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(true)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    // --- Initialization ---
    init {
        viewModelScope.launch {
            repository.prepopulateForumIfEmpty()
            loadFocusedDateLog()
        }
    }

    fun selectPost(postId: Int?) {
        _selectedPostId.value = postId
    }

    fun setFocusedDate(dateStr: String) {
        _focusedDateString.value = dateStr
        viewModelScope.launch {
            loadFocusedDateLog()
        }
    }

    private suspend fun loadFocusedDateLog() {
        val log = repository.getDailyLogByDate(_focusedDateString.value)
        _focusedLog.value = log ?: DailyLog(
            dateString = _focusedDateString.value,
            timestamp = System.currentTimeMillis(),
            mood = ""
        )
    }

    // --- Cycle Records Mutators ---
    fun addCycleRecord(startDateMillis: Long, endDateMillis: Long?, intensity: String, painLevel: Int, mood: String, notes: String) {
        viewModelScope.launch {
            val record = CycleRecord(
                startDateMillis = startDateMillis,
                endDateMillis = endDateMillis,
                intensity = intensity,
                painLevel = painLevel,
                mood = mood,
                notes = notes
            )
            repository.insertCycleRecord(record)
        }
    }

    fun deleteCycleRecord(record: CycleRecord) {
        viewModelScope.launch {
            repository.deleteCycleRecord(record)
        }
    }

    fun deleteCycleRecordById(id: Int) {
        viewModelScope.launch {
            repository.deleteCycleRecordById(id)
        }
    }

    // --- Daily Log Mutators ---
    fun saveDailyLog(mood: String, symptomsList: List<String>, waterMl: Int, sleepMinutes: Int, notes: String) {
        viewModelScope.launch {
            val element = DailyLog(
                dateString = _focusedDateString.value,
                timestamp = System.currentTimeMillis(),
                mood = mood,
                symptomsString = symptomsList.joinToString(","),
                waterMl = waterMl,
                sleepMinutes = sleepMinutes,
                notes = notes
            )
            repository.insertDailyLog(element)
            _focusedLog.value = element
        }
    }

    // --- Reminder Mutators ---
    fun addReminder(title: String, type: String, dateTimeMillis: Long, medicationDose: String = "", notes: String = "") {
        viewModelScope.launch {
            val rem = MedicalReminder(
                title = title,
                type = type,
                dateTimeMillis = dateTimeMillis,
                medicationDose = medicationDose,
                notes = notes,
                isCompleted = false
            )
            repository.insertReminder(rem)
        }
    }

    fun toggleReminderCompleted(reminder: MedicalReminder) {
        viewModelScope.launch {
            repository.updateReminder(reminder.copy(isCompleted = !reminder.isCompleted))
        }
    }

    fun deleteReminder(id: Int) {
        viewModelScope.launch {
            repository.deleteReminderById(id)
        }
    }

    // --- Social Discussion Forum actions ---
    fun createPost(author: String, category: String, title: String, content: String) {
        viewModelScope.launch {
            val authorVal = if (author.isBlank()) "Anonymous Butterfly" else author
            val post = PeerPost(
                author = authorVal,
                category = category,
                title = title,
                content = content,
                timestamp = System.currentTimeMillis()
            )
            repository.insertPost(post)
        }
    }

    fun likePost(postId: Int) {
        viewModelScope.launch {
            repository.likePost(postId)
        }
    }

    fun submitComment(postId: Int, author: String, content: String) {
        viewModelScope.launch {
            val authorVal = if (author.isBlank()) "Anonymous peer" else author
            val comment = PeerComment(
                postId = postId,
                author = authorVal,
                content = content,
                timestamp = System.currentTimeMillis()
            )
            repository.insertComment(comment)
        }
    }

    fun purgeAllData() {
        viewModelScope.launch {
            cycleRecords.value.forEach { repository.deleteCycleRecord(it) }
            reminders.value.forEach { repository.deleteReminderById(it.id) }
        }
    }

    // --- AI Consultation Engine ---
    fun askAiCompanion(query: String) {
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiResponse.value = ""
            
            // Build patient profile helper summary for context
            val averageCycleLength = calculateAverageCycleLength()
            val recentSymptoms = getRecentLoggedSymptoms()
            val systemPrompt = """
                You are Luna, an extremely empathetic, professional woman's health and cycle advisor. 
                Your purpose is to provide comforting, clear wellness context regarding symptoms, exercise routines, stress triggers, and cycle nutrition.
                Keep responses concise, scientific yet supportive, and structurally sectioned with bullet points. 
                Never state diagnostic terms or substitute for a doctor. Always recommend talking to their physician for heavy symptoms.
                Current user profile info:
                - Average cycle length: $averageCycleLength days
                - Recently logged symptoms: $recentSymptoms
            """.trimIndent()

            val answer = GeminiClient.getAIResponse(query, systemPrompt)
            _aiResponse.value = answer
            _isAiLoading.value = false
        }
    }

    fun clearAiResponse() {
        _aiResponse.value = ""
    }

    // --- Privacy Security Actions ---
    fun setAppLocked(locked: Boolean) {
        _isAppLocked.value = locked
    }

    fun toggleBiometricEnabled() {
        _isBiometricEnabled.value = !_isBiometricEnabled.value
    }

    // --- Analytics & Insights Calculations ---
    fun calculateAverageCycleLength(): Int {
        val records = cycleRecords.value.sortedBy { it.startDateMillis }
        if (records.size < 2) return 28 // Return standard average
        
        var totalDays = 0
        var intervalsCount = 0
        for (i in 0 until records.size - 1) {
            val diff = records[i + 1].startDateMillis - records[i].startDateMillis
            val diffDays = (diff / (1000 * 60 * 60 * 24)).toInt()
            if (diffDays in 15..45) { // Standard normal range of human variance
                totalDays += diffDays
                intervalsCount++
            }
        }
        return if (intervalsCount > 0) totalDays / intervalsCount else 28
    }

    fun calculateAveragePeriodLength(): Int {
        val records = cycleRecords.value.filter { it.endDateMillis != null }
        if (records.isEmpty()) return 5 // Default standard

        var totalDays = 0
        for (rec in records) {
            val diff = rec.endDateMillis!! - rec.startDateMillis
            val diffDays = (diff / (1000 * 60 * 60 * 24)).toInt() + 1
            if (diffDays in 2..10) {
                totalDays += diffDays
            }
        }
        return if (records.isNotEmpty()) totalDays / records.size else 5
    }

    fun getNextPredictedPeriodDate(): Date {
        val records = cycleRecords.value.sortedByDescending { it.startDateMillis }
        val avgLength = calculateAverageCycleLength()
        
        val lastDateMillis = if (records.isNotEmpty()) {
            records.first().startDateMillis
        } else {
            // If no records logged, assume last period was 14 days ago for projection demo
            System.currentTimeMillis() - 14 * 24 * 60 * 60 * 1000L
        }
        
        return Date(lastDateMillis + avgLength * 24 * 60 * 60 * 1000L)
    }

    fun getPredictedOvulationDate(): Date {
        val nextPeriod = getNextPredictedPeriodDate()
        // Ovulation typically occurs 14 days before the next period starts
        return Date(nextPeriod.time - 14 * 24 * 60 * 60 * 1000L)
    }

    fun getCycleStatusMessage(): String {
        val records = cycleRecords.value.sortedByDescending { it.startDateMillis }
        if (records.isEmpty()) {
            return "Log your last cycle start date or click \"Log Cycle\" to begin personalized predictive forecasting!"
        }
        
        val lastRecord = records.first()
        val daysSinceStart = ((System.currentTimeMillis() - lastRecord.startDateMillis) / (1000 * 60 * 60 * 24)).toInt()
        val avg = calculateAverageCycleLength()
        
        return when {
            lastRecord.endDateMillis == null || daysSinceStart <= calculateAveragePeriodLength() -> {
                "Day ${daysSinceStart + 1} • Menstrual Phase (Flow active). Track symptoms daily to capture comfort patterns."
            }
            daysSinceStart in (avg - 16)..(avg - 12) -> {
                "Day ${daysSinceStart + 1} • Ovulation / Fertile Window (Peak progesterone preparation). High physical energy!"
            }
            daysSinceStart > avg -> {
                "Day ${daysSinceStart + 1} • Cycle cycle completed. Heavy late luteal shift, next period expected any day."
            }
            daysSinceStart in (avg - 11)..avg -> {
                "Day ${daysSinceStart + 1} • Luteal Phase (Estrogen drop). Relaxing stretches and wholesome nutrients help body recalibrate."
            }
            else -> {
                "Day ${daysSinceStart + 1} • Follicular Phase (Hormonal ramp-up). Great time for planning and focus work."
            }
        }
    }

    fun getRecentLoggedSymptoms(): String {
        val loggedSymptoms = dailyLogs.value
            .filter { it.symptomsString.isNotBlank() }
            .take(5)
            .flatMap { it.getSymptomsList() }
            .distinct()
        return if (loggedSymptoms.isEmpty()) "None yet" else loggedSymptoms.joinToString(", ")
    }

    // --- Helper Formatting Utilities ---
    fun getCurrentDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return formatter.format(Date())
    }

    fun formatMillisLocal(millis: Long): String {
        val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    fun formatTimeLocal(millis: Long): String {
        val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return formatter.format(Date(millis))
    }
}
