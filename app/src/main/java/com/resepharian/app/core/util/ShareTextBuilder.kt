package com.resepharian.app.core.util

import com.resepharian.app.domain.model.ShoppingItem
import java.time.LocalDate

/**
 * Pembentuk teks murni untuk membagikan item daftar belanja yang belum dicentang (BR-21).
 */
object ShareTextBuilder {

    private const val SHARE_TITLE = "Daftar Belanja ResepHarian"

    private val INDONESIAN_MONTHS = listOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember"
    )

    /**
     * Memformat [date] ke tanggal Bahasa Indonesia, misalnya `"4 November 2026"`.
     */
    fun formatIndonesianDate(date: LocalDate): String =
        "${date.dayOfMonth} ${INDONESIAN_MONTHS[date.monthValue - 1]} ${date.year}"

    /**
     * Menghasilkan teks bagikan untuk item yang belum dicentang pada [items], atau `null` jika kosong.
     */
    fun build(
        items: List<ShoppingItem>,
        date: LocalDate = LocalDate.now()
    ): String? {
        val uncheckedItems = items.filter { !it.isChecked }
        if (uncheckedItems.isEmpty()) return null

        val lines = buildList {
            add(SHARE_TITLE)
            add(formatIndonesianDate(date))
            uncheckedItems.forEach { item ->
                add("- ${ShoppingTextFormatter.formatItemLine(item)}")
            }
        }
        return lines.joinToString(separator = "\n")
    }
}
