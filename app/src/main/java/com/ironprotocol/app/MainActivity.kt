package com.ironprotocol.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Length
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewAssetLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.reflect.KClass

class MainActivity : AppCompatActivity() {

    companion object {
        /** True while the app is on screen; rest-over alerts are only needed when it isn't. */
        @Volatile
        var isVisible = false
    }

    private lateinit var webView: WebView

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { emitNotificationStatus() }
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var pendingSaveContent: String? = null
    private var pendingSaveName: String? = null
    private var pendingSaveMime = "*/*"
    // Health Connect auto-sync runs once the page has loaded, then at most every 5 minutes
    private var pageReady = false
    private var lastAutoSyncMs = 0L
    // A notification button (Start session, Log scan, Open report) waiting for the page
    private var pendingAction: Pair<String, String>? = null

    private val hcPermissions = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class)
    )
    // Asked for together with the above; runs and workouts work without them
    private val bodyPermissions = setOf(
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class)
    )
    private val allPermissions = hcPermissions + bodyPermissions

    private fun hcStatusFor(granted: Set<String>): String = when {
        granted.containsAll(allPermissions) -> "connected"
        granted.containsAll(hcPermissions) -> "partial"
        else -> "permissions_needed"
    }

    private val requestHcPermissions = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        emitStatusToWeb(hcStatusFor(granted))
        if (granted.containsAll(hcPermissions)) pullRunsToWeb(daysBack = 30, silent = false)
        if (granted.containsAll(bodyPermissions)) pullBodyToWeb(daysBack = 30, silent = false)
    }

    private val openFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        fileChooserCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        fileChooserCallback = null
    }

    // Saves with the type the page asks for (application/json, text/calendar), so the file
    // is labelled correctly and shows up when picking it again
    private val saveFileLauncher = registerForActivityResult(
        object : ActivityResultContracts.CreateDocument("*/*") {
            override fun createIntent(context: Context, input: String): Intent =
                super.createIntent(context, input).setType(pendingSaveMime)
        }
    ) { uri ->
        val content = pendingSaveContent
        val name = pendingSaveName ?: ""
        pendingSaveContent = null
        pendingSaveName = null
        if (uri == null || content == null) {
            // Cancelled: the page must not count this as a backup
            callWeb("window.onFileSaved", JSONObject().put("ok", false).put("name", name).toString())
            return@registerForActivityResult
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val ok = try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    true
                } ?: false
            } catch (e: Exception) {
                false
            }
            callWeb("window.onFileSaved", JSONObject().put("ok", ok).put("name", name).toString())
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 15 always draws apps behind the system bars when they target SDK 35, so
        // do it on every version (light bar icons on the dark page) and pad the page below
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        IronNotifications.ensureChannels(this)
        takeAction(intent)

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#09090b"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT

            addJavascriptInterface(IronHealthBridge(), "IronHealth")

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

                override fun onPageFinished(view: WebView?, url: String?) {
                    pageReady = true
                    checkAndEmitStatus(autoSync = true)
                    deliverAction()
                    deliverActiveRest()
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    view: WebView?,
                    callback: ValueCallback<Array<Uri>>,
                    params: FileChooserParams
                ): Boolean {
                    fileChooserCallback?.onReceiveValue(null)
                    fileChooserCallback = callback
                    // Only real MIME types (".json" is an extension). Anything but an image picker
                    // shows all files: storage apps label .json backups inconsistently
                    val types = params.acceptTypes
                        .flatMap { it.split(",") }
                        .map { it.trim() }
                        .filter { "/" in it }
                    val imagesOnly = types.isNotEmpty() && types.all { it.startsWith("image/") }
                    openFileLauncher.launch(if (imagesOnly) types.toTypedArray() else arrayOf("*/*"))
                    return true
                }
            }
        }

        // Keep the page clear of the status bar, the gesture bar, a notch and the keyboard
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#09090b"))
            addView(webView)
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }

        setContentView(root)
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript("window.onNativeBack && window.onNativeBack()") { res ->
                    if (res != "true") {
                        // Hand this one press to Android (which only backgrounds the app on 12+),
                        // then take Back again so the page gets it when the app comes back
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })
    }

    override fun onStart() {
        super.onStart()
        isVisible = true
        IronNotifications.cancelRestNotifications(this)
        deliverActiveRest()
    }

    /** +15s may have been tapped on the lock screen; the page timer follows the alarm. */
    private fun deliverActiveRest() {
        if (!pageReady) return
        IronAlarms.activeRest(this)?.let { (endAt, _, _) ->
            callWeb("window.onRestEnd", JSONObject().put("endAt", endAt).toString())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeAction(intent)
    }

    /** Remembers the button tapped on a reminder and clears that reminder and its re-pings. */
    private fun takeAction(intent: Intent?) {
        val action = intent?.getStringExtra("action") ?: return
        val kind = intent.getStringExtra("kind") ?: ""
        intent.removeExtra("action")
        if (kind.isNotEmpty()) {
            IronAlarms.cancelRepings(this, kind)
            IronNotifications.cancelReminder(this, kind)
        }
        pendingAction = action to kind
        deliverAction()
    }

    private fun deliverAction() {
        val (action, kind) = pendingAction ?: return
        if (!pageReady) return
        pendingAction = null
        callWeb("window.onNotificationAction", JSONObject().put("action", action).put("kind", kind).toString())
    }

    override fun onStop() {
        super.onStop()
        isVisible = false
        // Leaving mid-rest: show the time left on the lock screen until the alarm fires
        IronAlarms.activeRest(this)?.let { (endAt, title, text) ->
            IronNotifications.countdown(this, endAt, title, text)
        }
    }

    override fun onResume() {
        super.onResume()
        // On a cold start the page isn't loaded yet; onPageFinished does the first check
        if (::webView.isInitialized && pageReady) {
            checkAndEmitStatus(autoSync = true)
            // Back from system settings: the user may have changed notification permissions
            emitNotificationStatus()
        }
    }

    private fun emitNotificationStatus() {
        callWeb(
            "window.onNotificationStatus",
            JSONObject()
                .put("granted", IronNotifications.enabled(this))
                .put("exact", IronAlarms.canExact(this))
                .toString()
        )
    }

    private fun getHcClient(): HealthConnectClient? {
        return if (HealthConnectClient.getSdkStatus(this) == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(this)
        } else null
    }

    private fun checkAndEmitStatus(autoSync: Boolean) {
        val status = HealthConnectClient.getSdkStatus(this)
        if (status != HealthConnectClient.SDK_AVAILABLE) {
            val code = if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED)
                "update_required" else "unavailable"
            emitStatusToWeb(code)
            return
        }
        val client = HealthConnectClient.getOrCreate(this)
        lifecycleScope.launch {
            try {
                val granted = client.permissionController.getGrantedPermissions()
                val ok = granted.containsAll(hcPermissions)
                emitStatusToWeb(hcStatusFor(granted))
                // Returning from a file picker or the lock screen shouldn't re-read 30 days each
                // time; the Sync Runs button is never throttled
                val now = System.currentTimeMillis()
                // Today's walking distance is one cheap query, so it isn't throttled
                if (ok && autoSync) pullWalkToWeb()
                if (ok && autoSync && now - lastAutoSyncMs > 5 * 60_000L) {
                    lastAutoSyncMs = now
                    pullRunsToWeb(daysBack = 30, silent = true)
                    pullBodyToWeb(daysBack = 30, silent = true)
                }
            } catch (e: Exception) {
                emitStatusToWeb("error:${e.message ?: "unknown"}")
            }
        }
    }

    private fun pullRunsToWeb(daysBack: Long, silent: Boolean) {
        val client = getHcClient() ?: return
        lifecycleScope.launch {
            try {
                val granted = client.permissionController.getGrantedPermissions()
                if (!granted.containsAll(hcPermissions)) {
                    emitStatusToWeb("permissions_needed")
                    return@launch
                }
                val end = Instant.now()
                val start = end.minus(Duration.ofDays(daysBack))
                val response = withContext(Dispatchers.IO) {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = ExerciseSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(start, end)
                        )
                    )
                }

                val runTypes = setOf(
                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
                )
                val arr = JSONArray()
                val zone = ZoneId.systemDefault()
                val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

                for (rec in response.records) {
                    if (rec.exerciseType !in runTypes) continue
                    // Runs this app wrote itself are already in its history; importing them
                    // back would revive runs you deleted in the app
                    if (rec.metadata.dataOrigin.packageName == packageName) continue
                    val secs = Duration.between(rec.startTime, rec.endTime).seconds
                    if (secs < 60) continue

                    val agg = withContext(Dispatchers.IO) {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                                timeRangeFilter = TimeRangeFilter.between(rec.startTime, rec.endTime)
                            )
                        )
                    }
                    val meters = agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0
                    val km = meters / 1000.0
                    if (km < 0.5) continue

                    val dateKey = rec.startTime.atZone(zone).toLocalDate().format(fmt)
                    arr.put(
                        JSONObject()
                            .put("date", dateKey)
                            .put("km", Math.round(km * 100.0) / 100.0)
                            .put("secs", secs)
                            .put("source", "hc")
                    )
                }

                val payload = JSONObject()
                    .put("runs", arr)
                    .put("silent", silent)
                    .toString()
                callWeb("window.onHealthRunsSynced", payload)
            } catch (e: Exception) {
                if (!silent) {
                    emitStatusToWeb("error:${e.message ?: "sync failed"}")
                }
            }
        }
    }

    /** Today's total distance (phone, watch or any app; Health Connect removes overlaps). */
    private fun pullWalkToWeb() {
        val client = getHcClient() ?: return
        lifecycleScope.launch {
            try {
                val zone = ZoneId.systemDefault()
                val today = java.time.LocalDate.now(zone)
                val start = today.atStartOfDay(zone).toInstant()
                val agg = withContext(Dispatchers.IO) {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(start, Instant.now())
                        )
                    )
                }
                val km = (agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0) / 1000.0
                callWeb(
                    "window.onHealthWalk",
                    JSONObject()
                        .put("date", today.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")))
                        .put("km", Math.round(km * 100.0) / 100.0)
                        .toString()
                )
            } catch (_: Exception) { }
        }
    }

    /** Every page of records in the range (Health Connect returns up to 1,000 per page). */
    private suspend fun <T : Record> readAll(
        client: HealthConnectClient, type: KClass<T>, start: Instant, end: Instant
    ): List<T> {
        val out = mutableListOf<T>()
        var token: String? = null
        do {
            val resp = client.readRecords(
                ReadRecordsRequest(recordType = type, timeRangeFilter = TimeRangeFilter.between(start, end), pageToken = token)
            )
            out += resp.records
            token = resp.pageToken
        } while (token != null)
        return out
    }

    /** Weigh-ins: the last weight (and body fat, if the scale app shares it) of each day. */
    private fun pullBodyToWeb(daysBack: Long, silent: Boolean) {
        val client = getHcClient() ?: return
        lifecycleScope.launch {
            try {
                val granted = client.permissionController.getGrantedPermissions()
                if (!granted.containsAll(bodyPermissions)) return@launch
                val end = Instant.now()
                val start = end.minus(Duration.ofDays(daysBack))
                val zone = ZoneId.systemDefault()
                val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                val weights = withContext(Dispatchers.IO) { readAll(client, WeightRecord::class, start, end) }
                val fats = withContext(Dispatchers.IO) { readAll(client, BodyFatRecord::class, start, end) }

                // date -> (time of reading, value); later readings that day win
                val kg = sortedMapOf<String, Pair<Long, Double>>()
                for (w in weights) {
                    if (w.metadata.dataOrigin.packageName == packageName) continue
                    val day = w.time.atZone(zone).toLocalDate().format(fmt)
                    val at = w.time.toEpochMilli()
                    if (at >= (kg[day]?.first ?: Long.MIN_VALUE)) kg[day] = at to w.weight.inKilograms
                }
                val fat = mutableMapOf<String, Pair<Long, Double>>()
                for (f in fats) {
                    if (f.metadata.dataOrigin.packageName == packageName) continue
                    val day = f.time.atZone(zone).toLocalDate().format(fmt)
                    val at = f.time.toEpochMilli()
                    if (at >= (fat[day]?.first ?: Long.MIN_VALUE)) fat[day] = at to f.percentage.value
                }

                val arr = JSONArray()
                for ((day, w) in kg) {
                    val o = JSONObject().put("date", day).put("kg", Math.round(w.second * 10.0) / 10.0)
                    fat[day]?.let { o.put("fat", Math.round(it.second * 10.0) / 10.0) }
                    arr.put(o)
                }
                callWeb("window.onHealthBodySynced", JSONObject().put("days", arr).put("silent", silent).toString())
            } catch (e: Exception) {
                if (!silent) emitStatusToWeb("error:${e.message ?: "weigh-in sync failed"}")
            }
        }
    }

    private fun emitStatusToWeb(status: String) {
        callWeb("window.onHealthStatus", JSONObject().put("status", status).toString())
    }

    private fun callWeb(fn: String, jsonArg: String) {
        val escaped = JSONObject.quote(jsonArg)
        runOnUiThread {
            webView.evaluateJavascript("$fn && $fn(JSON.parse($escaped));", null)
        }
    }

    inner class IronHealthBridge {

        @JavascriptInterface
        fun checkStatus() {
            checkAndEmitStatus(autoSync = false)
        }

        @JavascriptInterface
        fun requestPermissions() {
            val status = HealthConnectClient.getSdkStatus(this@MainActivity)
            if (status != HealthConnectClient.SDK_AVAILABLE) {
                emitStatusToWeb("unavailable")
                return
            }
            runOnUiThread {
                requestHcPermissions.launch(allPermissions)
            }
        }

        @JavascriptInterface
        fun syncRuns(daysBack: Int) {
            pullRunsToWeb(daysBack.toLong().coerceIn(1, 30), silent = false)
            pullBodyToWeb(daysBack.toLong().coerceIn(1, 30), silent = false)
            pullWalkToWeb()
        }

        @JavascriptInterface
        fun logWorkout(
            clientId: String,
            title: String,
            notes: String,
            startMs: Long,
            endMs: Long,
            isMobility: Boolean
        ) {
            val client = getHcClient() ?: return
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val granted = client.permissionController.getGrantedPermissions()
                    if (!granted.containsAll(hcPermissions)) return@launch

                    val endInst = Instant.ofEpochMilli(endMs)
                    val safeStartMs = if (endMs - startMs < 60_000L) endMs - 60_000L else startMs
                    val startInst = Instant.ofEpochMilli(safeStartMs)
                    val offset = ZoneId.systemDefault().rules.getOffset(startInst)

                    val record = ExerciseSessionRecord(
                        startTime = startInst,
                        startZoneOffset = offset,
                        endTime = endInst,
                        endZoneOffset = offset,
                        metadata = Metadata.manualEntry(clientRecordId = clientId),
                        exerciseType = if (isMobility)
                            ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING
                        else
                            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
                        title = title,
                        notes = notes.ifBlank { null }
                    )
                    client.insertRecords(listOf(record))
                    callWeb(
                        "window.onHealthWorkoutLogged",
                        JSONObject().put("ok", true).put("title", title).toString()
                    )
                } catch (e: Exception) {
                    callWeb(
                        "window.onHealthWorkoutLogged",
                        JSONObject().put("ok", false).put("error", e.message ?: "write failed").toString()
                    )
                }
            }
        }

        @JavascriptInterface
        fun logRun(clientId: String, startMs: Long, endMs: Long, km: Double) {
            val client = getHcClient() ?: return
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val granted = client.permissionController.getGrantedPermissions()
                    if (!granted.containsAll(hcPermissions)) return@launch

                    val startInst = Instant.ofEpochMilli(startMs)
                    val endInst = Instant.ofEpochMilli(endMs)
                    val offset = ZoneId.systemDefault().rules.getOffset(startInst)

                    val sessionRec = ExerciseSessionRecord(
                        startTime = startInst,
                        startZoneOffset = offset,
                        endTime = endInst,
                        endZoneOffset = offset,
                        metadata = Metadata.manualEntry(clientRecordId = clientId),
                        exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                        title = "Iron Protocol · Run"
                    )
                    val distRec = DistanceRecord(
                        startTime = startInst,
                        startZoneOffset = offset,
                        endTime = endInst,
                        endZoneOffset = offset,
                        distance = Length.meters(km * 1000.0),
                        metadata = Metadata.manualEntry(clientRecordId = "${clientId}_dist")
                    )
                    client.insertRecords(listOf(sessionRec, distRec))
                } catch (_: Exception) { }
            }
        }

        /** Removes a run this app logged (session and distance), when you delete it in the app. */
        @JavascriptInterface
        fun deleteRun(clientId: String) {
            val client = getHcClient() ?: return
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val granted = client.permissionController.getGrantedPermissions()
                    if (!granted.containsAll(hcPermissions)) return@launch
                    client.deleteRecords(ExerciseSessionRecord::class, emptyList(), listOf(clientId))
                    client.deleteRecords(DistanceRecord::class, emptyList(), listOf("${clientId}_dist"))
                } catch (_: Exception) { }
            }
        }

        // --- Notifications ---

        @JavascriptInterface
        fun notificationStatus() {
            emitNotificationStatus()
        }

        /** Android 13+ asks the user; older versions allow notifications by default. */
        @JavascriptInterface
        fun requestNotifications() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runOnUiThread { requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            } else {
                emitNotificationStatus()
            }
        }

        /** For when notifications were blocked: the app's own notification settings page. */
        @JavascriptInterface
        fun openNotificationSettings() {
            runOnUiThread {
                startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                )
            }
        }

        /** Android 12+: the "Alarms & reminders" switch that lets rest alerts fire on time. */
        @JavascriptInterface
        fun openExactAlarmSettings() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runOnUiThread {
                    startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
                    )
                }
            }
        }

        @JavascriptInterface
        fun startRestAlert(endAtMs: Double, title: String, text: String) {
            IronAlarms.scheduleRest(this@MainActivity, endAtMs.toLong(), title, text)
        }

        @JavascriptInterface
        fun cancelRestAlert() {
            IronAlarms.cancelRest(this@MainActivity)
        }

        @JavascriptInterface
        fun setReminders(json: String) {
            IronAlarms.saveReminders(this@MainActivity, json)
        }

        @JavascriptInterface
        fun saveTextFile(filename: String, mimeType: String, content: String) {
            pendingSaveContent = content
            pendingSaveName = filename
            pendingSaveMime = mimeType.ifBlank { "*/*" }
            runOnUiThread {
                saveFileLauncher.launch(filename)
            }
        }
    }
}
