package gr.dianomeas.duck

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

fun haversineKm(aLat: Double, aLng: Double, bLat: Double, bLng: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(bLat - aLat)
    val dLng = Math.toRadians(bLng - aLng)
    val x = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLng / 2).pow(2)
    return 2 * r * asin(sqrt(x))
}

fun pinOf(customers: Map<String, Customer>, phone: String): Pair<Double, Double>? {
    val c = customers[phoneKey(phone)] ?: return null
    val la = c.lat ?: return null
    val ln = c.lng ?: return null
    return Pair(la, ln)
}

/**
 * Σειρά: πρώτα "Τώρα", μετά "Αυτόματο", τελευταία "Τέλος".
 * Μέσα σε κάθε ομάδα: πρώτη η πιο κοντινή (nearest-first) από την τρέχουσα θέση.
 * Παραγγελίες χωρίς στίγμα μπαίνουν στο τέλος της ομάδας τους.
 */
fun buildRoute(
    orders: List<Order>,
    customers: Map<String, Customer>,
    startLat: Double?,
    startLng: Double?
): Pair<List<Stop>, Double> {
    var curLat: Double? = startLat
    var curLng: Double? = startLng
    var total = 0.0
    val out = mutableListOf<Stop>()

    for (group in listOf("now", "auto", "end")) {
        val items = orders.filter { it.priority == group }
        val pending = items.filter { pinOf(customers, it.phone) != null }.toMutableList()
        val noPin = items.filter { pinOf(customers, it.phone) == null }

        while (pending.isNotEmpty()) {
            var best = pending[0]
            var bestKm: Double? = null
            val cl = curLat
            val cn = curLng
            if (cl != null && cn != null) {
                var bd = Double.MAX_VALUE
                for (o in pending) {
                    val p = pinOf(customers, o.phone) ?: continue
                    val d = haversineKm(cl, cn, p.first, p.second)
                    if (d < bd) {
                        bd = d
                        best = o
                    }
                }
                bestKm = bd
            }
            pending.remove(best)
            val pin = pinOf(customers, best.phone)
            val la = pin?.first
            val ln = pin?.second
            if (bestKm != null) total += bestKm
            out.add(Stop(best, la, ln, bestKm))
            curLat = la
            curLng = ln
        }
        for (o in noPin) out.add(Stop(o, null, null, null))
    }
    return Pair(out, total)
}
