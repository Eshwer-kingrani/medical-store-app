package com.eksoftware.medicalstore

import android.app.Application
import com.eksoftware.medicalstore.data.db.AppDatabase
import com.eksoftware.medicalstore.data.repository.MedicalStoreRepository

class MedicalStoreApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: MedicalStoreRepository by lazy { MedicalStoreRepository(database) }
}
