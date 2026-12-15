package com.example.aplikasi_pelayan_restoran.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.aplikasi_pelayan_restoran.data.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

class RestoranViewModel : ViewModel() {

    // ---------- Login ----------
    var loggedIn by mutableStateOf(false); private set
    var loginLoading by mutableStateOf(false); private set
    var loginError by mutableStateOf<String?>(null); private set

    fun login(user: String, pass: String) {
        if (loginLoading) return
        Sesi.username = user.trim()
        Sesi.password = pass
        loginLoading = true
        loginError = null
        viewModelScope.launch {
            try {
                menu = Klien.api.menu().data   // sekaligus uji akun
                loggedIn = true
            } catch (e: Exception) {
                loginError = pesanError(e)
            } finally {
                loginLoading = false
            }
        }
    }

    // ---------- Menu ----------
    var menu by mutableStateOf<List<Menu>>(emptyList()); private set
    var menuLoading by mutableStateOf(false); private set
    var menuError by mutableStateOf<String?>(null); private set

    fun muatMenu() {
        if (menuLoading) return
        menuLoading = true
        menuError = null
        viewModelScope.launch {
            try {
                menu = Klien.api.menu().data
            } catch (e: Exception) {
                menuError = pesanError(e)   // data lama tetap tampil
            } finally {
                menuLoading = false
            }
        }
    }

    // ---------- Pesanan baru ----------
    val keranjang = mutableStateMapOf<String, Int>()   // kode -> porsi (otomatis tergabung)
    var mengirim by mutableStateOf(false); private set
    var hasilPesan by mutableStateOf<String?>(null); private set
    var hasilSukses by mutableStateOf(false); private set
    var terakhir by mutableStateOf<Pair<String, PesananBaru>?>(null); private set
    private var tertunda: Pair<String, PesananBaru>? = null   // kiriman yang hasilnya belum pasti

    private fun info(teks: String, sukses: Boolean = false) {
        hasilPesan = teks
        hasilSukses = sukses
    }

    fun ubahJumlah(kode: String, delta: Int) {
        val baru = ((keranjang[kode] ?: 0) + delta).coerceIn(0, 999)
        if (baru == 0) keranjang.remove(kode) else keranjang[kode] = baru
    }

    fun kirimPesanan(mejaText: String) {
        if (mengirim) return
        val meja = mejaText.toIntOrNull()
        if (meja == null || meja !in 1..999) {
            info("Isi nomor meja dengan angka 1 sampai 999."); return
        }
        if (keranjang.isEmpty()) {
            info("Pilih minimal satu makanan."); return
        }
        if (keranjang.size > 50) {
            info("Satu pesanan maksimal 50 jenis makanan."); return
        }
        if (keranjang.values.any { it !in 1..999 }) {
            info("Jumlah porsi tiap makanan harus 1 sampai 999."); return
        }
        val body = PesananBaru(meja, keranjang.map { ItemBaru(it.key, it.value) })
        // Isi sama dengan kiriman tertunda -> pakai kunci lama; isi berbeda -> kunci baru
        val kunci = tertunda?.takeIf { it.second == body }?.first ?: UUID.randomUUID().toString()
        tertunda = kunci to body
        kirim(kunci, body)
    }

    fun ulangiTerakhir() {
        val t = terakhir ?: return
        if (mengirim) return
        kirim(t.first, t.second)   // kunci dan isi sama -> server membalas 200
    }

    private fun kirim(kunci: String, body: PesananBaru) {
        mengirim = true
        viewModelScope.launch {
            try {
                val r = Klien.api.buat(kunci, body)
                if (!r.isSuccessful) throw HttpException(r)
                val p = r.body()!!.data
                Log.d("API", "POST pesanan.php -> HTTP ${r.code()}, id=${p.id}")
                val total = rupiah(p.total_rupiah)
                if (r.code() == 201) {
                    info("Pesanan #${p.id} untuk meja ${body.nomor_meja} berhasil dikirim. Total $total.", true)
                } else {
                    info("Pesanan #${p.id} sudah tercatat sebelumnya, jadi tidak dibuat ganda. Total $total.", true)
                }
                terakhir = kunci to body
                tertunda = null
                keranjang.clear()
            } catch (e: IOException) {
                info("Koneksi terputus. Tekan Kirim pesanan lagi untuk mencoba ulang.")
            } catch (e: HttpException) {
                info(pesanError(e))
                if (e.code() < 500) tertunda = null
            } catch (e: Exception) {
                info(pesanError(e))
            } finally {
                mengirim = false
            }
        }
    }

