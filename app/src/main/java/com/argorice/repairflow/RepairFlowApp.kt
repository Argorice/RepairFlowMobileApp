package com.argorice.repairflow

import android.app.Application

class RepairFlowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.preferences.applyTheme()
    }
}
