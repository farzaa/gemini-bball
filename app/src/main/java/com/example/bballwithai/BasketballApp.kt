package com.example.bballwithai

import android.app.Application
import com.example.bballwithai.data.database.BasketballDatabase
import com.example.bballwithai.data.repository.BasketballRepository

class BasketballApp : Application() {

    // Lazy initialization of database
    val database by lazy { BasketballDatabase.getDatabase(this) }

    // Lazy initialization of repository
    val repository by lazy {
        BasketballRepository(
            sessionDao = database.sessionDao(),
            shotDao = database.shotDao()
        )
    }

    companion object {
        // Global access to application instance
        private var instance: BasketballApp? = null

        fun getInstance(): BasketballApp {
            return instance ?: throw IllegalStateException("Application not initialized")
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
