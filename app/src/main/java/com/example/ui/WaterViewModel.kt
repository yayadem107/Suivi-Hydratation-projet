package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.WaterIntake
import com.example.data.WaterRepository
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyIntakeHistory(
    val dayLabel: String,
    val dateLabel: String,
    val amountMl: Int,
    val isGoalReached: Boolean
)

class WaterViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = WaterRepository(database.waterIntakeDao())
    private val prefs = application.getSharedPreferences("water_tracker_prefs", Context.MODE_PRIVATE)

    private val _goalMl = MutableStateFlow(prefs.getInt("goal_ml", 2000))
    val goalMl: StateFlow<Int> = _goalMl.asStateFlow()

    fun updateGoal(newGoal: Int) {
        prefs.edit().putInt("goal_ml", newGoal).apply()
        _goalMl.value = newGoal
    }

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notifications_enabled", false))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        _notificationsEnabled.value = enabled
        if (enabled) {
            scheduleWaterReminders()
        } else {
            cancelWaterReminders()
        }
    }

    fun triggerInstantReminder() {
        val workManager = androidx.work.WorkManager.getInstance(getApplication())
        val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.WaterReminderWorker>().build()
        workManager.enqueue(workRequest)
    }

    private fun scheduleWaterReminders() {
        val workManager = androidx.work.WorkManager.getInstance(getApplication())
        val workRequest = androidx.work.PeriodicWorkRequestBuilder<com.example.WaterReminderWorker>(
            2, TimeUnit.HOURS
        ).build()
        workManager.enqueueUniquePeriodicWork(
            "water_reminder_work",
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    private fun cancelWaterReminders() {
        val workManager = androidx.work.WorkManager.getInstance(getApplication())
        workManager.cancelUniqueWork("water_reminder_work")
    }

    // All records from Room
    val allRecords: StateFlow<List<WaterIntake>> = repository.allRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Last 7 days intake history
    val last7DaysIntake: StateFlow<List<DailyIntakeHistory>> = combine(allRecords, goalMl) { records, goal ->
        val list = mutableListOf<DailyIntakeHistory>()
        val dayOfWeekNames = arrayOf("Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam")
        
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
            }
            val year = cal.get(Calendar.YEAR)
            val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
            val dayLabel = dayOfWeekNames[dayOfWeek]
            val dateLabel = String.format("%02d/%02d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1)
            
            val dayAmount = records.filter { record ->
                val rCal = Calendar.getInstance().apply { timeInMillis = record.timestamp }
                rCal.get(Calendar.YEAR) == year && rCal.get(Calendar.DAY_OF_YEAR) == dayOfYear
            }.sumOf { it.amountMl }
            
            list.add(
                DailyIntakeHistory(
                    dayLabel = dayLabel,
                    dateLabel = dateLabel,
                    amountMl = dayAmount,
                    isGoalReached = dayAmount >= goal
                )
            )
        }
        list
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Today's records
    val todayRecords: StateFlow<List<WaterIntake>> = allRecords
        .map { records ->
            records.filter { isToday(it.timestamp) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Today's total intake
    val todayIntakeMl: StateFlow<Int> = todayRecords
        .map { records ->
            records.sumOf { it.amountMl }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    // Progress percentage (0.0 to 1.0)
    val progress: StateFlow<Float> = combine(todayIntakeMl, goalMl) { intake, goal ->
        if (goal > 0) {
            (intake.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f
    )

    // Streak calculation
    val streakDays: StateFlow<Int> = combine(allRecords, goalMl) { records, goal ->
        calculateStreak(records, goal)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            repository.addRecord(amountMl)
        }
    }

    fun removeRecord(record: WaterIntake) {
        viewModelScope.launch {
            repository.deleteRecord(record)
        }
    }

    fun resetToday() {
        viewModelScope.launch {
            val todayRecs = todayRecords.value
            todayRecs.forEach { record ->
                repository.deleteRecord(record)
            }
        }
    }

    fun undoLast() {
        viewModelScope.launch {
            repository.deleteLastRecord()
        }
    }

    private fun isToday(timestamp: Long): Boolean {
        val recordCal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val todayCal = Calendar.getInstance()
        return recordCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
               recordCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
    }

    private fun calculateStreak(records: List<WaterIntake>, goal: Int): Int {
        if (records.isEmpty()) return 0

        // Group records by local date string "YYYY-MM-DD"
        val dailyTotals = records.groupBy { record ->
            val cal = Calendar.getInstance().apply { timeInMillis = record.timestamp }
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            String.format("%04d-%02d-%02d", year, month, day)
        }.mapValues { entry ->
            entry.value.sumOf { it.amountMl }
        }

        var streak = 0
        val cal = Calendar.getInstance()

        // Check today
        val todayStr = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        val todayTotal = dailyTotals[todayStr] ?: 0

        if (todayTotal >= goal) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            while (true) {
                val prevStr = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                val prevTotal = dailyTotals[prevStr] ?: 0
                if (prevTotal >= goal) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }
        } else {
            // Check if yesterday was achieved
            cal.add(Calendar.DAY_OF_YEAR, -1)
            while (true) {
                val prevStr = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                val prevTotal = dailyTotals[prevStr] ?: 0
                if (prevTotal >= goal) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }
        }

        return streak
    }
}
