package gr.dianomeas.duck

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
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
@ReadOnlyComposable
private fun cardBg(): Color = MaterialTheme.colorScheme.surface

/** Πλήρης διεύθυνση για πλοήγηση/geocode: οδός, ΤΚ, περιοχή. Έτσι δεν χάνεται το ΤΚ. */
fun Order.navQuery(): String = buildString {
    append(address)
    if (zip.isNotBlank()) append(", ").append(zip)
    val area = ZipAreas.areaFor(zip)
    if (area.isNotEmpty()) append(" ").append(area)
    append(", Ελλάδα")
}

/** Μικρό «χαπάκι» με ΤΚ και περιοχή. Αν λείπει το ΤΚ, εμφανίζεται προειδοποίηση. */
@Composable
fun ZipBadge(zip: String) {
    val clean = zip.filter { it.isDigit() }
    val area = ZipAreas.areaFor(clean)
    val ok = clean.length == 5
    val color = if (ok) Green else Color(0xFFE53935)
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            text = if (ok) "ΤΚ $clean" + (if (area.isNotEmpty()) " · $area" else "") else "⚠ Χωρίς ΤΚ",
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun DuckTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val colors = if (dark) {
        darkColorScheme(
            primary = Amber,
            onPrimary = Ink,
            secondary = Green,
            background = DarkBg,
            surface = CardBg,
            surfaceVariant = Color(0xFF2A2A2A),
            onSurfaceVariant = Color(0xFFB8B8B8),
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF1976D2),
            onPrimary = Color.White,
            secondary = Green,
            background = Color(0xFFF3F1EB),
            surface = Color.White,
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
    val navItems = listOf(
        Triple("orders", Icons.Default.List, "Παραγγ."),
        Triple("history", Icons.Default.History, "Ιστορικό"),
        Triple("customers", Icons.Default.People, "Πελάτες"),
        Triple("map", Icons.Default.Map, "Χάρτης"),
        Triple("settings", Icons.Default.Settings, "Ρυθμίσεις")
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (s.screen !in listOf("edit", "done")) {
                NavigationBar {
                    navItems.forEach { (screen, icon, label) ->
                        val selected = s.screen == screen ||
                            (screen == "orders" && s.screen in listOf("route", "stop"))
                        NavigationBarItem(
                            selected = selected,
                            onClick = { s.screen = screen },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            )
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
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
                Image(
                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.logo_duck),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(10.dp))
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
    val accent = if (o.type == "pickup") Amber else Green

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(accent))
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        o.name.ifBlank { "(χωρίς όνομα)" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                    val t = if (o.type == "pickup") "📥" else "📦"
                    val p = when (o.priority) { "now" -> "⚡"; "end" -> "🏁"; else -> "" }
                    Text("$t$p ×${o.packages}", fontSize = 16.sp)
                    if (o.pkgPhoto.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        val bmp = remember(o.pkgPhoto) {
                            try { android.graphics.BitmapFactory.decodeFile(o.pkgPhoto) } catch (e: Exception) { null }
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Φωτογραφία πακέτου",
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(o.address, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                ZipBadge(o.zip)
                if (o.phone.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(o.phone, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
                if (o.notes.isNotBlank()) {
                    Text(o.notes, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
                if (o.pkgPos.isNotBlank()) {
                    Text("Θέση: ${o.pkgPos}", color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = { openNav(ctx, s.mapApp, o.navQuery(), s.pinFor(o)) }) {
                        Icon(Icons.Default.Navigation, contentDescription = "Πλοήγηση", tint = Green)
                    }
                    IconButton(onClick = { s.editOrder(o) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Επεξεργασία", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { dial(ctx, o.phone) }) {
                        Icon(Icons.Default.Phone, contentDescription = "Κλήση", tint = Color(0xFF2196F3))
                    }
                    IconButton(onClick = { confirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Διαγραφή", tint = Color(0xFFE53935))
                    }
                }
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
                "Στο πελατολόγιο",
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
        val area = ZipAreas.areaFor(d.zip)
        if (area.isNotEmpty()) {
            Text("Περιοχή: $area", color = Amber, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        
        OutlinedTextField(
            value = d.address,
            onValueChange = { v -> s.setDraft { it.copy(address = v) } },
            label = { Text("Οδός / Διεύθυνση") },
            modifier = Modifier.fillMaxWidth()
        )
        
        // Street suggestions based on postal code (filterable)
        val zipClean = d.zip.filter { it.isDigit() }
        val allStreets = if (zipClean.length == 5) StreetLookup.streetsFor(zipClean) else emptyList()
        val typed = d.address.trim()
        val suggestions = if (allStreets.isNotEmpty()) {
            if (typed.isBlank()) allStreets.take(40)
            else allStreets.filter { it.contains(typed, ignoreCase = true) }.take(40)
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
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (i == s.routeIdx) Green.copy(alpha = 0.3f) else cardBg()),
                    onClick = {
                        s.routeIdx = i
                        s.screen = "stop"
                    }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = if (i == s.routeIdx) Green else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${i + 1}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (i == s.routeIdx) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(st.order.name.ifBlank { "(χωρίς όνομα)" }, fontWeight = FontWeight.Bold)
                            Text(st.order.address, fontSize = 14.sp)
                            Spacer(Modifier.height(4.dp))
                            ZipBadge(st.order.zip)
                            if (st.km != null) Text("${"%.1f".format(st.km)} km", color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = Green)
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
    var pins by remember { mutableStateOf(mapOf<Long, Pair<Double, Double>>()) }
    var geocoding by remember { mutableStateOf(true) }
    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(s.route) {
        geocoding = true
        val newPins = mutableMapOf<Long, Pair<Double, Double>>()
        for (stop in s.route) {
            val query = buildString {
                append(stop.order.address)
                if (stop.order.zip.isNotBlank()) append(", ").append(stop.order.zip)
                val area = ZipAreas.areaFor(stop.order.zip)
                if (area.isNotEmpty()) append(" (").append(area).append(")")
                append(", Ελλάδα")
            }
            val pin = geocodeAddress(ctx, query)
            if (pin != null) newPins[stop.order.id] = pin
        }
        pins = newPins
        geocoding = false
        val currentPin = pins[o.id]
        if (currentPin != null) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(
                LatLng(currentPin.first, currentPin.second), 15f
            )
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
        LinearProgressIndicator(
            progress = { (s.routeIdx + 1).toFloat() / s.route.size.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = Green
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                if (pins.isNotEmpty()) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(isMyLocationEnabled = true),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            myLocationButtonEnabled = true,
                            scrollGesturesEnabled = true,
                            zoomGesturesEnabled = true
                        )
                    ) {
                        pins.forEach { (id, pin) ->
                            val order = s.route.find { it.order.id == id }?.order
                            if (order != null) {
                                Marker(
                                    state = MarkerState(position = LatLng(pin.first, pin.second)),
                                    title = order.name.ifBlank { "Πελάτης" },
                                    snippet = order.address,
                                    icon = if (id == o.id) 
                                        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                                    else 
                                        BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                                )
                            }
                        }
                    }
                } else if (geocoding) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Δεν βρέθηκαν θέσεις", color = Color.Gray)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = cardBg()),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(o.name.ifBlank { "Χωρίς όνομα" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(o.address, fontSize = 17.sp)
                Spacer(Modifier.height(6.dp))
                ZipBadge(o.zip)
                Spacer(Modifier.height(4.dp))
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
                if (o.pkgPhoto.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    val bmp = remember(o.pkgPhoto) {
                        try { android.graphics.BitmapFactory.decodeFile(o.pkgPhoto) } catch (e: Exception) { null }
                    }
                    if (bmp != null) {
                        var full by remember { mutableStateOf(false) }
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Φωτογραφία πακέτου",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { full = true },
                            contentScale = ContentScale.Crop
                        )
                        if (full) {
                            AlertDialog(
                                onDismissRequest = { full = false },
                                confirmButton = {
                                    TextButton(onClick = { full = false }) { Text("Κλείσιμο") }
                                },
                                text = {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxWidth().height(400.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            )
                        }
                    }
                }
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { openNav(ctx, "waze", o.navQuery(), pins[o.id]) },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33CCFF))
            ) {
                Text("Waze", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { openNav(ctx, "google", o.navQuery(), pins[o.id]) },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4))
            ) {
                Text("Google Maps", fontWeight = FontWeight.Bold)
            }
        }


        Button(
            onClick = { s.markDelivered() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Green)
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Παραδόθηκε", fontSize = 17.sp)
        }

        OutlinedButton(
            onClick = { s.skipCurrent(); act.toast("Παραλείφθηκε") },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Παράβλεψη → Επόμενη")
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
            Card(colors = CardDefaults.cardColors(containerColor = cardBg())) {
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
                        TextButton(onClick = { openNav(act, s.mapApp, c.address, null) }) { Text("🗺") }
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
    val ctx = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Ρυθμίσεις", style = MaterialTheme.typography.headlineSmall)
        
        Text("Κλειδιά", fontWeight = FontWeight.Bold)

        var showXaiDialog by remember { mutableStateOf(false) }
        var showMapsDialog by remember { mutableStateOf(false) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showXaiDialog = true },
                modifier = Modifier.weight(1f)
            ) { Text(if (s.apiKey.isBlank()) "Καταχώρηση xAI" else "Αλλαγή xAI") }
            OutlinedButton(
                onClick = { showMapsDialog = true },
                modifier = Modifier.weight(1f)
            ) { Text(if (s.mapsApiKey.isBlank()) "Καταχώρηση Maps" else "Αλλαγή Maps") }
        }

        OutlinedButton(
            onClick = {
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://console.x.ai/team/default/api-keys"))
                ctx.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Πάρε κλειδί xAI") }

        if (showXaiDialog) {
            var temp by remember { mutableStateOf(s.apiKey) }
            AlertDialog(
                onDismissRequest = { showXaiDialog = false },
                title = { Text("Κλειδί xAI") },
                text = {
                    OutlinedTextField(
                        value = temp,
                        onValueChange = { temp = it },
                        label = { Text("API key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        s.apiKey = temp.trim()
                        s.save()
                        showXaiDialog = false
                    }) { Text("Αποθήκευση") }
                },
                dismissButton = {
                    TextButton(onClick = { showXaiDialog = false }) { Text("Άκυρο") }
                }
            )
        }

        if (showMapsDialog) {
            var temp by remember { mutableStateOf(s.mapsApiKey) }
            AlertDialog(
                onDismissRequest = { showMapsDialog = false },
                title = { Text("Κλειδί Google Maps") },
                text = {
                    OutlinedTextField(
                        value = temp,
                        onValueChange = { temp = it },
                        label = { Text("Maps API key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        s.mapsApiKey = temp.trim()
                        s.save()
                        showMapsDialog = false
                    }) { Text("Αποθήκευση") }
                },
                dismissButton = {
                    TextButton(onClick = { showMapsDialog = false }) { Text("Άκυρο") }
                }
            )
        }

        Text("Χάρτης πλοήγησης", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = true, onClick = { }, label = { Text("Χάρτης ενσωματωμένος") })
        }

        Text("Περιοχές εργασίας (Τ.Κ.)", fontWeight = FontWeight.Bold)
        Text("Επίλεξε τους Τ.Κ. που δουλεύεις. Χρησιμοποιούνται για προτεραιότητα.", color = Color.Gray, fontSize = 13.sp)
        var zipExpanded by remember { mutableStateOf(false) }
        val allZips = remember { StreetLookup.allZips() }
        Box {
            OutlinedButton(onClick = { zipExpanded = true }) {
                Text(if (s.workZips.isEmpty()) "Επίλεξε Τ.Κ." else "${s.workZips.size} επιλεγμένοι")
            }
            DropdownMenu(expanded = zipExpanded, onDismissRequest = { zipExpanded = false }) {
                allZips.take(200).forEach { zip ->
                    DropdownMenuItem(
                        text = { Text(zip) },
                        onClick = {
                            s.workZips = if (zip in s.workZips) s.workZips - zip else s.workZips + zip
                            s.save()
                        },
                        trailingIcon = { if (zip in s.workZips) Text("✔", color = Green) }
                    )
                }
            }
        }
        if (s.workZips.isNotEmpty()) {
            Text(s.workZips.sorted().joinToString(", "), fontSize = 13.sp, color = Amber)
        }

        Spacer(Modifier.height(8.dp))
        Image(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.logo_duck),
            contentDescription = "D.U.C.K. logo",
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .padding(horizontal = 4.dp),
            contentScale = ContentScale.Fit
        )
        Text("D.U.C.K. — Delivery Utility Central Kit", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text("Copyright © 2027 Theofanis Amerikanos", color = Color.Gray, fontSize = 12.sp)
        Text("All rights reserved.", color = Color.Gray, fontSize = 11.sp)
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
                        colors = CardDefaults.cardColors(
                            containerColor = if (s.pendingRoute?.id == route.id) Amber.copy(alpha = 0.25f) else cardBg()
                        ),
                        modifier = Modifier.fillMaxWidth().clickable {
                            s.pendingRoute = if (s.pendingRoute?.id == route.id) null else route
                        }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(route.date, fontWeight = FontWeight.Bold, color = Amber)
                                Text("${route.orders.size} παραγγελίες", fontSize = 13.sp)
                            }
                            Text(route.status, color = if (route.status == "completed") Green else Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        

        var showLoadConfirm by remember { mutableStateOf(false) }

        // Top action bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { s.screen = "orders" }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Πίσω", tint = Amber)
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    val selected = s.pendingRoute
                    if (selected == null) {
                        act.toast("Επίλεξε πρώτα ένα δρομολόγιο")
                    } else {
                        exportCsv(ctx, listOf(selected))
                        act.toast("Αποστολή επιλεγμένου")
                    }
                }
            ) {
                Icon(Icons.Default.Upload, contentDescription = "Αποστολή", tint = Amber)
            }
            IconButton(
                onClick = {
                    if (s.pendingRoute == null) {
                        act.toast("Επίλεξε πρώτα ένα δρομολόγιο")
                    } else {
                        showLoadConfirm = true
                    }
                }
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Φόρτωση", tint = Amber)
            }
            IconButton(onClick = { act.toast("Άνοιξε το CSV από Bluetooth/Email") }) {
                Icon(Icons.Default.Download, contentDescription = "Φόρτωση", tint = Amber)
            }
            var showDeleteConfirm by remember { mutableStateOf(false) }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Default.Delete, contentDescription = "Διαγραφή", tint = Color(0xFFEF5350))
            }
            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("Διαγραφή ιστορικού;") },
                    text = { Text("Θα διαγραφούν όλα τα δρομολόγια. Είσαι σίγουρος;") },
                    confirmButton = {
                        TextButton(onClick = {
                            s.routes = emptyList()
                            s.save()
                            showDeleteConfirm = false
                            act.toast("Ιστορικό διαγράφηκε")
                        }) { Text("Διαγραφή", color = Color(0xFFEF5350)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) { Text("Άκυρο") }
                    }
                )
            }
        }
        
        if (showLoadConfirm && s.pendingRoute != null) {
            AlertDialog(
                onDismissRequest = { showLoadConfirm = false },
                title = { Text("Φόρτωση δρομολογίου;") },
                text = { Text("Θέλεις να φορτώσεις το επιλεγμένο δρομολόγιο;") },
                confirmButton = {
                    TextButton(onClick = {
                        val pending = s.pendingRoute!!
                        s.orders = pending.orders
                        s.currentRouteId = pending.id
                        s.pendingRoute = null
                        showLoadConfirm = false
                        s.screen = "orders"
                        act.toast("Φορτώθηκε")
                    }) { Text("Φόρτωση") }
                },
                dismissButton = {
                    TextButton(onClick = { showLoadConfirm = false }) { Text("Άκυρο") }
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
    val dir = java.io.File(ctx.cacheDir, "exports")
    dir.mkdirs()
    val file = java.io.File(dir, "history_${System.currentTimeMillis()}.csv")
    file.writeText(csv.toString())
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(android.content.Intent.createChooser(intent, "Αποστολή CSV (Bluetooth / Email)"))
}


@Composable
fun CircularBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(60.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = color),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            val query = buildString {
                append(o.address)
                if (o.zip.isNotBlank()) append(", ").append(o.zip)
                val area = ZipAreas.areaFor(o.zip)
                if (area.isNotEmpty()) append(" (").append(area).append(")")
                append(", Ελλάδα")
            }
            val pin = geocodeAddress(ctx, query)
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
            properties = MapProperties(isMyLocationEnabled = true),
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
                                openNav(ctx, s.mapApp, o.navQuery(), pin)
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
