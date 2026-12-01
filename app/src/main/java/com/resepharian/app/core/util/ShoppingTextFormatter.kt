package com.resepharian.app.core.util

import com.resepharian.app.domain.model.ShoppingItem
import com.resepharian.app.domain.model.ShoppingItemSource

/**
 * Utilitas murni untuk memformat daftar sumber takaran [ShoppingItem] menjadi teks tampilan (BR-13, BR-14).
 */
object ShoppingTextFormatter {

    const val DEFAULT_EMPTY_MEASURE = "secukupnya"
    const val MEASURE_SEPARATOR = " + "

    /**
     * Mengurutkan [sources] berdasarkan `addedAt`, mengganti takaran kosong menjadi [emptyMeasureLabel],
     * lalu menggabungkannya dengan `" + "` tanpa menjumlahkan.
     */
    fun formatMeasures(
        sources: List<ShoppingItemSource>,
        emptyMeasureLabel: String = DEFAULT_EMPTY_MEASURE
    ): String {
        if (sources.isEmpty()) return emptyMeasureLabel
        return sources
            .sortedBy { it.addedAt }
            .joinToString(separator = MEASURE_SEPARATOR) { source ->
                source.measureText.trim().ifEmpty { emptyMeasureLabel }
            }
    }

    /**
     * Memformat satu baris item daftar belanja menjadi `"Nama: takaran1 + takaran2"`.
     */
    fun formatItemLine(
        item: ShoppingItem,
        emptyMeasureLabel: String = DEFAULT_EMPTY_MEASURE
    ): String = "${item.displayName}: ${formatMeasures(item.sources, emptyMeasureLabel)}"
}
