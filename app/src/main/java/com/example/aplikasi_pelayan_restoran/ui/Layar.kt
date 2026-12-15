package com.example.aplikasi_pelayan_restoran.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List as IkonDaftar
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aplikasi_pelayan_restoran.data.Menu
import com.example.aplikasi_pelayan_restoran.data.Pesanan
import com.example.aplikasi_pelayan_restoran.data.rupiah
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// ======================= Komponen umum =======================

private data class Gaya(val label: String, val warna: Color)

private fun gayaStatus(status: String?): Gaya = when (status) {
    "baru" -> Gaya("Baru", Color(0xFF1565C0))
    "diproses" -> Gaya("Diproses", Color(0xFFEF6C00))
    "selesai" -> Gaya("Selesai", Color(0xFF2E7D32))
    "dibatalkan" -> Gaya("Dibatalkan", Color(0xFFC62828))
    else -> Gaya(status ?: "-", Color(0xFF616161))
}

private fun formatTanggal(iso: String): String = try {
    LocalDate.parse(iso).format(
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))
    )
} catch (e: Exception) {
    iso
}

@Composable
fun LabelStatus(status: String?) {
    val g = gayaStatus(status)
    Surface(shape = RoundedCornerShape(50), color = g.warna.copy(alpha = 0.15f)) {
        Text(
            g.label, color = g.warna,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KartuError(pesan: String, coba: (() -> Unit)? = null) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(pesan, Modifier.weight(1f))
            if (coba != null) TextButton(onClick = coba) { Text("Coba lagi") }
        }
    }
}

@Composable
fun KartuHasil(teks: String, sukses: Boolean) {
    val warna = if (sukses) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.errorContainer
    val isi = if (sukses) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onErrorContainer
    Card(colors = CardDefaults.cardColors(containerColor = warna, contentColor = isi)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (sukses) Icons.Default.CheckCircle else Icons.Default.Warning, null)
            Spacer(Modifier.width(8.dp))
            Text(teks)
        }
    }
}

@Composable
fun StatusMuat(loading: Boolean, error: String?, bisaCoba: Boolean = true, coba: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error != null) KartuError(error, if (bisaCoba) coba else null)
    }
}

@Composable
fun KosongView(emoji: String, teks: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 48.sp)
        Spacer(Modifier.height(8.dp))
        Text(teks, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

// ======================= Kerangka utama =======================

@Composable
fun AplikasiRestoran(vm: RestoranViewModel = viewModel()) {
    if (!vm.loggedIn) LoginScreen(vm) else Utama(vm)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Utama(vm: RestoranViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var detailId by remember { mutableStateOf<Int?>(null) }
    val d = detailId
    val judul = listOf("Menu", "Pesan", "Riwayat", "Status", "Statistik")
    val ikon: List<ImageVector> = listOf(
        Icons.Default.Home, Icons.Default.ShoppingCart,
        Icons.AutoMirrored.Filled.IkonDaftar, Icons.Default.Edit, Icons.Default.DateRange
    )

    BackHandler(enabled = d != null) { detailId = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (d != null) "Pesanan #$d" else judul[tab], fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    if (d != null) {
                        IconButton(onClick = { detailId = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                },
                actions = {
                    if (d == null && (tab == 0 || tab == 2)) {
                        IconButton(onClick = { if (tab == 0) vm.muatMenu() else vm.muatRiwayat() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Segarkan")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                judul.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i; detailId = null },
                        icon = { Icon(ikon[i], contentDescription = null) },
                        label = { Text(t, maxLines = 1) }
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).consumeWindowInsets(pad).imePadding().fillMaxSize()) {
            if (d != null) DetailScreen(vm, d)
            else when (tab) {
                0 -> MenuScreen(vm)
                1 -> PesanScreen(vm)
                2 -> RiwayatScreen(vm) { detailId = it }
                3 -> StatusScreen(vm)
                else -> StatistikScreen(vm)
            }
        }
    }
}

// ======================= Login =======================

@Composable
fun LoginScreen(vm: RestoranViewModel) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var lihat by remember { mutableStateOf(false) }
    val fokus = LocalFocusManager.current

    Scaffold { pad ->
        Column(
            Modifier.padding(pad).imePadding().fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Text("🍽️", fontSize = 40.sp) }
            }
            Spacer(Modifier.height(16.dp))
            Text("Aplikasi Pelayan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Masuk dengan akun uji dari dosen",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = user, onValueChange = { user = it },
                label = { Text("Username") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Person, null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = pass, onValueChange = { pass = it },
                label = { Text("Kata sandi") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Lock, null) },
                trailingIcon = {
                    TextButton(onClick = { lihat = !lihat }) { Text(if (lihat) "Sembunyi" else "Lihat") }
                },
                visualTransformation = if (lihat) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    fokus.clearFocus()
                    if (user.isNotBlank()) vm.login(user, pass)
                }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { fokus.clearFocus(); vm.login(user, pass) },
                enabled = !vm.loginLoading && user.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (vm.loginLoading) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp), strokeWidth = 2.dp, color = LocalContentColor.current
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Memeriksa…")
                } else Text("Masuk")
            }
            vm.loginError?.let {
                Spacer(Modifier.height(12.dp))
                KartuError(it)
            }
        }
    }
}

