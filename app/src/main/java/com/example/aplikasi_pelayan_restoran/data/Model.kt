package com.example.aplikasi_pelayan_restoran.data

data class Menu(val kode_makanan: String, val nama_makanan: String, val harga_rupiah: Long)
data class MenuResponse(val data: List<Menu>)

data class ItemBaru(val kode_makanan: String, val jumlah_porsi: Int)
data class PesananBaru(val nomor_meja: Int, val items: List<ItemBaru>)
data class UbahStatus(val status: String)

// Semua dibuat nullable agar aman jika ada field yang tidak dikirim server
data class ItemPesanan(
    val kode_makanan: String? = null,
    val nama_makanan: String? = null,
    val jumlah_porsi: Int? = null,
    val subtotal_rupiah: Long? = null
)

data class Pesanan(
    val id: Int,
    val nomor_meja: Int? = null,
    val status: String? = null,
    val total_rupiah: Long? = null,
    val dibuat_pada: String? = null,
    val items: List<ItemPesanan>? = null
)

data class PesananResponse(val data: Pesanan)
data class DaftarResponse(val data: List<Pesanan>, val sebelum_berikutnya: Int? = null)
data class ErrorResponse(val pesan: String? = null)

data class Statistik(
    val tanggal: String,
    val jumlah: Int,
    val perStatus: Map<String, Int>,
    val nilaiSelesai: Long
)