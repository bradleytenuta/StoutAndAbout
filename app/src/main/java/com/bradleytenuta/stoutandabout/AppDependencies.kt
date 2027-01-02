package com.bradleytenuta.stoutandabout

import android.content.Context
import com.bradleytenuta.stoutandabout.data.local.StoutAndAboutDatabase
import com.bradleytenuta.stoutandabout.data.preferences.UserPreferencesRepository
import com.bradleytenuta.stoutandabout.data.preferences.userPrefsDataStore
import com.bradleytenuta.stoutandabout.data.repository.VisitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Process-scoped service locator holding local Room persistence, Preferences DataStore,
 * and an application-lifetime [CoroutineScope] for non-cancellable visit writes.
 */
object AppDependencies {
    private val lock = Any()

    @Volatile
    private var database: StoutAndAboutDatabase? = null

    @Volatile
    private var visitRepository: VisitRepository? = null

    @Volatile
    private var userPreferencesRepository: UserPreferencesRepository? = null

    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun initialize(context: Context) {
        getVisitRepository(context)
        getUserPreferencesRepository(context)
    }

    fun getDatabase(context: Context): StoutAndAboutDatabase {
        return database ?: synchronized(lock) {
            database ?: StoutAndAboutDatabase.create(context.applicationContext).also {
                database = it
            }
        }
    }

    fun getVisitRepository(context: Context): VisitRepository {
        return visitRepository ?: synchronized(lock) {
            visitRepository ?: VisitRepository(
                pubVisitDao = getDatabase(context).pubVisitDao()
            ).also {
                visitRepository = it
            }
        }
    }

    fun getUserPreferencesRepository(context: Context): UserPreferencesRepository {
        return userPreferencesRepository ?: synchronized(lock) {
            userPreferencesRepository ?: UserPreferencesRepository(
                dataStore = context.applicationContext.userPrefsDataStore
            ).also {
                userPreferencesRepository = it
            }
        }
    }

    /**
     * Closes the active Room database connection and drops cached repository references so the
     * next launch opens SQLite completely cold from disk (used by cold-restart E2E tests).
     */
    internal fun resetForColdRestartTesting() {
        synchronized(lock) {
            database?.close()
            database = null
            visitRepository = null
            userPreferencesRepository = null
        }
    }
}
