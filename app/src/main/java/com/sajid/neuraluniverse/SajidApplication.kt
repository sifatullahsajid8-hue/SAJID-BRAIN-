package com.sajid.neuraluniverse

import android.app.Application
import androidx.room.Room
import com.sajid.neuraluniverse.data.SajidDatabase

class SajidApplication : Application() {
    val database by lazy {
        Room.databaseBuilder(this, SajidDatabase::class.java, "sajid.db").build()
    }
}
