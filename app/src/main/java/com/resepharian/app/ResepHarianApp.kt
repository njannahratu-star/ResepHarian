package com.resepharian.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Kelas [Application] utama untuk inisialisasi dependency injection Hilt.
 */
@HiltAndroidApp
class ResepHarianApp : Application()
