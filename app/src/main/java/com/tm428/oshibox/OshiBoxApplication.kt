package com.tm428.oshibox

import android.app.Application
import com.tm428.oshibox.di.AppContainer

class OshiBoxApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
