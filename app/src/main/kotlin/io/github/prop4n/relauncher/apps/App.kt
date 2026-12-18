package io.github.prop4n.relauncher.apps

import android.content.ComponentName
import android.os.UserHandle

/** A launchable activity of one profile. */
data class App(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val profile: Long,
) {
    /** Stable across restarts and distinct per profile. */
    val key: String = "$profile/${component.flattenToString()}"
}
