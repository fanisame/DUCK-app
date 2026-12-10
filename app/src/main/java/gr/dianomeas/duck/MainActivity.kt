package gr.dianomeas.duck

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    lateinit var state: AppState

    private var pendingAction: (() -> Unit)? = null
    private var pendingDenied: (() -> Unit)? = null

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        val ok = res.values.any { it }
        val action = pendingAction
        val denied = pendingDenied
        pendingAction = null
        pendingDenied = null
        if (ok) action?.invoke() else {
            toast("Χωρίς άδεια τοποθεσίας δεν δουλεύει το GPS.")
            denied?.invoke()
        }
    }

    // Η κάμερα του κινητού: η διαδρομή του αρχείου κρατιέται στο SharedPreferences,
    // ώστε να μη χάνεται η φωτογραφία αν το Android κλείσει την εφαρμογή όσο είναι ανοιχτή η κάμερα.
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val path = getSharedPreferences("duck", MODE_PRIVATE).getString("camPath", null)
        if (ok && path != null) {
            processPhoto(Uri.fromFile(File(path)))
        } else {
            toast("Η φωτογραφία ακυρώθηκε.")
        }
    }

    private var pendingPkgPhotoPath: String? = null
    private val pkgPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingPkgPhotoPath != null) {
            state.setDraft { it.copy(pkgPhoto = pendingPkgPhotoPath!!) }
            toast("Φωτογραφία πακέτου αποθηκεύτηκε.")
        }
    }
    
    fun takePackagePhoto() {
        val dir = File(cacheDir, "pkgs")
        dir.mkdirs()
        val file = File(dir, "pkg_${System.currentTimeMillis()}.jpg")
        pendingPkgPhotoPath = file.absolutePath
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pkgPhotoLauncher.launch(uri)
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) processPhoto(uri)
    }

    private val csvLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) importCsv(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state = AppState(applicationContext)
        StreetLookup.load(this)
        setContent { DuckTheme(state.darkMode) { DuckApp(this) } }
    }

    fun toast(m: String) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show()
    }

    // ---------- Άδεια τοποθεσίας ----------
    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun requireLocation(onDenied: () -> Unit = {}, action: () -> Unit) {
        if (hasLocationPermission()) {
            action()
            return
        }
        pendingAction = action
        pendingDenied = onDenied
        permLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    // ---------- Φωτογραφίες ----------
    fun takePhoto() {
        val dir = File(cacheDir, "slips").apply { mkdirs() }
        dir.listFiles()?.forEach { if (it.isFile) it.delete() }
        val f = File(dir, "slip-${System.currentTimeMillis()}.jpg")
        getSharedPreferences("duck", MODE_PRIVATE).edit().putString("camPath", f.absolutePath).apply()
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
        try {
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            toast("Δεν άνοιξε η κάμερα. Δοκίμασε από συλλογή.")
        }
    }

    fun pickPhoto() {
        galleryLauncher.launch("image/*")
    }

    private fun processPhoto(uri: Uri) {
        state.newDraft()
        if (state.trialExpired && state.apiKey.isBlank()) {
            state.aiStatus = "Η δοκιμαστική περίοδος έληξε. Βάλε δικό σου κλειδί xAI στις Ρυθμίσεις."
            return
        }
        if (state.apiKey.isBlank()) {
            state.aiStatus = "Βάλε το κλειδί xAI στις Ρυθμίσεις για αυτόματη ανάγνωση. Προς το παρόν συμπλήρωσε χειροκίνητα."
            return
        }
        state.aiStatus = "Διαβάζω το δελτίο…"
        lifecycleScope.launch {
            val bmp = withContext(Dispatchers.IO) { Photo.loadScaled(this@MainActivity, uri) }
            if (bmp == null) {
                state.aiStatus = "Δεν διαβάστηκε η φωτογραφία. Συμπλήρωσε χειροκίνητα."
                return@launch
            }
            val b64 = withContext(Dispatchers.IO) { Photo.toBase64(bmp) }
            val res = Grok.readSlip(state.apiKey, b64)
            res.onSuccess { r -> state.applyAi(r) }
            res.onFailure { e -> state.aiStatus = "Δεν διαβάστηκε: ${e.message ?: "άγνωστο σφάλμα"}" }
        }
    }

    // ---------- Διαδρομή ----------
    fun computeRoute() {
        if (state.orders.isEmpty()) {
            toast("Δεν υπάρχουν παραγγελίες.")
            return
        }
        state.computing = true
        val storeLa = state.storeLat
        val storeLn = state.storeLng
        // Fast path: use store location immediately if available
        if (storeLa != null && storeLn != null) {
            val (r, km) = buildRoute(state.orders, state.customers, storeLa, storeLn)
            state.route = r
            state.routeKm = km
            state.routeIdx = 0
            state.saveRoute("active")
            state.screen = "route"
            state.computing = false
            state.save()
            return
        }
        // Fallback to GPS
        val finish: (Double?, Double?) -> Unit = { la, ln ->
            val (r, km) = buildRoute(state.orders, state.customers, la, ln)
            state.route = r
            state.routeKm = km
            state.routeIdx = 0
            state.saveRoute("active")
            state.screen = "route"
            state.computing = false
            state.save()
            if (la == null) toast("Δεν βρέθηκε θέση GPS. Η σειρά ξεκινάει από την πρώτη στάση με στίγμα.")
        }
        requireLocation(onDenied = { finish(null, null) }) {
            getLocation(this) { p -> finish(p?.first, p?.second) }
        }
    }

    // ---------- CSV ----------
    fun pickCsv() {
        csvLauncher.launch("*/*")
    }

    private fun importCsv(uri: Uri) {
        try {
            val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            val rows = parseCsv(text.removePrefix("\uFEFF"))
            var n = 0
            rows.forEachIndexed { i, r ->
                if (i == 0 && r.firstOrNull()?.trim()?.lowercase() == "name") return@forEachIndexed
                val name = r.getOrElse(0) { "" }.trim()
                val phone = r.getOrElse(1) { "" }
                val addr = r.getOrElse(2) { "" }.trim()
                val lat = r.getOrElse(3) { "" }.trim().toDoubleOrNull()
                val lng = r.getOrElse(4) { "" }.trim().toDoubleOrNull()
                if (phoneKey(phone).length >= 6) {
                    state.upsertCustomer(phone, name, addr, lat, lng, persist = false)
                    n++
                }
            }
            state.save()
            toast("Φορτώθηκαν $n πελάτες.")
        } catch (e: Exception) {
            toast("Δεν διαβάστηκε το αρχείο.")
        }
    }

    fun exportCsv() {
        val sb = StringBuilder("name,phone,address,lat,lon\n")
        state.customers.values.forEach { c ->
            val cols = listOf(c.name, c.phone, c.address, c.lat?.toString() ?: "", c.lng?.toString() ?: "")
            sb.append(cols.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }).append("\n")
        }
        try {
            val dir = File(cacheDir, "exports").apply { mkdirs() }
            val f = File(dir, "duck-pelates.csv")
            f.writeText(sb.toString())
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
            val i = Intent(Intent.ACTION_SEND)
            i.type = "text/csv"
            i.putExtra(Intent.EXTRA_STREAM, uri)
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(i, "Εξαγωγή πελατολογίου"))
        } catch (e: Exception) {
            toast("Δεν έγινε η εξαγωγή.")
        }
    }
}
