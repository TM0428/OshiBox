package com.tm428.oshibox.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.tm428.oshibox.OshiBoxApplication

/** viewModelFactory の initializer 内から AppContainer を取り出すためのヘルパー */
val CreationExtras.appContainer: AppContainer
    get() {
        val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
        return (app as OshiBoxApplication).container
    }
