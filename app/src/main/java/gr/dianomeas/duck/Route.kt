package gr.dianomeas.duck

/**
 * Σειρά: πρώτα "Τώρα", μετά "Αυτόματο", τελευταία "Τέλος".
 * Χωρίς χρήση στίγματος.
 */
fun buildRoute(
    orders: List<Order>,
    customers: Map<String, Customer>,
    startLat: Double?,
    startLng: Double?
): Pair<List<Stop>, Double> {
    val out = mutableListOf<Stop>()

    for (group in listOf("now", "auto", "end")) {
        val items = orders.filter { it.priority == group }
        for (o in items) {
            out.add(Stop(o, null, null, null))
        }
    }
    return Pair(out, 0.0)
}
