package com.example.snappylauncher
import android.app.Application
class SnappyLauncherApp : Application() {
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_MODERATE) IconCache.clear()
    }
}
