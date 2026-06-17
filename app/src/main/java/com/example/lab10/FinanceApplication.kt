package com.example.lab10

import android.app.Application
import com.example.lab10.data.AppRepository
import com.example.lab10.data.UserPreferencesRepository
import com.example.lab10.data.local.AppDatabase
import com.example.lab10.data.remote.NetworkModule

// Single process-wide owner of the database, the network API and the
// preferences store; ViewModels never construct these themselves, they read
// the already-built instances through this class (see screen call sites).
class FinanceApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: AppRepository by lazy { AppRepository(database.financeDao(), NetworkModule.financeApi) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
}