// ======================= Menu =======================

@Composable
fun KartuMenu(m: Menu, sorot: Boolean = false, aksi: @Composable () -> Unit = {}) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (sorot) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.nama_makanan, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Kode ${m.kode_makanan}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    rupiah(m.harga_rupiah), color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            aksi()
        }
    }
}

@Composable
fun MenuScreen(vm: RestoranViewModel) {
    var cari by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { if (vm.menu.isEmpty()) vm.muatMenu() }
    val tampil = vm.menu.filter {
        it.nama_makanan.contains(cari, ignoreCase = true) || it.kode_makanan.contains(cari, ignoreCase = true)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = cari, onValueChange = { cari = it },
                placeholder = { Text("Cari makanan…") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { StatusMuat(vm.menuLoading, vm.menuError) { vm.muatMenu() } }
        if (!vm.menuLoading && vm.menuError == null && tampil.isEmpty()) {
            item {
                KosongView("🍽️", if (cari.isBlank()) "Belum ada menu aktif" else "Makanan tidak ditemukan")
            }
        }
        items(tampil, key = { it.kode_makanan }) { m -> KartuMenu(m) }
    }
}

// ======================= Pesanan baru =======================

@Composable
fun Stepper(q: Int, kurang: () -> Unit, tambah: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (q > 0) {
            FilledTonalIconButton(onClick = kurang) { Text("−", fontSize = 20.sp) }
            Text(
                "$q", Modifier.widthIn(min = 32.dp),
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold
            )
        }
        FilledIconButton(onClick = tambah) { Icon(Icons.Default.Add, contentDescription = "Tambah") }
    }
}

