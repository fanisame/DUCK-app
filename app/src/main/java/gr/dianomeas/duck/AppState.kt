package gr.dianomeas.duck

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppState(private val context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("duck", Context.MODE_PRIVATE)

    var orders by mutableStateOf(listOf<Order>())
    var customers by mutableStateOf(mapOf<String, Customer>())
    var apiKey by mutableStateOf("")
    var mapsApiKey by mutableStateOf("")
    var firstLaunch by mutableStateOf(0L)
    var mapApp by mutableStateOf("waze")
    var darkMode by mutableStateOf(true)
    var workZips by mutableStateOf(setOf<String>())
    var storeLat by mutableStateOf<Double?>(null)
    var storeLng by mutableStateOf<Double?>(null)

    var screen by mutableStateOf("orders")
    var draft by mutableStateOf<Order?>(null)
    var draftLL by mutableStateOf("")
    var aiStatus by mutableStateOf("")

    var route by mutableStateOf(listOf<Stop>())
    var routeIdx by mutableStateOf(0)
    var routeKm by mutableStateOf(0.0)
    var routes by mutableStateOf(listOf<Route>())
    var currentRouteId by mutableStateOf<Long?>(null)
    var pendingRoute by mutableStateOf<Route?>(null)
    var computing by mutableStateOf(false)

    init { 
        load()
        loadRoutes()
        // Restore last screen if there is an active route, otherwise start at orders
        if (route.isEmpty()) screen = "orders"
    }

    private fun load() {
        apiKey = sp.getString("apiKey", "") ?: ""
        mapsApiKey = sp.getString("mapsApiKey", "") ?: ""
        firstLaunch = sp.getLong("firstLaunch", 0L)
        mapApp = sp.getString("mapApp", "waze") ?: "waze"
        darkMode = sp.getBoolean("dark_mode", true)
        workZips = sp.getStringSet("workZips", emptySet()) ?: emptySet()
        storeLat = sp.getString("storeLat", null)?.toDoubleOrNull()
        storeLng = sp.getString("storeLng", null)?.toDoubleOrNull()
        try {
            val a = JSONArray(sp.getString("orders", "[]"))
            orders = (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Order(
                    id = o.getLong("id"),
                    name = o.optString("name"),
                    phone = o.optString("phone"),
                    address = o.optString("address"),
                    zip = o.optString("zip"),
                    notes = o.optString("notes"),
                    packages = o.optInt("packages", 1),
                    type = o.optString("type", "delivery"),
                    priority = o.optString("priority", "auto"),
                    pkgPos = o.optString("pkgPos"),
                    pkgPhoto = o.optString("pkgPhoto"),
                    scheduledTime = o.optString("scheduledTime")
                )
            }
        } catch (e: Exception) {
            orders = emptyList()
        }
        try {
            val a = JSONArray(sp.getString("customers", "[]"))
            customers = (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Customer(
                    phone = o.optString("phone"),
                    name = o.optString("name"),
                    address = o.optString("address"),
                    lat = if (o.has("lat") && !o.isNull("lat")) o.getDouble("lat") else null,
                    lng = if (o.has("lng") && !o.isNull("lng")) o.getDouble("lng") else null
                )
            }.associateBy { it.phone }
        } catch (e: Exception) {
            customers = emptyMap()
        }
        // Restore route
        try {
            val ra = JSONArray(sp.getString("route", "[]"))
            route = (0 until ra.length()).map { i ->
                val o = ra.getJSONObject(i)
                val ord = Order(
                    id = o.getLong("id"),
                    name = o.optString("name"),
                    phone = o.optString("phone"),
                    address = o.optString("address"),
                    zip = o.optString("zip"),
                    notes = o.optString("notes"),
                    packages = o.optInt("packages", 1),
                    type = o.optString("type", "delivery"),
                    priority = o.optString("priority", "auto"),
                    pkgPos = o.optString("pkgPos"),
                    pkgPhoto = o.optString("pkgPhoto"),
                    scheduledTime = o.optString("scheduledTime")
                )
                Stop(
                    order = ord,
                    lat = if (o.has("lat") && !o.isNull("lat")) o.getDouble("lat") else null,
                    lng = if (o.has("lng") && !o.isNull("lng")) o.getDouble("lng") else null,
                    km = if (o.has("km") && !o.isNull("km")) o.getDouble("km") else null
                )
            }
            routeIdx = sp.getInt("routeIdx", 0)
            routeKm = sp.getString("routeKm", "0")?.toDoubleOrNull() ?: 0.0
            screen = sp.getString("screen", "orders") ?: "orders"
        } catch (e: Exception) {
            route = emptyList()
        }
    }

    fun save() {
        val oa = JSONArray()
        orders.forEach { o ->
            oa.put(
                JSONObject().put("id", o.id).put("name", o.name).put("phone", o.phone)
                    .put("address", o.address).put("zip", o.zip).put("notes", o.notes).put("packages", o.packages)
                    .put("type", o.type).put("priority", o.priority)
                    .put("pkgPos", o.pkgPos).put("pkgPhoto", o.pkgPhoto).put("scheduledTime", o.scheduledTime)
            )
        }
        val ca = JSONArray()
        customers.values.forEach { c ->
            val j = JSONObject().put("phone", c.phone).put("name", c.name).put("address", c.address)
            val la = c.lat
            val ln = c.lng
            if (la != null && ln != null) {
                j.put("lat", la)
                j.put("lng", ln)
            }
            ca.put(j)
        }
        val ra = JSONArray()
        route.forEach { st ->
            val o = st.order
            val j = JSONObject()
                .put("id", o.id).put("name", o.name).put("phone", o.phone)
                .put("address", o.address).put("zip", o.zip).put("notes", o.notes).put("packages", o.packages)
                .put("type", o.type).put("priority", o.priority)
                .put("pkgPos", o.pkgPos).put("pkgPhoto", o.pkgPhoto).put("scheduledTime", o.scheduledTime)
            if (st.lat != null) j.put("lat", st.lat)
            if (st.lng != null) j.put("lng", st.lng)
            if (st.km != null) j.put("km", st.km)
            ra.put(j)
        }
        sp.edit()
            .putString("orders", oa.toString())
            .putString("customers", ca.toString())
            .putString("apiKey", apiKey)
            .putString("mapsApiKey", mapsApiKey)
            .putLong("firstLaunch", firstLaunch)
            .putString("mapApp", mapApp)
            .putBoolean("dark_mode", darkMode)
            .putStringSet("workZips", workZips)
            .putString("storeLat", storeLat?.toString())
            .putString("storeLng", storeLng?.toString())
            .putString("route", ra.toString())
            .putInt("routeIdx", routeIdx)
            .putString("routeKm", routeKm.toString())
            .putString("screen", screen)
            .apply()
        saveRoutes()
    }

    // ---------- Πελάτες ----------
    fun customerFor(phone: String): Customer? {
        val k = phoneKey(phone)
        return if (k.length >= 6) customers[k] else null
    }

    fun pinFor(o: Order): Pair<Double, Double>? = null

    fun hasPin(o: Order): Boolean = false

    fun upsertCustomer(
        phone: String, name: String, address: String,
        lat: Double? = null, lng: Double? = null, persist: Boolean = true
    ) {
        val k = phoneKey(phone)
        if (k.length < 6) return
        val old = customers[k]
        // Αν άλλαξε η διεύθυνση, το παλιό στίγμα δεν ισχύει πια
        val addrChanged = old != null && address.isNotBlank() && old.address != address
        val c = Customer(
            phone = k,
            name = name.ifBlank { old?.name ?: "" },
            address = address.ifBlank { old?.address ?: "" },
            lat = lat ?: if (addrChanged) null else old?.lat,
            lng = lng ?: if (addrChanged) null else old?.lng
        )
        customers = customers + Pair(k, c)
        if (persist) save()
    }

    fun deleteCustomer(c: Customer) {
        customers = customers - c.phone
        save()
    }

    // ---------- Παραγγελίες ----------
    fun newDraft() {
        draft = Order(id = System.currentTimeMillis())
        draftLL = ""
        aiStatus = ""
        screen = "edit"
    }

    fun editOrder(o: Order) {
        draft = o
        draftLL = ""
        aiStatus = ""
        screen = "edit"
    }

    fun setDraft(transform: (Order) -> Order) {
        val d = draft ?: return
        draft = transform(d)
    }

    fun onPhoneChange(v: String) {
        val d = draft ?: return
        var n = d.copy(phone = v)
        val c = customerFor(v)
        if (c != null) {
            if (n.name.isBlank()) n = n.copy(name = c.name)
            if (n.address.isBlank()) n = n.copy(address = c.address)
            val la = c.lat
            val ln = c.lng
            if (draftLL.isBlank() && la != null && ln != null) draftLL = "$la, $ln"
        }
        draft = n
    }

    fun applyAi(r: AiResult) {
        val d = draft ?: return
        if (r.phone.isBlank() && r.address.length < 5) {
            aiStatus = "Δεν διάβασε σωστά το δελτίο. Συμπλήρωσε χειροκίνητα."
            return
        }
        val known = customerFor(r.phone)
        draft = d.copy(
            name = d.name.ifBlank { r.name.ifBlank { known?.name ?: "" } },
            phone = if (d.phone.isBlank()) r.phone else d.phone,
            address = d.address.ifBlank { r.address.ifBlank { known?.address ?: "" } },
            zip = if (d.zip.filter { it.isDigit() }.length == 5) d.zip else r.zip,
            notes = d.notes.ifBlank { r.notes }
        )
        val la = known?.lat
        val ln = known?.lng
        if (draftLL.isBlank() && la != null && ln != null) draftLL = "$la, $ln"
        aiStatus = "Έλεγξε τα στοιχεία πριν την αποθήκευση."
    }

    fun saveDraft(): Boolean {
        val d = draft ?: return false
        if (d.name.isBlank() && d.phone.isBlank() && d.address.isBlank()) return false
        val zipClean = d.zip.filter { it.isDigit() }
        if (zipClean.length != 5) return false
        if (workZips.isNotEmpty() && zipClean !in workZips) {
            aiStatus = "Ο Τ.Κ. $zipClean δεν ανήκει στις περιοχές σου"
            return false
        }
        val ll = parseLL(draftLL)
        upsertCustomer(d.phone, d.name, d.address, ll?.first, ll?.second, persist = false)
        orders = if (orders.any { it.id == d.id }) orders.map { if (it.id == d.id) d else it } else orders + d
        // Update active route stops with the edited order
        route = route.map { if (it.order.id == d.id) it.copy(order = d) else it }
        draft = null
        screen = "orders"
        save()
        
        // Geocode address immediately so it appears on map
        if (d.address.isNotBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                val query = buildString {
                    append(d.address)
                    if (d.zip.isNotBlank()) append(", ").append(d.zip)
                    append(", Ελλάδα")
                }
                val pin = geocodeAddress(context, query)
                if (pin != null) {
                    val key = phoneKey(d.phone)
                    val existing = customers[key]
                    if (existing != null) {
                        customers = customers + (key to existing.copy(lat = pin.first, lng = pin.second))
                        save()
                    }
                }
            }
        }
        return true
    }

    fun deleteOrder(o: Order) {
        orders = orders.filter { it.id != o.id }
        route = emptyList()
        routeIdx = 0
        save()
    }

    // ---------- Διαδρομή ----------
    
    fun skipCurrent() {
        if (routeIdx >= route.size) return
        val current = route[routeIdx]
        val remaining = route.toMutableList()
        remaining.removeAt(routeIdx)
        remaining.add(current) // move to end
        // Re-optimize remaining from current position if possible
        route = remaining
        // Keep same index so next is shown (or 0 if end)
        if (routeIdx >= route.size) routeIdx = 0
        save()
    }

    fun nearbyOnFoot(radiusMeters: Double = 100.0): List<Stop> = emptyList()

    fun markDelivered(): Stop? {
        val st = route.getOrNull(routeIdx) ?: return null
        orders = orders.filter { it.id != st.order.id }
        route = route.filter { it.order.id != st.order.id }
        routeIdx = routeIdx.coerceAtMost(route.size - 1).coerceAtLeast(0)
        save()
        
        // Update the saved route so completed orders don't come back
        if (currentRouteId != null) {
            if (orders.isEmpty()) {
                // All done - mark route as completed
                routes = routes.map { 
                    if (it.id == currentRouteId) it.copy(status = "completed", orders = emptyList()) 
                    else it 
                }
                currentRouteId = null
            } else {
                // Still active - update remaining orders
                routes = routes.map { 
                    if (it.id == currentRouteId) it.copy(orders = orders) 
                    else it 
                }
            }
            saveRoutes()
        }
        
        if (routeIdx < route.size) return route[routeIdx]
        route = emptyList()
        routeIdx = 0
        screen = "done"
        return null
    }

    fun saveRoute(status: String = "active") {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val id = currentRouteId ?: System.currentTimeMillis()
        val route = Route(id = id, date = date, status = status, orders = orders)
        routes = routes.filter { it.id != id } + route
        currentRouteId = id
        saveRoutes()
    }
    
    fun loadLastRoute() {
        val last = routes.filter { it.status == "active" }.maxByOrNull { it.createdAt }
        if (last != null) {
            orders = last.orders
            currentRouteId = last.id
        }
    }
    
    private fun saveRoutes() {
        val a = JSONArray()
        routes.forEach { r ->
            val o = JSONObject()
            o.put("id", r.id)
            o.put("date", r.date)
            o.put("status", r.status)
            o.put("createdAt", r.createdAt)
            val ordersArr = JSONArray()
            r.orders.forEach { ord ->
                val oo = JSONObject()
                oo.put("id", ord.id)
                oo.put("name", ord.name)
                oo.put("phone", ord.phone)
                oo.put("address", ord.address)
                oo.put("zip", ord.zip)
                oo.put("notes", ord.notes)
                oo.put("packages", ord.packages)
                oo.put("type", ord.type)
                oo.put("priority", ord.priority)
                oo.put("pkgPos", ord.pkgPos)
                oo.put("pkgPhoto", ord.pkgPhoto)
                oo.put("scheduledTime", ord.scheduledTime)
                ordersArr.put(oo)
            }
            o.put("orders", ordersArr)
            a.put(o)
        }
        sp.edit().putString("routes", a.toString()).apply()
    }
    
    private fun loadRoutes() {
        try {
            val a = JSONArray(sp.getString("routes", "[]"))
            routes = (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                val ordersArr = o.getJSONArray("orders")
                val ordersList = (0 until ordersArr.length()).map { j ->
                    val ord = ordersArr.getJSONObject(j)
                    Order(
                        id = ord.getLong("id"),
                        name = ord.optString("name"),
                        phone = ord.optString("phone"),
                        address = ord.optString("address"),
                        zip = ord.optString("zip"),
                        notes = ord.optString("notes"),
                        packages = ord.optInt("packages", 1),
                        type = ord.optString("type", "delivery"),
                        priority = ord.optString("priority", "auto"),
                        pkgPos = ord.optString("pkgPos"),
                        pkgPhoto = ord.optString("pkgPhoto"),
                        scheduledTime = ord.optString("scheduledTime")
                    )
                }
                Route(
                    id = o.getLong("id"),
                    date = o.optString("date"),
                    status = o.optString("status", "active"),
                    orders = ordersList,
                    createdAt = o.optLong("createdAt", 0)
                )
            }
        } catch (e: Exception) {
            routes = emptyList()
        }
    }

}