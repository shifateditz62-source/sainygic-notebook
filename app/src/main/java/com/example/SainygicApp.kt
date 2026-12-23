package com.example

import android.app.Application
import com.example.data.local.SainygicDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.NotebookRepository
import com.example.notifications.ReminderChannel
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: SainygicDatabase by lazy { SainygicDatabase.create(application) }
    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val repository: NotebookRepository by lazy {
        NotebookRepository(application, database, preferences)
    }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(application) }
}

class SainygicApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderChannel.ensureCreated(this)
        appScope.launch {
            container.repository.seedInitialDataIfNeeded()
        }
    }
}
