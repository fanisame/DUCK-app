package gr.dianomeas.duck

import kotlin.math.*

/**
 * Σειρά: πρώτα "Τώρα", μετά "Αυτόματο", τελευταία "Τέλος".
 * Μέσα σε κάθε ομάδα: nearest-neighbor από το σημείο εκκίνησης
 * χρησιμοποιώντας διαθέσιμα στίγματα πελατών.
 */
fun buildRoute(
    orders: List<Order>,
    customers: Map<String, Customer>,
    startLat: Double?,
    startLng: Double?
): Pair<List<Stop>, Double> {
    val out = mutableListOf<Stop>()
    var currentLat = startLat
    var currentLng = startLng

    for (group in listOf("now", "auto", "end")) {
        val items = orders.filter { it.priority == group }.toMutableList()
        while (items.isNotEmpty()) {
            val next = if (currentLat != null && currentLng != null) {
                items.minByOrNull { o ->
                    val c = customers[phoneKey(o.phone)]
                    val la = c?.lat
                    val ln = c?.lng
                    if (la != null && ln != null) {
                        haversine(currentLat!!, currentLng!!, la, ln)
                    } else {
                        Double.MAX_VALUE
                    }
                } ?: items.first()
            } else {
                items.first()
            }
            items.remove(next)
            out.add(Stop(next, null, null, null))
            val c = customers[phoneKey(next.phone)]
            if (c?.lat != null && c.lng != null) {
                currentLat = c.lat
                currentLng = c.lng
            }
        }
    }
    return Pair(out, 0.0)
}

private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val R = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * R * asin(sqrt(a))
}
