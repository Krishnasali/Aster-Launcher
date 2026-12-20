package dev.krishnasali.aster

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("aster", MODE_PRIVATE) }
    private val icons = LruCache<String, Bitmap>(80)
    private var loading: Job? = null
    var apps by mutableStateOf<List<Entry>?>(null)
        private set
    var homeEvent by mutableIntStateOf(0)
        private set
    var iconRevision by mutableIntStateOf(0)
        private set
    var defaultHome by mutableStateOf(false)
        private set

    private val changes = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            icons.evictAll()
            iconRevision++
            refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0xFF14141B.toInt()))
        ContextCompat.registerReceiver(this, changes, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        setContent { Launcher(this, prefs) }
    }

    override fun onDestroy() {
        unregisterReceiver(changes)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homeEvent++
    }

    override fun onResume() {
        super.onResume()
        defaultHome = if (Build.VERSION.SDK_INT >= 29) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName == packageName
        }
        refresh()
    }

    @Suppress("DEPRECATION")
    private fun refresh() {
        loading?.cancel()
        loading = lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val collator = Collator.getInstance()
                packageManager.queryIntentActivities(query, 0).mapNotNull { info ->
                    val a = info.activityInfo
                    if (!a.exported || a.packageName == packageName) return@mapNotNull null
                    val id = ComponentName(a.packageName, a.name).flattenToString()
                    val name = runCatching { info.loadLabel(packageManager).toString() }
                        .getOrDefault(a.packageName).lineSequence().first().trim().take(100)
                    Entry(id, name.ifBlank { a.packageName })
                }.distinctBy { it.id }.sortedWith { a, b -> collator.compare(a.name, b.name) }
            }
            apps = result
        }
    }

    suspend fun icon(id: String, revision: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$revision:$id"
        icons.get(key) ?: runCatching {
            val component = requireNotNull(ComponentName.unflattenFromString(id))
            packageManager.getActivityIcon(component).toBitmap(144, 144).also {
                icons.put(key, it)
            }
        }.getOrNull()
    }

    fun open(app: Entry) {
        val component = ComponentName.unflattenFromString(app.id) ?: return
        if (!tryStart(Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))) {
            toast("This app is no longer available")
            refresh()
        }
    }

    fun info(app: Entry) {
        if (!tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", app.pkg, null)))) toast("App info unavailable")
    }

    fun chooseHome() {
        if (Build.VERSION.SDK_INT >= 29 && !defaultHome) {
            val roles = getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) &&
                tryStart(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))) return
        }
        if (!tryStart(Intent(Settings.ACTION_HOME_SETTINGS))) {
            if (!tryStart(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))) {
                toast("Open Settings and search for Home app")
            }
        }
    }

    private fun tryStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: android.content.ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
