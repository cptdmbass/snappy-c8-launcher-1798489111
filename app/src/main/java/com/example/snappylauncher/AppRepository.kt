package com.example.snappylauncher
import android.content.*
import android.content.pm.PackageManager
import kotlinx.coroutines.*
import java.util.concurrent.CopyOnWriteArraySet

object PackageEvents {
    private val listeners = CopyOnWriteArraySet<() -> Unit>()
    fun register(listener: () -> Unit) = listeners.add(listener)
    fun unregister(listener: () -> Unit) = listeners.remove(listener)
    fun notifyChanged() { listeners.forEach { it() } }
}

class PackageChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.data?.schemeSpecificPart?.let { IconCache.removePackage(it) }
        PackageEvents.notifyChanged()
    }
}

class AppRepository(private val context: Context) {
    suspend fun loadInstalledApps(iconSizePx: Int): List<AppUiModel> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveInfos = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION") pm.queryIntentActivities(mainIntent, 0)
        }
        val ownPackage = context.packageName
        resolveInfos
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != ownPackage }
            .map { info ->
                val pkgName = info.activityInfo.packageName
                val clsName = info.activityInfo.name
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkgName }
                val component = ComponentName(pkgName, clsName)
                val cacheKey = "$pkgName/$clsName"
                val bmp = IconCache.get(cacheKey) ?: run {
                    val b = IconCache.drawableToScaledBitmap(info.loadIcon(pm), iconSizePx)
                    IconCache.put(cacheKey, b)
                    b
                }
                AppUiModel(AppEntry(label, pkgName, clsName, component), bmp)
            }
            .sortedBy { it.entry.label.lowercase() }
    }
}
