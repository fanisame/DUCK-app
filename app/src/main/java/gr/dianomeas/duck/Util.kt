package gr.dianomeas.duck

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast

fun openNav(ctx: Context, app: String, address: String, pin: Pair<Double, Double>?) {
    // Use pin only if registered, otherwise open with address search
    val url = if (app == "waze") {
        if (pin != null) "https://waze.com/ul?ll=${pin.first},${pin.second}&navigate=yes"
        else "https://waze.com/ul?q=${Uri.encode(address)}&navigate=yes"
    } else {
        if (pin != null) "https://www.google.com/maps/dir/?api=1&destination=${pin.first},${pin.second}"
        else "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(address)
    }
    val pkg = if (app == "waze") "com.waze" else "com.google.android.apps.maps"
    val base = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        ctx.startActivity(Intent(base).setPackage(pkg))
    } catch (e: Exception) {
        try {
            ctx.startActivity(base)
        } catch (e2: Exception) {
            Toast.makeText(ctx, "Δεν βρέθηκε εφαρμογή χαρτών.", Toast.LENGTH_LONG).show()
        }
    }
}

fun dial(ctx: Context, phone: String) {
    val n = phone.filter { it.isDigit() || it == '+' }
    if (n.length < 6) {
        Toast.makeText(ctx, "Δεν υπάρχει τηλέφωνο.", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n")))
    } catch (e: Exception) {
        Toast.makeText(ctx, "Δεν άνοιξε η κλήση.", Toast.LENGTH_SHORT).show()
    }
}

@SuppressLint("MissingPermission")
private fun lastKnown(lm: LocationManager, providers: List<String>): Pair<Double, Double>? {
    var best: Location? = null
    for (p in providers) {
        val l = try { lm.getLastKnownLocation(p) } catch (e: Exception) { null }
        if (l != null && (best == null || l.time > best.time)) best = l
    }
    val b = best
    return if (b != null) Pair(b.latitude, b.longitude) else null
}

/** Δίνει την τρέχουσα θέση (ή null). Η άδεια τοποθεσίας πρέπει να έχει δοθεί ήδη. */
@SuppressLint("MissingPermission")
fun getLocation(ctx: Context, cb: (Pair<Double, Double>?) -> Unit) {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).filter {
        try { lm.isProviderEnabled(it) } catch (e: Exception) { false }
    }
    if (providers.isEmpty()) {
        cb(null)
        return
    }
    try {
        if (Build.VERSION.SDK_INT >= 30) {
            lm.getCurrentLocation(providers.first(), null, ctx.mainExecutor) { loc ->
                if (loc != null) cb(Pair(loc.latitude, loc.longitude)) else cb(lastKnown(lm, providers))
            }
        } else {
            var done = false
            val handler = Handler(Looper.getMainLooper())
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (done) return
                    done = true
                    cb(Pair(location.latitude, location.longitude))
                }
            }
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(providers.first(), listener, Looper.getMainLooper())
            handler.postDelayed({
                if (!done) {
                    done = true
                    try { lm.removeUpdates(listener) } catch (e: Exception) { }
                    cb(lastKnown(lm, providers))
                }
            }, 12000)
        }
    } catch (e: Exception) {
        cb(lastKnown(lm, providers))
    }
}

fun parseCsv(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val cell = StringBuilder()
    var q = false
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (q) {
            if (c == '"' && i + 1 < text.length && text[i + 1] == '"') {
                cell.append('"')
                i++
            } else if (c == '"') {
                q = false
            } else {
                cell.append(c)
            }
        } else if (c == '"') {
            q = true
        } else if (c == ',') {
            row.add(cell.toString())
            cell.setLength(0)
        } else if (c == '\n') {
            row.add(cell.toString())
            cell.setLength(0)
            rows.add(row)
            row = mutableListOf()
        } else if (c != '\r') {
            cell.append(c)
        }
        i++
    }
    if (cell.isNotEmpty() || row.isNotEmpty()) {
        row.add(cell.toString())
        rows.add(row)
    }
    return rows.filter { r -> r.any { it.isNotBlank() } }
}


suspend fun geocodeAddress(ctx: Context, address: String): Pair<Double, Double>? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    if (address.isBlank()) return@withContext null
    try {
        val geocoder = android.location.Geocoder(ctx, java.util.Locale.getDefault())
        val results = if (android.os.Build.VERSION.SDK_INT >= 33) {
            kotlinx.coroutines.suspendCancellableCoroutine<List<android.location.Address>> { cont ->
                geocoder.getFromLocationName(address, 1, object : android.location.Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<android.location.Address>) {
                        cont.resume(addresses, null)
                    }
                    override fun onError(errorMessage: String?) {
                        cont.resume(emptyList(), null)
                    }
                })
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(address, 1) ?: emptyList()
        }
        if (results.isNotEmpty()) {
            val a = results[0]
            Pair(a.latitude, a.longitude)
        } else null
    } catch (e: Exception) {
        null
    }
}

fun phoneKey(phone: String): String {
    return phone.filter { it.isDigit() }
}


fun parseLL(text: String): Pair<Double, Double>? {
    val parts = text.split(",").map { it.trim() }
    if (parts.size < 2) return null
    val lat = parts[0].toDoubleOrNull() ?: return null
    val lng = parts[1].toDoubleOrNull() ?: return null
    return Pair(lat, lng)
}

