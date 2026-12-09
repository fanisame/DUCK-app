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
    val scheduledTime: String = ""   // HH:mm ή κενό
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
    val km: Double? = null
)

data class Route(
    val id: Long,
    val date: String,
    val status: String = "active",
    val createdAt: Long = System.currentTimeMillis(),
    val orders: List<Order> = emptyList(),
    val km: Double = 0.0
)
