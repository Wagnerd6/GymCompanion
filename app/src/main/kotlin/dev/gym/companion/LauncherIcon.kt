package dev.gym.companion

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import android.os.Build
import dev.gym.companion.ui.Theme

// Android launchers resolve static manifest icons. Switch aliases only after leaving the app.
internal fun Context.syncLauncherIcon(theme: Theme) {
    val manager = packageManager
    fun alias(option: Theme) = ComponentName(this, "$packageName.launcher.${option.name}")
    val enabled = Theme.entries.filter {
        when (manager.getComponentEnabledSetting(alias(it))) {
            COMPONENT_ENABLED_STATE_DEFAULT -> it == Theme.LIME
            COMPONENT_ENABLED_STATE_ENABLED -> true
            else -> false
        }
    }
    if (enabled.singleOrNull() == theme) return

    // Enable the replacement first on Android versions without atomic changes.
    val changes = buildList {
        if (theme !in enabled) add(alias(theme) to COMPONENT_ENABLED_STATE_ENABLED)
        for (old in enabled) if (old != theme) add(alias(old) to COMPONENT_ENABLED_STATE_DISABLED)
    }
    if (Build.VERSION.SDK_INT >= 33) {
        manager.setComponentEnabledSettings(
            changes.map { (component, state) ->
                PackageManager.ComponentEnabledSetting(component, state, DONT_KILL_APP)
            },
        )
    } else {
        for ((component, state) in changes) {
            manager.setComponentEnabledSetting(component, state, DONT_KILL_APP)
        }
    }
}
