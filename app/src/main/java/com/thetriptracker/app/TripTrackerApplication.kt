package com.thetriptracker.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** App entry point. WorkManager, notification channels and Firebase are set up here in later phases. */
@HiltAndroidApp
class TripTrackerApplication : Application()
