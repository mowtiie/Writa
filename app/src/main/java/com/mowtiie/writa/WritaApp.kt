package com.mowtiie.writa

import android.app.Application
import android.content.Context
import com.mowtiie.writa.core.di.AppContainer
import com.mowtiie.writa.feature.crash.CrashHandler
import kotlinx.coroutines.launch

class WritaApp : Application() {
    /** Everything the app shares; nothing in it is built until something asks for it. */
    val container: AppContainer by lazy { AppContainer(this) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        CrashHandler.install(base)
    }

    override fun onCreate() {
        super.onCreate()
        container.applicationScope.launch { container.sessionStore.warmUp() }
        container.reconnectSync.start()
    }
}
