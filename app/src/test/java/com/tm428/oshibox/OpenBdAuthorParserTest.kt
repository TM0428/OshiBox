package com.tm428.oshibox

import com.tm428.oshibox.data.repository.BookLookupRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenBdAuthorParserTest {

    @Test
    fun `姓名カンマ区切りと役割サフィックスを除去する`() {
        assertEquals(
            listOf("羊太郎", "三嶋くろね"),
            BookLookupRepository.parseOpenBdAuthors("羊,太郎／著 三嶋,くろね／イラスト"),
        )
    }

    @Test
    fun `カンマなし単独著者`() {
        assertEquals(
            listOf("東野圭吾"),
            BookLookupRepository.parseOpenBdAuthors("東野圭吾／著"),
        )
    }

    @Test
    fun `全角スペース区切りと全角カンマ`() {
        assertEquals(
            listOf("著者A", "著者B"),
            BookLookupRepository.parseOpenBdAuthors("著者，A／著　著者、B／訳"),
        )
    }

    @Test
    fun `null と空文字は空リスト`() {
        assertEquals(emptyList<String>(), BookLookupRepository.parseOpenBdAuthors(null))
        assertEquals(emptyList<String>(), BookLookupRepository.parseOpenBdAuthors(""))
    }

    @Test
    fun `重複は除去される`() {
        assertEquals(
            listOf("同じ人"),
            BookLookupRepository.parseOpenBdAuthors("同じ,人／著 同じ,人／イラスト"),
        )
    }
}
