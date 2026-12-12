package com.thetriptracker.app.data

import com.google.firebase.storage.FirebaseStorage
import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.thetriptracker.app.BuildConfig
import com.thetriptracker.app.data.auth.AuthRepository
import com.thetriptracker.app.data.auth.GoogleAuth
import com.thetriptracker.app.data.expenses.ExpenseRepository
import com.thetriptracker.app.data.expenses.Outbox
import com.thetriptracker.app.data.location.LocationCapture
import com.thetriptracker.app.data.network.ConnectivityMonitor
import com.thetriptracker.app.data.trips.TripRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    /** Functions run next to Firestore (functions/src/index.ts). */
    private const val FUNCTIONS_REGION = "asia-south1"

    @Provides
    @Singleton
    fun firebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun storage(): FirebaseStorage = FirebaseStorage.getInstance()

    @Provides
    @Singleton
    fun functions(): FirebaseFunctions = FirebaseFunctions.getInstance(FUNCTIONS_REGION)

    @Provides
    @Singleton
    fun googleAuth(@ApplicationContext context: Context) = GoogleAuth(context, BuildConfig.GOOGLE_WEB_CLIENT_ID)

    @Provides
    @Singleton
    fun authRepository(auth: FirebaseAuth, google: GoogleAuth) = AuthRepository(auth, google)

    @Provides
    @Singleton
    fun tripRepository(db: FirebaseFirestore, functions: FirebaseFunctions, connectivity: ConnectivityMonitor) =
        TripRepository(db, functions, connectivity)

    @Provides
    @Singleton
    fun expenseRepository(db: FirebaseFirestore, clock: Clock, outbox: Outbox) = ExpenseRepository(db, clock, outbox)

    @Provides
    @Singleton
    fun locationCapture(@ApplicationContext context: Context) = LocationCapture(context)
}