@Composable
fun PesanScreen(vm: RestoranViewModel) {
    var meja by remember { mutableStateOf("") }
    var konfirmasi by remember { mutableStateOf(false) }
    val fokus = LocalFocusManager.current
    LaunchedEffect(Unit) { if (vm.menu.isEmpty()) vm.muatMenu() }

    val totalPorsi = vm.keranjang.values.sum()
    val perkiraan = vm.menu.sumOf { (vm.keranjang[it.kode_makanan] ?: 0) * it.harga_rupiah }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = meja,
                    onValueChange = { meja = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Nomor meja (1–999)") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Place, null) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number, imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { fokus.clearFocus() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item { StatusMuat(vm.menuLoading, vm.menuError) { vm.muatMenu() } }
            item { Text("Pilih menu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (!vm.menuLoading && vm.menuError == null && vm.menu.isEmpty()) {
                item { KosongView("🍽️", "Belum ada menu aktif") }
            }
            items(vm.menu, key = { it.kode_makanan }) { m ->
                val q = vm.keranjang[m.kode_makanan] ?: 0
                KartuMenu(m, sorot = q > 0) {
                    Stepper(
                        q,
                        kurang = { vm.ubahJumlah(m.kode_makanan, -1) },
                        tambah = { vm.ubahJumlah(m.kode_makanan, 1) }
                    )
                }
            }
        }

        // Ringkasan keranjang (selalu terlihat)
        Surface(shadowElevation = 8.dp, tonalElevation = 2.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.hasilPesan?.let { KartuHasil(it, vm.hasilSukses) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (totalPorsi == 0) {
                            Text("Keranjang masih kosong", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text("$totalPorsi porsi · ${vm.keranjang.size} jenis")
                            Text(
                                "Perkiraan ${rupiah(perkiraan)}",
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    TextButton(onClick = { vm.keranjang.clear() }, enabled = totalPorsi > 0) {
                        Text("Kosongkan")
                    }
                }
                Button(
                    onClick = { fokus.clearFocus(); konfirmasi = true },
                    enabled = !vm.mengirim && totalPorsi > 0,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (vm.mengirim) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Mengirim…")
                    } else Text("Kirim pesanan")
                }
            }
        }
    }

    if (konfirmasi) {
        AlertDialog(
            onDismissRequest = { konfirmasi = false },
            title = { Text("Kirim pesanan?") },
            text = {
                Text("Meja ${meja.ifBlank { "-" }} · $totalPorsi porsi · perkiraan ${rupiah(perkiraan)}")
            },
            confirmButton = {
                TextButton(onClick = { konfirmasi = false; vm.kirimPesanan(meja) }) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { konfirmasi = false }) { Text("Batal") } }
        )
    }
}

// ======================= Riwayat =======================

@Composable
fun KartuPesanan(p: Pesanan, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Pesanan #${p.id}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Meja ${p.nomor_meja ?: "-"}" + (p.dibuat_pada?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    rupiah(p.total_rupiah), color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            LabelStatus(p.status)
        }
    }
}

@Composable
fun RiwayatScreen(vm: RestoranViewModel, buka: (Int) -> Unit) {
    var filter by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { if (vm.riwayat.isEmpty()) vm.muatRiwayat() }
    val daftar = if (filter == null) vm.riwayat else vm.riwayat.filter { it.status == filter }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Semua") })
                listOf("baru", "diproses", "selesai", "dibatalkan").forEach { s ->
                    FilterChip(
                        selected = filter == s,
                        onClick = { filter = if (filter == s) null else s },
                        label = { Text(gayaStatus(s).label) }
                    )
                }
            }
        }
        item { StatusMuat(vm.riwayatLoading, vm.riwayatError) { vm.muatRiwayat() } }
        if (!vm.riwayatLoading && vm.riwayatError == null && daftar.isEmpty()) {
            item {
                KosongView(
                    "🧾",
                    if (filter == null) "Belum ada pesanan"
                    else "Tidak ada pesanan berstatus ini di data yang sudah dimuat"
                )
            }
        }
        items(daftar, key = { it.id }) { p -> KartuPesanan(p) { buka(p.id) } }
        if (vm.sebelumBerikutnya != null) {
            item {
                OutlinedButton(
                    onClick = { vm.muatRiwayat(lanjut = true) },
                    enabled = !vm.riwayatLoading,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Muat lagi") }
            }
        }
    }
}

// ======================= Detail dan ubah status =======================

@Composable
fun DetailScreen(vm: RestoranViewModel, id: Int) {
    LaunchedEffect(id) { vm.muatDetail(id) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        DetailIsi(vm)
    }
}

@Composable
fun StatusScreen(vm: RestoranViewModel) {
    var idText by remember { mutableStateOf("") }
    val fokus = LocalFocusManager.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Masukkan ID pesanan untuk melihat dan mengubah statusnya.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = idText, onValueChange = { idText = it.filter { c -> c.isDigit() } },
            label = { Text("ID pesanan") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                fokus.clearFocus()
                idText.toIntOrNull()?.let { vm.muatDetail(it) }
            }),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { fokus.clearFocus(); idText.toIntOrNull()?.let { vm.muatDetail(it) } },
            enabled = idText.toIntOrNull() != null && !vm.detailLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Cari pesanan") }
        DetailIsi(vm)
    }
}

