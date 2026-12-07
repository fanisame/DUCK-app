package gr.dianomeas.duck

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.compose.material.icons.filled.Map

private val Green = Color(0xFF2E9E5B)
private val Amber = Color(0xFFF2A900)
private val Ink = Color(0xFF1D1D1B)
private val DarkBg = Color(0xFF121212)
private val CardBg = Color(0xFF1E1E1E)

@Composable
fun DuckTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val colors = if (dark) {
        darkColorScheme(
            primary = Amber,
            onPrimary = Ink,
            secondary = Green,
            background = DarkBg,
            surface = CardBg,
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF1976D2),
            onPrimary = Color.White,
            secondary = Green,
            background = Color(0xFFF5F0E6), // απαλό μπεζ
            surface = Color(0xFFFFFBF5),
            onBackground = Color.Black,
            onSurface = Color.Black,
            surfaceVariant = Color(0xFFEEEEEE),
            onSurfaceVariant = Color(0xFF333333)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun DuckApp(act: MainActivity) {
    val s = act.state
    var showBar by remember { mutableStateOf(false) }
    
    Scaffold { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (s.screen) {
                    "orders" -> OrdersScreen(act)
                    "edit" -> EditScreen(act)
                    "route" -> RouteScreen(act)
                    "stop" -> StopScreen(act)
                    "done" -> DoneScreen(act)
                    "history" -> HistoryScreen(act)
                    "customers" -> CustomersScreen(act)
                    "settings" -> SettingsScreen(act)
                    "map" -> MapScreen(act)
                    else -> OrdersScreen(act)
                }
            }
            if (s.screen !in listOf("edit", "done")) {
                // Industrial bottom navigation for main flow
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (s.darkMode) Color(0xFF1A1A1A) else Color(0xFF4A4A4A))
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IndustrialBtn(
                        icon = Icons.Default.List,
                        label = "Παραγγ.",
                        selected = s.screen == "orders",
                        onClick = { s.screen = "orders" }
                    )
                    IndustrialBtn(
                        icon = Icons.Default.Route,
                        label = "Δρομ.",
                        selected = s.screen == "route",
                        onClick = { if (s.route.isNotEmpty()) s.screen = "route" else act.toast("Δεν υπάρχει δρομολόγιο") }
                    )
                    IndustrialBtn(
                        icon = Icons.Default.LocalShipping,
                        label = "Παράδ.",
                        selected = s.screen == "stop",
                        onClick = { if (s.route.isNotEmpty()) s.screen = "stop" else act.toast("Δεν υπάρχει ενεργή στάση") }
                    )
                    IndustrialBtn(
                        icon = Icons.Default.Map,
                        label = "Χάρτης",
                        selected = s.screen == "map",
                        onClick = { s.screen = "map" }
                    )
                    IndustrialBtn(
                        icon = Icons.Default.Settings,
                        label = "Ρυθμ.",
                        selected = s.screen == "settings",
                        onClick = { s.screen = "settings" }
                    )
                }
            }
        }
    }
}