    // ---------- Riwayat ----------
    var riwayat by mutableStateOf<List<Pesanan>>(emptyList()); private set
    var sebelumBerikutnya by mutableStateOf<Int?>(null); private set
    var riwayatLoading by mutableStateOf(false); private set
    var riwayatError by mutableStateOf<String?>(null); private set

    fun muatRiwayat(lanjut: Boolean = false) {
        if (riwayatLoading) return
        if (lanjut && sebelumBerikutnya == null) return
        riwayatLoading = true
        riwayatError = null
        viewModelScope.launch {
            try {
                val r = Klien.api.daftar(sebelum = if (lanjut) sebelumBerikutnya else null)
                riwayat = if (lanjut) (riwayat + r.data).distinctBy { it.id } else r.data
                sebelumBerikutnya = r.sebelum_berikutnya
            } catch (e: Exception) {
                riwayatError = pesanError(e)
            } finally {
                riwayatLoading = false
            }
        }
    }

    // ---------- Detail dan ubah status ----------
    var detail by mutableStateOf<Pesanan?>(null); private set
    var detailLoading by mutableStateOf(false); private set
    var detailError by mutableStateOf<String?>(null); private set
    var detailIdAktif = 0; private set
    var detailTidakAda by mutableStateOf(false); private set

    fun muatDetail(id: Int) {
        if (detailLoading) return
        detailIdAktif = id
        if (detail?.id != id) detail = null
        detailLoading = true
        detailError = null
        detailTidakAda = false
        viewModelScope.launch {
            try {
                detail = Klien.api.detail(id).data
            } catch (e: HttpException) {
                if (e.code() == 404) {
                    detailTidakAda = true
                    detailError = "Pesanan dengan ID $id tidak ditemukan. Periksa kembali nomornya."
                } else {
                    detailError = pesanError(e)
                }
            } catch (e: Exception) {
                detailError = pesanError(e)
            } finally {
                detailLoading = false
            }
        }
    }

    // ---------- Statistik ----------
    var statistik by mutableStateOf<Statistik?>(null); private set
    var statLoading by mutableStateOf(false); private set
    var statError by mutableStateOf<String?>(null); private set

    fun muatStatistik(tanggal: String) {   // format YYYY-MM-DD, zona WIB di sisi server
        if (statLoading) return
        statLoading = true
        statError = null
        statistik = null   // hasil lama/parsial tidak boleh terlihat
        viewModelScope.launch {
            try {
                val semua = mutableMapOf<Int, Pesanan>()   // ID dihitung satu kali
                var sebelum: Int? = null
                do {
                    val r = Klien.api.daftar(sebelum, tanggal, tanggal)
                    r.data.forEach { semua[it.id] = it }
                    sebelum = r.sebelum_berikutnya
                } while (sebelum != null)

                // Jika daftar tidak memuat total, ambil dari detail
                val list = semua.values.map { p ->
                    if (p.status == "selesai" && p.total_rupiah == null) Klien.api.detail(p.id).data else p
                }
                statistik = Statistik(
                    tanggal = tanggal,
                    jumlah = list.size,
                    perStatus = listOf("baru", "diproses", "selesai", "dibatalkan")
                        .associateWith { s -> list.count { it.status == s } },
                    nilaiSelesai = list.filter { it.status == "selesai" }.sumOf { it.total_rupiah ?: 0L }
                )
            } catch (e: Exception) {
                statError = "Gagal memuat statistik: ${pesanError(e)}"
            } finally {
                statLoading = false
            }
        }
    }

    fun ubahStatus(id: Int, status: String) {
        if (detailLoading) return
        detailLoading = true
        detailError = null
        viewModelScope.launch {
            try {
                val p = Klien.api.ubahStatus(id, UbahStatus(status)).data
                detail = p   // tampilan mengikuti respons server
                riwayat = riwayat.map { if (it.id == p.id) p else it }
            } catch (e: Exception) {
                detailError = pesanError(e)
            } finally {
                detailLoading = false
            }
        }
    }
}