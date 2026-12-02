package com.example.pulse

import android.app.Application
import android.util.Log
import com.example.pulse.util.OsmConfigHelper
import com.google.firebase.FirebaseApp

class PulseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            OsmConfigHelper.initOsmdroid(this)
        } catch (e: Exception) {
            Log.e("PulseApplication", "Gagal inisialisasi Osmdroid: ${e.message}", e)
        }

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val app = FirebaseApp.initializeApp(this)
                if (app != null) {
                    Log.d("PulseApplication", "FirebaseApp initialized successfully.")
                } else {
                    Log.w("PulseApplication", "FirebaseApp.initializeApp(this) returned null.")
                }
            }
        } catch (e: Exception) {
            Log.e("PulseApplication", "Gagal inisialisasi FirebaseApp: ${e.message}", e)
        }
    }
}
