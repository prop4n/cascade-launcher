package io.github.prop4n.cascade.apps

import android.content.ComponentName
import android.os.UserHandle

/** A launchable activity. Icons are deliberately not held here. */
data class AppEntry(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
)
