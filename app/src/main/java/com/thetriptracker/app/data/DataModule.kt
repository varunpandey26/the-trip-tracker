package com.thetriptracker.app.data

import com.thetriptracker.app.data.receipts.Receipts
import android.content.Context
import com.thetriptracker.app.data.device.DeviceSettings
import com.thetriptracker.app.data.expenses.Outbox
import com.thetriptracker.app.data.json.JsonFileStore
import com.thetriptracker.app.data.network.ConnectivityMonitor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun jsonFileStore(@ApplicationContext context: Context) = JsonFileStore(File(context.filesDir, "data"))

    @Provides
    @Singleton
    fun outbox(store: JsonFileStore) = Outbox(store, Dispatchers.IO)

    @Provides
    @Singleton
    fun receipts(@ApplicationContext context: Context) = Receipts(context, Dispatchers.IO)

    @Provides
    @Singleton
    fun connectivity(@ApplicationContext context: Context) = ConnectivityMonitor(context)

    @Provides
    @Singleton
    fun deviceSettings(store: JsonFileStore) = DeviceSettings(store, Dispatchers.IO)
}
