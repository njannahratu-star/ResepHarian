package com.resepharian.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MeasureParserTest {

    @Test
    fun `takaran angka tunggal 1 cup dikali 2 menjadi 2 cup`() {
        assertEquals("2 cup", MeasureParser.scale("1 cup", 2.0))
    }

    @Test
    fun `takaran pecahan setengah tsp dikali 2 menjadi 1 tsp`() {
        assertEquals("1 tsp", MeasureParser.scale("1/2 tsp", 2.0))
    }

    @Test
    fun `takaran campuran satu setengah cup dikali 2 menjadi 3 cup`() {
        assertEquals("3 cup", MeasureParser.scale("1 1/2 cup", 2.0))
    }

    @Test
    fun `takaran bukan angka seperti pinch tidak berubah`() {
        assertEquals("pinch", MeasureParser.scale("pinch", 2.0))
    }

    @Test
    fun `takaran rentang 2-3 cloves dan 1 to 2 cups tidak berubah`() {
        assertEquals("2-3 cloves", MeasureParser.scale("2-3 cloves", 2.0))
        assertEquals("1 to 2 cups", MeasureParser.scale("1 to 2 cups", 2.0))
        assertEquals("1 - 2 tbsp", MeasureParser.scale("1 - 2 tbsp", 3.0))
    }

    @Test
    fun `takaran string kosong tetap string kosong`() {
        assertEquals("", MeasureParser.scale("", 2.0))
    }

    @Test
    fun `takaran desimal diformat maksimal 2 desimal tanpa nol di belakang`() {
        assertEquals("1.5 tbsp", MeasureParser.scale("0.5 tbsp", 3.0))
        assertEquals("0.25 tsp", MeasureParser.scale("0.5 tsp", 0.5))
        assertEquals("0.67 cup", MeasureParser.scale("1/3 cup", 2.0))
        assertEquals("300g", MeasureParser.scale("200g", 1.5))
    }
}