@Composable
fun OrdersScreen(act: MainActivity) {
    val s = act.state
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (s.currentRouteId != null) {
                    TextButton(onClick = { s.screen = "history" }) { Text("← Πίσω") }
                    Spacer(Modifier.width(4.dp))
                }
                Text("D.U.C.K.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text("Ups by Kedros", color = Amber, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Text("Delivery Utility Central Kit", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            Spacer(Modifier.height(16.dp))
            
            // Circular icon buttons like original
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CircularBtn(icon = Icons.Default.CameraAlt, label = "Κάμερα", color = Amber, onClick = { act.takePhoto() })
                CircularBtn(icon = Icons.Default.PhotoLibrary, label = "Συλλογή", color = Color(0xFF555555), onClick = { act.pickPhoto() })
                CircularBtn(icon = Icons.Default.Edit, label = "Χειροκίνητα", color = Color(0xFF555555), onClick = { s.newDraft() })
                if (s.orders.isNotEmpty()) {
                    CircularBtn(
                        icon = if (s.computing) Icons.Default.HourglassEmpty else Icons.Default.Navigation,
                        label = "Διαδρομή",
                        color = Green,
                        onClick = { if (!s.computing) act.computeRoute() }
                    )
                }
                if (s.route.isNotEmpty()) {
                    CircularBtn(
                        icon = Icons.Default.PlayArrow,
                        label = "Συνέχεια",
                        color = Color(0xFF2196F3),
                        onClick = { s.screen = "route" }
                    )
                }
            }
        }
        
        if (s.orders.isEmpty()) {
            item { 
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Δεν υπάρχουν ενεργές παραγγελίες.\nΦωτογράφισε δελτίο ή καταχώρησε χειροκίνητα.",
                        modifier = Modifier.padding(24.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        
        items(s.orders, key = { it.id }) { o -> OrderCard(act, o) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun OrderCard(act: MainActivity, o: Order) {
    val s = act.state
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    
    val cardColor = if (s.darkMode) CardBg else Color(0xFF4FC3F7) // ανοιχτό θαλασσί
    val textColor = if (s.darkMode) Color.White else Color.White
    val subColor = if (s.darkMode) Color.Gray else Color(0xFFE0F7FA)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (s.hasPin(o)) {
                    Text("✔ ", color = Green, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Text(
                    o.name.ifBlank { "(χωρίς όνομα)" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                val t = if (o.type == "pickup") "📥" else "📦"
                val p = when (o.priority) { "now" -> "⚡"; "end" -> "🏁"; else -> "" }
                Text("$t$p ×${o.packages}", fontSize = 16.sp, color = textColor)
            }
            
            Spacer(Modifier.height(8.dp))
            Text(o.address, fontSize = 15.sp, color = textColor)
            Text(o.phone, color = subColor, fontSize = 14.sp)
            if (o.scheduledTime.isNotBlank()) {
                Text("⏰ ${o.scheduledTime}", color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            if (o.notes.isNotBlank()) {
                Text(o.notes, color = subColor, fontSize = 13.sp)
            }
            
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { openNav(ctx, s.mapApp, o.address, s.pinFor(o)) }) { Text("🗺") }
                TextButton(onClick = { s.editOrder(o) }) { Text("✏️") }
                TextButton(onClick = { dial(ctx, o.phone) }) { Text("📞") }
                TextButton(onClick = { confirm = true }, colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) { Text("🗑") }
            }
        }
    }
    
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Διαγραφή παραγγελίας;") },
            text = { Text("Η παραγγελία θα αφαιρεθεί από τη λίστα.") },
            confirmButton = { 
                TextButton(onClick = { confirm = false; s.deleteOrder(o) }) { 
                    Text("Διαγραφή", color = Color.Red) 
                } 
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Άκυρο") } }
        )
    }
}

@Composable
fun EditScreen(act: MainActivity) {
    val s = act.state
    val d = s.draft
    if (d == null) {
        LaunchedEffect(Unit) { s.screen = "orders" }
        return
    }
    
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Παραγγελία", style = MaterialTheme.typography.headlineSmall)
        if (s.aiStatus.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = Green.copy(alpha = 0.2f))) {
                Text(s.aiStatus, modifier = Modifier.padding(12.dp), color = Green)
            }
        }

        OutlinedTextField(
            value = d.phone,
            onValueChange = { s.onPhoneChange(it) },
            label = { Text("Τηλέφωνο") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        
        val known = s.customerFor(d.phone)
        if (known != null) {
            Text(
                if (known.lat != null) "✔ Στο πελατολόγιο (με στίγμα)" else "Στο πελατολόγιο (χωρίς στίγμα)",
                color = Green,
                fontWeight = FontWeight.Bold
            )
        }
        
        OutlinedTextField(
            value = d.name,
            onValueChange = { v -> s.setDraft { it.copy(name = v) } },
            label = { Text("Όνομα") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        
        OutlinedTextField(
            value = d.zip,
            onValueChange = { v -> s.setDraft { it.copy(zip = v) } },
            label = { Text("Τ.Κ.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        
        OutlinedTextField(
            value = d.address,
            onValueChange = { v -> s.setDraft { it.copy(address = v) } },
            label = { Text("Οδός / Διεύθυνση") },
            modifier = Modifier.fillMaxWidth()
        )
        
        // Street suggestions based on postal code (filterable by first letters)
        val zipClean = d.zip.filter { it.isDigit() }
        val allStreets = if (zipClean.length == 5) StreetLookup.streetsFor(zipClean) else emptyList()
        val typed = d.address.trim()
        val suggestions = if (allStreets.isNotEmpty() && typed.length >= 2) {
            allStreets.filter { it.contains(typed, ignoreCase = true) }.take(30)
        } else if (allStreets.isNotEmpty() && typed.isBlank()) {
            allStreets.take(20)
        } else emptyList()
        if (suggestions.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
                LazyColumn {
                    items(suggestions) { street ->
                        Text(
                            street,
                            modifier = Modifier.fillMaxWidth().clickable {
                                s.setDraft { it.copy(address = street + " ") }
                            }.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
        
        OutlinedTextField(
            value = d.notes,
            onValueChange = { v -> s.setDraft { it.copy(notes = v) } },
            label = { Text("Σημειώσεις") },
            modifier = Modifier.fillMaxWidth()
        )
        
        // Dropdown for time (hour + minute)
        var hourExpanded by remember { mutableStateOf(false) }
        var minExpanded by remember { mutableStateOf(false) }
        val hours = (0..23).map { it.toString().padStart(2, '0') }
        val minutes = (0..59).map { it.toString().padStart(2, '0') }
        val currentHour = d.scheduledTime.split(":").getOrNull(0)?.padStart(2, '0') ?: ""
        val currentMin = d.scheduledTime.split(":").getOrNull(1)?.padStart(2, '0') ?: ""
        
        Text("Ώρα ειδοποίησης (ίδια μέρα)", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = currentHour.ifBlank { "--" },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Ώρα") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false
                )
                Box(Modifier.matchParentSize().clickable { hourExpanded = true })
                DropdownMenu(expanded = hourExpanded, onDismissRequest = { hourExpanded = false }) {
                    hours.forEach { h ->
                        DropdownMenuItem(text = { Text(h) }, onClick = {
                            val m = currentMin.ifBlank { "00" }
                            s.setDraft { it.copy(scheduledTime = "$h:$m") }
                            hourExpanded = false
                        })
                    }
                }
            }
            Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = currentMin.ifBlank { "--" },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Λεπτά") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false
                )
                Box(Modifier.matchParentSize().clickable { minExpanded = true })
                DropdownMenu(expanded = minExpanded, onDismissRequest = { minExpanded = false }) {
                    minutes.forEach { m ->
                        DropdownMenuItem(text = { Text(m) }, onClick = {
                            val h = currentHour.ifBlank { "00" }
                            s.setDraft { it.copy(scheduledTime = "$h:$m") }
                            minExpanded = false
                        })
                    }
                }
            }
        }
        if (d.scheduledTime.isNotBlank()) {
            Text("Ειδοποίηση στις ${d.scheduledTime}", color = Amber, fontSize = 13.sp)
        }
        
        OutlinedTextField(
            value = d.pkgPos,
            onValueChange = { v -> s.setDraft { it.copy(pkgPos = v) } },
            label = { Text("Θέση στο φορτηγό (π.χ. αριστερά, πάνω)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { act.takePackagePhoto() }) { Text("📷 Φωτογραφία πακέτου") }
            if (d.pkgPhoto.isNotBlank()) Text("✔", color = Green)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Πακέτα:", fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { s.setDraft { it.copy(packages = maxOf(1, it.packages - 1)) } }) { Text("−") }
            Text("${d.packages}", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { s.setDraft { it.copy(packages = minOf(100, it.packages + 1)) } }) { Text("+") }
        }

        Text("Τύπος", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = d.type == "delivery",
                onClick = { s.setDraft { it.copy(type = "delivery") } },
                label = { Text("📦 Παράδοση") }
            )
            FilterChip(
                selected = d.type == "pickup",
                onClick = { s.setDraft { it.copy(type = "pickup") } },
                label = { Text("📥 Παραλαβή") }
            )
        }

        Text("Προτεραιότητα", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = d.priority == "auto", onClick = { s.setDraft { it.copy(priority = "auto") } }, label = { Text("Αυτόματα") })
            FilterChip(selected = d.priority == "now", onClick = { s.setDraft { it.copy(priority = "now") } }, label = { Text("⚡ Τώρα") })
            FilterChip(selected = d.priority == "end", onClick = { s.setDraft { it.copy(priority = "end") } }, label = { Text("🏁 Τέλος") })
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { s.screen = "orders" }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Άκυρο") }
            Button(onClick = { s.saveDraft() }, modifier = Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Αποθήκευση") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun RouteScreen(act: MainActivity) {
    val s = act.state
    val ctx = LocalContext.current
    
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Δρομολόγιο (${s.route.size} στάσεις)", style = MaterialTheme.typography.headlineSmall)
        Text("Συνολικά ${"%.1f".format(s.routeKm)} km", color = Color.Gray)
        Spacer(Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(s.route) { i, st ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (i == s.routeIdx) Green.copy(alpha = 0.3f) else CardBg),
                    onClick = {
                        s.routeIdx = i
                        s.screen = "stop"
                    }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.width(32.dp))
                        Column(Modifier.weight(1f)) {
                            Text(st.order.name.ifBlank { "(χωρίς όνομα)" }, fontWeight = FontWeight.Bold)
                            Text(st.order.address, fontSize = 14.sp)
                            if (st.km != null) Text("${"%.1f".format(st.km)} km", color = Color.Gray, fontSize = 12.sp)
                        }
                        Text("🗺", fontSize = 20.sp)
                    }
                }
            }
        }
        
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (s.route.isNotEmpty()) {
                        s.routeIdx = 0
                        s.screen = "stop"
                    }
                },
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) { Text("🚀 Έναρξη") }
            
            OutlinedButton(
                onClick = { s.newDraft(); s.screen = "edit" },
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text("➕ Προσθήκη") }
        }
        
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { s.screen = "orders" }, modifier = Modifier.fillMaxWidth()) { Text("Πίσω") }
    }
}

@Composable
fun StopScreen(act: MainActivity) {
    val s = act.state
    val ctx = LocalContext.current
    val st = s.route.getOrNull(s.routeIdx)
    
    if (st == null) {
        LaunchedEffect(Unit) { s.screen = "done" }
        return
    }
    
    val o = st.order
    val pin = s.pinFor(o)
    val cameraPositionState = rememberCameraPositionState()
    var near by remember { mutableStateOf(false) }
    var showDeliverConfirm by remember { mutableStateOf(false) }
    var showPhoto by remember { mutableStateOf(false) }

    // Load package photo thumbnail
    val pkgBitmap = remember(o.pkgPhoto) {
        if (o.pkgPhoto.isNotBlank()) {
            try {
                val f = java.io.File(o.pkgPhoto)
                if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.absolutePath) else null
            } catch (_: Exception) { null }
        } else null
    }

    LaunchedEffect(pin) {
        if (pin != null) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(
                LatLng(pin.first, pin.second), 16f
            )
        } else {
            // Default view when no pin (Athens area)
            cameraPositionState.position = CameraPosition.fromLatLngZoom(
                LatLng(37.9838, 23.7275), 12f
            )
        }
    }

    // 100m proximity check
    LaunchedEffect(pin, s.routeIdx) {
        if (pin == null) return@LaunchedEffect
        act.requireLocation {
            getLocation(act) { loc ->
                if (loc != null) {
                    val distM = haversineKm(loc.first, loc.second, pin.first, pin.second) * 1000
                    near = distM <= 100
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Στάση ${s.routeIdx + 1} / ${s.route.size}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (near) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Green.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "📍 Έφτασες! (εντός 100μ)",
                    modifier = Modifier.padding(12.dp),
                    color = Green,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = false),
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = false,
                        myLocationButtonEnabled = true,
                        scrollGesturesEnabled = true,
                        zoomGesturesEnabled = true,
                        compassEnabled = true
                    )
                ) {
                    if (pin != null) {
                        Marker(
                            state = MarkerState(position = LatLng(pin.first, pin.second)),
                            title = o.name.ifBlank { "Πελάτης" },
                            snippet = o.address
                        )
                    }
                }
                // Overlay when no pin
                if (pin == null) {
                    Box(
                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Χωρίς αποθηκευμένο στίγμα\nΠλοήγηση με διεύθυνση",
                            color = Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontSize = 14.sp
                        )
                    }
                }
                // Navigation buttons bottom-right (always available)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FloatingActionButton(
                        onClick = { openNav(act, "waze", o.address, pin) },
                        containerColor = Color(0xFF33CCFF),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Text("W", fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                    FloatingActionButton(
                        onClick = { openNav(act, "maps", o.address, pin) },
                        containerColor = Color(0xFF4285F4),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = "Google Maps", tint = Color.White)
                    }
                }
            }
        }

        // Dedicated navigation button
        Button(
            onClick = { openNav(act, s.mapApp, o.address, pin) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
        ) {
            Icon(Icons.Default.Navigation, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (pin != null) "Πλοήγηση (με στίγμα)" else "Πλοήγηση (με διεύθυνση)", fontSize = 16.sp)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = CardBg),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(o.name.ifBlank { "Χωρίς όνομα" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(o.address, fontSize = 17.sp)
                Text(o.phone, color = Color.Gray, fontSize = 15.sp)
                if (o.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(o.notes, color = Color.Gray, fontSize = 14.sp)
                }
                Spacer(Modifier.height(10.dp))
                Text((if (o.type == "pickup") "Παραλαβή" else "Παράδοση") + "  ×${o.packages}", fontWeight = FontWeight.Medium)
                if (o.pkgPos.isNotBlank()) {
                    Text("Θέση: ${o.pkgPos}", color = Amber, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Package photo thumbnail
        if (pkgBitmap != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clickable { showPhoto = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                Image(
                    bitmap = pkgBitmap.asImageBitmap(),
                    contentDescription = "Φωτογραφία πακέτου",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
        }

        Button(
            onClick = { dial(ctx, o.phone) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber)
        ) {
            Icon(Icons.Default.Phone, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Κλήση πελάτη", fontSize = 17.sp)
        }

        OutlinedButton(
            onClick = {
                if (phoneKey(o.phone).length < 6) {
                    act.toast("Χωρίς τηλέφωνο δεν αποθηκεύεται στίγμα")
                } else {
                    act.requireLocation {
                        getLocation(act) { p ->
                            if (p == null) act.toast("Δεν βρέθηκε θέση")
                            else {
                                s.upsertCustomer(o.phone, o.name, o.address, p.first, p.second)
                                act.toast("Το στίγμα αποθηκεύτηκε")
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.LocationOn, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Καταχώρηση στίγματος" + if (s.hasPin(o)) "  ✓" else "")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.routeIdx > 0) {
                OutlinedButton(
                    onClick = { s.undoLastDelivery(); act.toast("Επιστροφή στην προηγούμενη") },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Προηγούμενη")
                }
            }
            Button(
                onClick = { showDeliverConfirm = true },
                modifier = Modifier.weight(if (s.routeIdx > 0) 1.5f else 1f).height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Παραδόθηκε", fontSize = 17.sp)
            }
        }

        if (showDeliverConfirm) {
            AlertDialog(
                onDismissRequest = { showDeliverConfirm = false },
                title = { Text("Επιβεβαίωση") },
                text = { Text("Σίγουρα παραδόθηκε η παραγγελία;") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeliverConfirm = false
                        s.markDelivered()
                    }) { Text("Ναι, παραδόθηκε") }
                },
                dismissButton = {
                    TextButton(onClick = { showDeliverConfirm = false }) { Text("Άκυρο") }
                }
            )
        }

        if (showPhoto && pkgBitmap != null) {
            AlertDialog(
                onDismissRequest = { showPhoto = false },
                text = {
                    Image(
                        bitmap = pkgBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(300.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showPhoto = false }) { Text("Κλείσιμο") }
                }
            )
        }
        }

        OutlinedButton(
            onClick = { s.skipCurrent(); act.toast("Παραλείφθηκε") },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, Amber),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber)
        ) {
            Icon(Icons.Default.SkipNext, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Παράλειψη παραγγελίας", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun DoneScreen(act: MainActivity) {
    val s = act.state
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🎉", fontSize = 64.sp)
        Spacer(Modifier.height(16.dp))
        Text("Ολοκληρώθηκε!", style = MaterialTheme.typography.headlineMedium)
        Text("Όλες οι παραγγελίες παραδόθηκαν.", color = Color.Gray)
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { 
                s.screen = "orders"
                s.route = emptyList()
                s.routeIdx = 0
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Green)
        ) { Text("Νέες παραγγελίες", fontSize = 18.sp) }
    }
}

@Composable
fun CustomersScreen(act: MainActivity) {
    val s = act.state
    var del by remember { mutableStateOf<Customer?>(null) }
    val list = s.customers.values.sortedBy { it.name.lowercase() }
    
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("Πελατολόγιο (${list.size})", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { act.exportCsv() }, modifier = Modifier.weight(1f)) { Text("⬆ Εξαγωγή") }
                OutlinedButton(onClick = { act.pickCsv() }, modifier = Modifier.weight(1f)) { Text("⬇ Εισαγωγή") }
            }
        }
        
        if (list.isEmpty()) {
            item { 
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Η βάση είναι άδεια.\nΟι πελάτες αποθηκεύονται αυτόματα με κάθε παραγγελία.",
                        modifier = Modifier.padding(24.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        
        items(list, key = { it.phone }) { c ->
            Card(colors = CardDefaults.cardColors(containerColor = CardBg)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row {
                            if (c.lat != null) Text("✔ ", color = Green, fontWeight = FontWeight.Bold)
                            Text(c.name.ifBlank { "(χωρίς όνομα)" }, fontWeight = FontWeight.Bold)
                        }
                        Text(c.address, fontSize = 14.sp)
                        Text(c.phone, color = Color.Gray, fontSize = 13.sp)
                    }
                    if (c.lat != null && c.lng != null) {
                        TextButton(onClick = { openNav(act, s.mapApp, c.address, Pair(c.lat!!, c.lng!!)) }) { Text("🗺") }
                    }
                    TextButton(onClick = { del = c }, colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) { Text("🗑") }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    
    val target = del
    if (target != null) {
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("Διαγραφή πελάτη;") },
            confirmButton = { TextButton(onClick = { s.deleteCustomer(target); del = null }) { Text("Διαγραφή", color = Color.Red) } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Άκυρο") } }
        )
    }
}

@Composable
fun SettingsScreen(act: MainActivity) {
    val s = act.state
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Ρυθμίσεις", style = MaterialTheme.typography.headlineSmall)
        
        Text("Κλειδί xAI (Grok) για ανάγνωση δελτίων", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = s.apiKey,
            onValueChange = { s.apiKey = it.trim(); s.save() },
            label = { Text("API key AI") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Κλειδί Google Maps (για ενσωματωμένο χάρτη)", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = s.mapsApiKey,
            onValueChange = { s.mapsApiKey = it.trim(); s.save() },
            label = { Text("Maps API key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Ειδοποιήσεις", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ήχος ειδοποίησης", modifier = Modifier.weight(1f))
            Switch(
                checked = s.notifSound,
                onCheckedChange = { s.notifSound = it; s.save() }
            )
        }
        OutlinedButton(
            onClick = { act.pickNotificationSound() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (s.notifSoundUri.isBlank()) "Επιλογή ήχου" else "Αλλαγή ήχου")
        }
        if (s.notifSoundUri.isNotBlank()) {
            Text("Επιλεγμένος ήχος ενεργός", fontSize = 12.sp, color = Green)
        }
        Button(
            onClick = { Notifier.testNotification(act) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Δοκιμή ειδοποίησης (άμεσα)")
        }

        Text("Χάρτης πλοήγησης", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = true, onClick = { }, label = { Text("Χάρτης ενσωματωμένος") })
        }

        Text("Δεδομένα", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { s.screen = "history" },
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A))
            ) {
                Icon(Icons.Default.History, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Ιστορικό")
            }
            Button(
                onClick = { s.screen = "customers" },
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A))
            ) {
                Icon(Icons.Default.People, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Πελάτες")
            }
        }

        Text("Εμφάνιση", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = s.darkMode, onClick = { s.darkMode = true; s.save() }, label = { Text("🌙 Σκοτεινό") })
            FilterChip(selected = !s.darkMode, onClick = { s.darkMode = false; s.save() }, label = { Text("☀️ Φωτεινό") })
        }

        Text("Στίγμα καταστήματος", fontWeight = FontWeight.Bold)
        val la = s.storeLat
        val ln = s.storeLng
        Text(if (la != null && ln != null) "${"%.5f".format(la)}, ${"%.5f".format(ln)}" else "Δεν έχει οριστεί", color = Color.Gray)
        
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                act.requireLocation {
                    getLocation(act) { p ->
                        if (p != null) {
                            s.storeLat = p.first
                            s.storeLng = p.second
                            s.save()
                        } else act.toast("Δεν βρέθηκε θέση GPS.")
                    }
                }
            }) { Text("📍 Ορισμός από GPS") }
            if (la != null) {
                OutlinedButton(onClick = { s.storeLat = null; s.storeLng = null; s.save() }) { Text("Καθαρισμός") }
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { 
                s.loadLastRoute()
                act.toast("Φορτώθηκε τελευταίο δρομολόγιο")
                s.screen = "orders"
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber)
        ) { Text("Φόρτωση τελευταίου δρομολογίου") }
        
        Spacer(Modifier.height(24.dp))
        Text("D.U.C.K. Ups by Kedros", color = Color.Gray, fontSize = 12.sp)
        Text("Delivery Utility Central Kit", color = Color.Gray, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
    }
}


@Composable
fun HistoryScreen(act: MainActivity) {
    val s = act.state
    val ctx = LocalContext.current
    var search by remember { mutableStateOf("") }
    
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Ιστορικό Δρομολογίων", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        
        // Daily summary
        val (pickups, deliveries, stops) = s.dailySummary()
        Card(
            colors = CardDefaults.cardColors(containerColor = Amber.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Σήμερα", fontWeight = FontWeight.Bold, color = Amber)
                Spacer(Modifier.height(4.dp))
                Text("Παραλαβές: $pickups", fontSize = 15.sp)
                Text("Παραδόσεις: $deliveries", fontSize = 15.sp)
                Text("Σύνολο στάσεων: $stops", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(12.dp))
        
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Αναζήτηση") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        
        if (s.routes.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("Δεν υπάρχουν δρομολόγια", color = Color.Gray)
            }
        } else {
            val filtered = s.routes.filter { r ->
                search.isBlank() || r.orders.any { o ->
                    o.name.contains(search, ignoreCase = true) || o.phone.contains(search)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered.size) { idx ->
                    val route = filtered[idx]
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { s.pendingRoute = route }) {
                                Text(route.date, fontWeight = FontWeight.Bold, color = Amber)
                                Text("${route.orders.size} παραγγελίες", fontSize = 13.sp)
                            }
                            Text(route.status, color = if (route.status == "completed") Green else Color.Gray, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            IconButton(onClick = { s.deleteRoute(route.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Διαγραφή", tint = Color(0xFFEF5350))
                            }
                        }
                    }
                }
            }
        }
        
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { exportCsv(ctx, s.routes) }, modifier = Modifier.weight(1f)) { Text("CSV") }
            Button(onClick = { s.screen = "orders" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Amber)) { Text("Πίσω") }
        }
        
        val pending = s.pendingRoute
        if (pending != null) {
            AlertDialog(
                onDismissRequest = { s.pendingRoute = null },
                title = { Text("Φόρτωση δρομολογίου;") },
                text = { Text("Θέλεις να φορτώσεις αυτό το δρομολόγιο;") },
                confirmButton = {
                    TextButton(onClick = {
                        s.orders = pending.orders
                        s.currentRouteId = pending.id
                        s.pendingRoute = null
                        s.screen = "orders"
                        act.toast("Φορτώθηκε")
                    }) { Text("Φόρτωση") }
                },
                dismissButton = {
                    TextButton(onClick = { s.pendingRoute = null }) { Text("Άκυρο") }
                }
            )
        }
    }
}

fun exportCsv(ctx: android.content.Context, routes: List<Route>) {
    val csv = StringBuilder("Ημερομηνία,Όνομα,Τηλέφωνο,Διεύθυνση,Τύπος,Σημειώσεις\n")
    routes.forEach { r ->
        r.orders.forEach { o ->
            csv.append("${r.date},${o.name},${o.phone},${o.address},${o.type},${o.notes}\n")
        }
    }
    val file = java.io.File(ctx.cacheDir, "history_${System.currentTimeMillis()}.csv")
    file.writeText(csv.toString())
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(android.content.Intent.createChooser(intent, "Εξαγωγή CSV"))
}


@Composable
fun IndustrialBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) Amber else Color(0xFF2A2A2A)
    val border = if (selected) Amber else Color(0xFF444444)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = bg),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, border),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) Ink else Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, color = if (selected) Amber else Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CircularBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(64.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = color),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = Color.Gray)
    }
}


