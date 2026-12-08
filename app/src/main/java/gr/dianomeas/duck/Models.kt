package gr.dianomeas.duck

data class Order(
    val id: Long,
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val zip: String = "",
    val notes: String = "",
    val packages: Int = 1,
    val type: String = "delivery",   // delivery | pickup
    val priority: String = "auto",   // now | auto | end
    val pkgPos: String = "",         // θέση στο φορτηγό
    val pkgPhoto: String = "",       // path φωτογραφίας πακέτου
    val scheduledTime: String = ""       // π.χ. "14:30"
)

data class Customer(
    val phone: String,
    val name: String,
    val address: String,
    val lat: Double?,
    val lng: Double?
)

data class Stop(
    val order: Order,
    val lat: Double?,
    val lng: Double?,
    val km: Double?
)

data class Route(
    val id: Long,
    val date: String,           // yyyy-MM-dd
    val status: String,         // active | completed | cancelled
    val orders: List<Order>,
    val createdAt: Long = System.currentTimeMillis()
)

fun phoneKey(p: String): String = p.filter { it.isDigit() }.takeLast(10)

fun parseLL(s: String): Pair<Double, Double>? {
    val p = s.split(",", ";", " ").map { it.trim() }.filter { it.isNotEmpty() }
    if (p.size < 2) return null
    val a = p[0].toDoubleOrNull()
    val b = p[1].toDoubleOrNull()
    return if (a != null && b != null) Pair(a, b) else null
}
