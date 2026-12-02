package com.example

import android.app.Application
import com.example.data.local.RamayanaDatabase
import com.example.data.repository.RamayanaRepository

class RamayanaApplication : Application() {
    val database: RamayanaDatabase by lazy { RamayanaDatabase.getInstance(this) }
    val repository: RamayanaRepository by lazy {
        RamayanaRepository(this, database.corpusDao())
    }
}
