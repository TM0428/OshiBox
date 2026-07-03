package com.tm428.oshibox

import com.tm428.oshibox.data.transfer.TransferRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvEscapeTest {

    @Test
    fun `通常の文字列はそのまま`() {
        assertEquals("推しの本", TransferRepository.escapeCsv("推しの本"))
    }

    @Test
    fun `カンマを含むと引用符で囲む`() {
        assertEquals("\"C105, 東6\"", TransferRepository.escapeCsv("C105, 東6"))
    }

    @Test
    fun `引用符は二重化して囲む`() {
        assertEquals("\"本\"\"仮\"\"版\"", TransferRepository.escapeCsv("本\"仮\"版"))
    }

    @Test
    fun `改行を含むと引用符で囲む`() {
        assertEquals("\"1行目\n2行目\"", TransferRepository.escapeCsv("1行目\n2行目"))
    }

    @Test
    fun `空文字はそのまま`() {
        assertEquals("", TransferRepository.escapeCsv(""))
    }
}
