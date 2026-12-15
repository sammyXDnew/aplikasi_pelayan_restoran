package com.example.aplikasi_pelayan_restoran.data

import android.util.Log
import com.example.aplikasi_pelayan_restoran.BuildConfig
import com.google.gson.Gson
import okhttp3.Credentials
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.IOException
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

interface ApiRestoran {
    @GET("menu.php")
    suspend fun menu(): MenuResponse

    @POST("pesanan.php")
    suspend fun buat(
        @Header("Idempotency-Key") kunci: String,
        @Body body: PesananBaru
    ): Response<PesananResponse>

    @GET("pesanan.php")
    suspend fun daftar(
        @Query("sebelum") sebelum: Int? = null,
        @Query("tanggal_awal") awal: String? = null,
        @Query("tanggal_akhir") akhir: String? = null
    ): DaftarResponse

    @GET("pesanan.php")
    suspend fun detail(@Query("id") id: Int): PesananResponse

    @PATCH("pesanan.php")
    suspend fun ubahStatus(
        @Query("id") id: Int,
        @Body body: UbahStatus
    ): PesananResponse
}

// Akun hanya disimpan di memori, tidak ditulis ke kode/log/file
object Sesi {
    var username = ""
    var password = ""
}

object Klien {
    private val http = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Authorization", Credentials.basic(Sesi.username, Sesi.password))
                    .build()
            )
        }
        .build()

    val api: ApiRestoran = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiRestoran::class.java)
}

fun rupiah(n: Long?): String =
    if (n == null) "-" else "Rp" + NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(n)

private fun bacaPesan(e: HttpException): String? = try {
    Gson().fromJson(e.response()?.errorBody()?.string(), ErrorResponse::class.java)?.pesan
} catch (x: Exception) {
    null
}

fun pesanError(e: Throwable): String = when (e) {
    is HttpException -> {
        val req = e.response()?.raw()?.request
        Log.w("API", "HTTP ${e.code()} ${req?.method} ${req?.url} ${Date()}")
        when (e.code()) {
            400 -> "Data yang dikirim belum sesuai. Periksa kembali isiannya."
            401 -> "Username atau kata sandi salah. Periksa kembali akun Anda."
            404 -> "Data tidak ditemukan. Periksa kembali nomor atau alamat server."
            409 -> "Permintaan bertabrakan dengan data yang ada, misalnya urutan status tidak sesuai."
            415 -> "Format data tidak didukung server."
            422 -> bacaPesan(e) ?: "Data belum valid. Periksa kembali isiannya."
            in 500..599 -> "Server sedang bermasalah. Coba lagi beberapa saat lagi."
            else -> "Terjadi kesalahan saat menghubungi server."
        }
    }
    is IOException -> "Tidak dapat terhubung ke server. Periksa koneksi internet lalu coba lagi."
    else -> e.message ?: "Terjadi kesalahan."
}