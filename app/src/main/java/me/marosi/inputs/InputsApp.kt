package me.marosi.inputs

import android.app.Application
import android.content.Context
import me.marosi.inputs.data.DailyPhotoRepository
import me.marosi.inputs.data.InputSwitcher
import me.marosi.inputs.data.NetworkMonitor
import me.marosi.inputs.data.SettingsRepository
import me.marosi.inputs.data.SourceRepository
import me.marosi.inputs.data.UpdateChecker

class InputsApp : Application() {
    val graph: AppGraph by lazy { AppGraph(this) }
}

class AppGraph(context: Context) {
    val settings = SettingsRepository(context)
    val switcher = InputSwitcher(context)
    val sources = SourceRepository(context, settings, switcher)
    val photos = DailyPhotoRepository(context)
    val updates = UpdateChecker(context)
    val network = NetworkMonitor(context)
}

val Context.appGraph: AppGraph get() = (applicationContext as InputsApp).graph