@Composable
fun MapScreen(act: MainActivity) {
    val s = act.state
    val ctx = LocalContext.current
    var geocoding by remember { mutableStateOf(false) }
    var geoStatus by remember { mutableStateOf("") }
    var pins by remember { mutableStateOf(mapOf<Long, Pair<Double, Double>>()) }
    var selected by remember { mutableStateOf<Order?>(null) }
    
    val cameraPositionState = rememberCameraPositionState()
    
    // Always geocode all orders when map opens (simple, no saved pin dependency)
    LaunchedEffect(s.orders.map { it.id }) {
        if (s.orders.isEmpty()) return@LaunchedEffect
        geocoding = true
        val newPins = mutableMapOf<Long, Pair<Double, Double>>()
        for ((i, o) in s.orders.withIndex()) {
            geoStatus = "Ψάχνω ${i+1}/${s.orders.size}: ${o.address.take(25)}..."
            val pin = geocodeAddress(ctx, o.address)
            if (pin != null) newPins[o.id] = pin
        }
        pins = newPins
        geocoding = false
        geoStatus = ""
    }
    
    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = false),
            uiSettings = MapUiSettings(myLocationButtonEnabled = true, zoomControlsEnabled = true)
        ) {
            pins.forEach { (id, pin) ->
                val order = s.orders.find { it.id == id } ?: return@forEach
                val isDelivery = order.type != "pickup"
                Marker(
                    state = MarkerState(position = LatLng(pin.first, pin.second)),
                    title = order.name.ifBlank { order.address },
                    snippet = if (isDelivery) "📦 Παράδοση" else "📥 Παραλαβή",
                    icon = if (isDelivery)
                        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
                    else
                        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                    onClick = {
                        selected = order
                        true
                    }
                )
            }
        }
        
        if (geocoding) {
            Text(
                geoStatus,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = Color.White
            )
        }
        
        // Bottom card
        selected?.let { o ->
            val pin = pins[o.id]
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (o.type == "pickup") "📥" else "📦", fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(o.name.ifBlank { "(χωρίς όνομα)" }, fontWeight = FontWeight.Bold)
                            Text(o.address, fontSize = 14.sp, color = Color.Gray)
                            if (o.phone.isNotBlank()) Text(o.phone, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                s.route = listOf(Stop(o, pin?.first, pin?.second, null))
                                s.routeIdx = 0
                                s.screen = "stop"
                                openNav(ctx, s.mapApp, o.address, pin)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Ξεκίνα") }
                        OutlinedButton(
                            onClick = { selected = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Κλείσιμο") }
                    }
                }
            }
        }
    }
}