@Composable
fun DetailIsi(vm: RestoranViewModel) {
    var konfirmasiBatal by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusMuat(vm.detailLoading, vm.detailError, bisaCoba = !vm.detailTidakAda) {
            if (vm.detailIdAktif != 0) vm.muatDetail(vm.detailIdAktif)
        }
        val p = vm.detail
        if (p != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Pesanan #${p.id}", Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                        )
                        LabelStatus(p.status)
                    }
                    Text("Meja ${p.nomor_meja ?: "-"}")
                    p.dibuat_pada?.let {
                        Text(
                            "Dibuat: $it", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider()
                    p.items.orEmpty().forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(it.nama_makanan ?: it.kode_makanan ?: "-")
                                Text(
                                    "${it.jumlah_porsi ?: "-"} porsi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(rupiah(it.subtotal_rupiah))
                        }
                    }
                    HorizontalDivider()
                    Row {
                        Text("Total", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text(
                            rupiah(p.total_rupiah), fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            when (p.status) {
                "baru" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.ubahStatus(p.id, "diproses") },
                        enabled = !vm.detailLoading,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Proses") }
                    OutlinedButton(
                        onClick = { konfirmasiBatal = true },
                        enabled = !vm.detailLoading,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Batalkan") }
                }
                "diproses" -> Button(
                    onClick = { vm.ubahStatus(p.id, "selesai") },
                    enabled = !vm.detailLoading,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Tandai selesai") }
                else -> Text(
                    "Pesanan ini sudah ${gayaStatus(p.status).label.lowercase()}. Tidak ada tindakan lanjutan.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (konfirmasiBatal) {
                AlertDialog(
                    onDismissRequest = { konfirmasiBatal = false },
                    title = { Text("Batalkan pesanan?") },
                    text = { Text("Pesanan yang sudah dibatalkan tidak dapat diubah lagi.") },
                    confirmButton = {
                        TextButton(onClick = { konfirmasiBatal = false; vm.ubahStatus(p.id, "dibatalkan") }) {
                            Text("Ya, batalkan")
                        }
                    },
                    dismissButton = { TextButton(onClick = { konfirmasiBatal = false }) { Text("Tidak") } }
                )
            }
        }
    }
}

// ======================= Statistik =======================

@Composable
private fun KartuAngka(status: String, jumlah: Int, modifier: Modifier = Modifier) {
    val g = gayaStatus(status)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = g.warna.copy(alpha = 0.12f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(g.label, color = g.warna, fontWeight = FontWeight.SemiBold)
            Text("$jumlah", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatistikScreen(vm: RestoranViewModel) {
    var tanggal by remember { mutableStateOf(LocalDate.now(ZoneId.of("Asia/Jakarta")).toString()) }
    var buka by remember { mutableStateOf(false) }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.parse(tanggal)
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )

    if (buka) {
        DatePickerDialog(
            onDismissRequest = { buka = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        tanggal = java.time.Instant.ofEpochMilli(it)
                            .atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    buka = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { buka = false }) { Text("Batal") } }
        ) { DatePicker(state = state) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = { buka = true },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Icon(Icons.Default.DateRange, null)
            Spacer(Modifier.width(8.dp))
            Text(formatTanggal(tanggal))
        }
        Button(
            onClick = { vm.muatStatistik(tanggal) },
            enabled = !vm.statLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Tampilkan statistik") }

        StatusMuat(vm.statLoading, vm.statError) { vm.muatStatistik(tanggal) }

        vm.statistik?.let { s ->
            Text(
                "${formatTanggal(s.tanggal)} (WIB)",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
            )
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Total pesanan")
                    Text("${s.jumlah}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                }
            }
            if (s.jumlah == 0) {
                Text(
                    "Tidak ada pesanan pada tanggal ini.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KartuAngka("baru", s.perStatus["baru"] ?: 0, Modifier.weight(1f))
                KartuAngka("diproses", s.perStatus["diproses"] ?: 0, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KartuAngka("selesai", s.perStatus["selesai"] ?: 0, Modifier.weight(1f))
                KartuAngka("dibatalkan", s.perStatus["dibatalkan"] ?: 0, Modifier.weight(1f))
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Nilai pesanan selesai", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        rupiah(s.nilaiSelesai), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}