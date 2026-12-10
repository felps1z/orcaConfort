package com.orcaconfort.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FormatadoresTest {

    @Test
    fun `formatarTelefone aplica mascara progressiva sem letras`() {
        assertEquals("", Formatadores.formatarTelefone(""))
        assertEquals("", Formatadores.formatarTelefone("abc"))
        assertEquals("(11", Formatadores.formatarTelefone("11"))
        assertEquals("(11)98765", Formatadores.formatarTelefone("1198765"))
        assertEquals("(11)98765-4321", Formatadores.formatarTelefone("11a98765b4321999"))
    }

    @Test
    fun `formatarDataEntrada aplica mascara progressiva ddMMyyyy`() {
        assertEquals("", Formatadores.formatarDataEntrada(""))
        assertEquals("20", Formatadores.formatarDataEntrada("20"))
        assertEquals("20/11", Formatadores.formatarDataEntrada("2011"))
        assertEquals("20/11/2026", Formatadores.formatarDataEntrada("20/11/2026"))
        assertEquals("20/11/2026", Formatadores.formatarDataEntrada("2011202699"))
    }

    @Test
    fun `parseDataParaTimestamp aceita digitos e data formatada com ida e volta`() {
        val tsDeDigitos = Formatadores.parseDataParaTimestamp("20112026")
        val tsFormatada = Formatadores.parseDataParaTimestamp("20/11/2026")

        assertNotNull(tsDeDigitos)
        assertEquals(tsFormatada, tsDeDigitos)
        assertEquals("20/11/2026", Formatadores.formatarData(tsDeDigitos))
        assertEquals("20112026", Formatadores.formatarDataDigitos(tsDeDigitos))
    }

    @Test
    fun `parseDataParaTimestamp rejeita data incompleta ou invalida`() {
        assertNull(Formatadores.parseDataParaTimestamp("2011"))
        assertNull(Formatadores.parseDataParaTimestamp("32/13/2026"))
    }
}
