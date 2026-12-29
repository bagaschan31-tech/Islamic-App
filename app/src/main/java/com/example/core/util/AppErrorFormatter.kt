package com.example.core.util

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import com.squareup.moshi.JsonDataException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import retrofit2.HttpException

object AppErrorFormatter {

    fun toUserFriendlyMessage(error: Throwable?, fallback: String = "Terjadi kendala saat memproses data."): String {
        if (error == null) return fallback
        val msg = error.message.orEmpty()
        return when {
            error is SQLiteFullException || msg.contains("ENOSPC", ignoreCase = true) || msg.contains("No space left", ignoreCase = true) ->
                "Penyimpanan perangkat hampir penuh. Hapus cache konten yang tidak diperlukan sebelum mengunduh lagi."
            error is SQLiteException ->
                "Gagal membaca atau menyimpan database lokal. Silakan coba lagi atau periksa ruang penyimpanan."
            error is UnknownHostException ->
                "Koneksi internet tidak terhubung. Konten yang sudah tersimpan tetap dapat dibuka secara offline."
            error is SocketTimeoutException ->
                "Koneksi ke server lambat atau habis waktu. Periksa jaringan Anda lalu coba lagi."
            error is HttpException -> when (error.code()) {
                404 -> "Konten yang diminta tidak ditemukan pada sumber data."
                429 -> "Terlalu banyak permintaan ke server. Tunggu beberapa saat lalu coba lagi."
                in 500..599 -> "Server sumber data sedang mengalami gangguan sementara."
                else -> "Server mengembalikan respons yang tidak valid (${error.code()})."
            }
            error is JsonDataException ->
                "Data dari server tidak lengkap atau formatnya berubah. Menggunakan cadangan lokal bila tersedia."
            error is IOException ->
                "Koneksi internet terputus saat mengunduh data. Progres sebelumnya tetap aman tersimpan."
            else -> fallback
        }
    }
}
