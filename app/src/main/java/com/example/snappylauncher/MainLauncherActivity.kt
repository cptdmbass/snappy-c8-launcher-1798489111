package com.example.snappylauncher
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.*
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.snappylauncher.databinding.ActivityMainLauncherBinding
import kotlinx.coroutines.*

class MainLauncherActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainLauncherBinding
    private lateinit var repository: AppRepository
    private lateinit var adapter: AppGridAdapter
    private var allApps: List<AppUiModel> = emptyList()
    private var ecoModeEnabled = true
    private var filterJob: Job? = null
    private val onPackageChanged: () -> Unit = { runOnUiThread { refreshApps() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainLauncherBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = AppRepository(this)
        adapter = AppGridAdapter({ launchApp(it) }, { openAppInfo(it) })
        binding.appsRecyclerView.layoutManager = GridLayoutManager(this, 4)
        binding.appsRecyclerView.setHasFixedSize(true)
        binding.appsRecyclerView.itemAnimator = null
        binding.appsRecyclerView.adapter = adapter
        setupSearch()
        setupEcoMode()
        setupBackHandling()
        PackageEvents.register(onPackageChanged)
        refreshApps()
    }

    override fun onDestroy() {
        PackageEvents.unregister(onPackageChanged)
        super.onDestroy()
    }

    private fun setupBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.searchInput.text?.isNotEmpty() == true) binding.searchInput.text?.clear()
            }
        })
    }

    private fun setupSearch() {
        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim()?.lowercase().orEmpty()
                filterJob?.cancel()
                filterJob = lifecycleScope.launch {
                    delay(60L)
                    val filtered = if (query.isEmpty()) allApps else allApps.filter { it.entry.label.lowercase().contains(query) }
                    adapter.submitList(filtered)
                    updateStatusText(filtered.size, query.isNotEmpty())
                }
            }
        })
    }

    private fun setupEcoMode() {
        applyEcoVisuals()
        binding.ecoModeButton.setOnClickListener { ecoModeEnabled = !ecoModeEnabled; applyEcoVisuals() }
    }

    private fun applyEcoVisuals() {
        if (ecoModeEnabled) {
            binding.rootContainer.setBackgroundColor(Color.parseColor("#090D16"))
            binding.searchInput.setBackgroundColor(Color.parseColor("#131B2E"))
            binding.ecoModeButton.text = "Eco: ON"
        } else {
            binding.rootContainer.setBackgroundColor(Color.parseColor("#0F172A"))
            binding.searchInput.setBackgroundColor(Color.parseColor("#1E293B"))
            binding.ecoModeButton.text = "Eco: OFF"
        }
        updateStatusText(adapter.itemCount, binding.searchInput.text?.isNotEmpty() == true)
    }

    private fun refreshApps() {
        val iconPx = (48 * resources.displayMetrics.density).toInt()
        lifecycleScope.launch {
            val loaded = repository.loadInstalledApps(iconPx)
            allApps = loaded
            val query = binding.searchInput.text?.toString()?.trim()?.lowercase().orEmpty()
            val listToShow = if (query.isEmpty()) loaded else loaded.filter { it.entry.label.lowercase().contains(query) }
            adapter.submitList(listToShow)
            updateStatusText(listToShow.size, query.isNotEmpty())
        }
    }

    private fun launchApp(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = app.componentName
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, "Unable to open ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAppInfo(app: AppEntry): Boolean {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${app.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        return true
    }

    private fun updateStatusText(shownCount: Int, isFiltered: Boolean) {
        val modeLabel = if (ecoModeEnabled) "Eco power profile" else "Standard profile"
        val appLabel = if (isFiltered) "$shownCount matching" else "$shownCount apps"
        binding.statusBarText.text = "$appLabel • $modeLabel"
    }
}
