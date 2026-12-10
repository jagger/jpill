// SPDX-License-Identifier: GPL-3.0-or-later
package cc.jagger.jpill

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TimerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        cc.jagger.jpill.reminderlog.ReminderLog.init(this)
        // Shared exports (history CSV, reminder log) hold health data in plain text; don't leave them in the cache.
        runCatching { java.io.File(cacheDir, "exports").deleteRecursively() }
        cc.jagger.jpill.core.receiver.ReminderNotifier.ensureChannel(this)
        runCatching { cc.jagger.jpill.backup.BackupManager.purgeStaleSafetyCopy(this) }
    }
}
