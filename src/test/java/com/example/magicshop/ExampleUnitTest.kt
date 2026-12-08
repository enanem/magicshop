package com.example.magicshop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FormatTests {

    @Test
    fun `ноль форматируется как 0 тенге`() {
        assertEquals("0 ₸", 0.tenge())
    }

    @Test
    fun `число меньше тысячи без пробела`() {
        assertEquals("999 ₸", 999.tenge())
    }

    @Test
    fun `тысяча отделяется пробелом`() {
        assertEquals("1 000 ₸", 1000.tenge())
    }

    @Test
    fun `цена из макета 11 290`() {
        assertEquals("11 290 ₸", 11290.tenge())
    }

    @Test
    fun `миллион с двумя пробелами`() {
        assertEquals("1 234 567 ₸", 1234567.tenge())
    }

    @Test
    fun `слово товар для 1 21 101`() {
        assertEquals("товар", itemsWord(1))
        assertEquals("товар", itemsWord(21))
        assertEquals("товар", itemsWord(101))
    }

    @Test
    fun `слово товара для 2 3 4 и 22`() {
        assertEquals("товара", itemsWord(2))
        assertEquals("товара", itemsWord(3))
        assertEquals("товара", itemsWord(4))
        assertEquals("товара", itemsWord(22))
    }

    @Test
    fun `слово товаров для 0 5 10 и 25`() {
        assertEquals("товаров", itemsWord(0))
        assertEquals("товаров", itemsWord(5))
        assertEquals("товаров", itemsWord(10))
        assertEquals("товаров", itemsWord(25))
    }

    @Test
    fun `слово товаров для исключений 11 12 13 14`() {
        assertEquals("товаров", itemsWord(11))
        assertEquals("товаров", itemsWord(12))
        assertEquals("товаров", itemsWord(13))
        assertEquals("товаров", itemsWord(14))
    }

    @Test
    fun `слово товаров для 111 и 112`() {
        assertEquals("товаров", itemsWord(111))
        assertEquals("товаров", itemsWord(112))
    }
}
