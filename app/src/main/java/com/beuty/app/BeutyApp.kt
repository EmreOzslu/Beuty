package com.beuty.app

import android.app.Application

class BeutyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Eksik embedding'leri tamamlar ve tercih modelini kayıtlı seçimlerden kurar.
        container.embeddingService.start()
    }
}
