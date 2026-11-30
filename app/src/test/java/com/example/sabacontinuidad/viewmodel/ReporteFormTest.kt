package com.example.sabacontinuidad.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReporteFormTest {

    private val reporteValido = ReporteForm(
        equipo = "CAJ-01",
        area = "Salida",
        problema = "Barrera bloqueada",
        descripcion = "La barrera queda abajo al validar el ticket."
    )

    @Test
    fun formularioInicial_esInvalido() {
        assertFalse(ReporteForm().valido)
    }

    @Test
    fun formularioConDatosCompletos_esValido() {
        assertTrue(reporteValido.valido)
    }

    @Test
    fun equipoConSoloEspacios_pideIngresarElCodigo() {
        val reporte = reporteValido.copy(equipo = "   ")

        assertEquals("Ingresa el código del equipo", reporte.errorEquipo)
        assertFalse(reporte.valido)
    }

    @Test
    fun equipoConDosCaracteresYEspacios_esDemasiadoCorto() {
        val reporte = reporteValido.copy(equipo = " AB ")

        assertEquals(
            "El código debe tener al menos 3 caracteres",
            reporte.errorEquipo
        )
        assertFalse(reporte.valido)
    }

    @Test
    fun equipoConExactamenteTresCaracteres_esValido() {
        val reporte = reporteValido.copy(equipo = "A01")

        assertNull(reporte.errorEquipo)
        assertTrue(reporte.valido)
    }

    @Test
    fun problemaSinSeleccionar_pideSeleccionarUno() {
        val reporte = reporteValido.copy(problema = "   ")

        assertEquals("Selecciona el problema", reporte.errorProblema)
        assertFalse(reporte.valido)
    }

    @Test
    fun descripcionConNueveCaracteres_esDemasiadoCorta() {
        val reporte = reporteValido.copy(descripcion = "123456789")

        assertEquals(
            "Describe el problema (mínimo 10 caracteres)",
            reporte.errorDescripcion
        )
        assertFalse(reporte.valido)
    }

    @Test
    fun descripcionConExactamenteDiezCaracteres_esValida() {
        val reporte = reporteValido.copy(descripcion = "1234567890")

        assertNull(reporte.errorDescripcion)
        assertTrue(reporte.valido)
    }

    @Test
    fun espaciosAlInicioYAlFinal_noCuentanParaElMinimoDeDescripcion() {
        val reporte = reporteValido.copy(descripcion = " 123456789 ")

        assertEquals(
            "Describe el problema (mínimo 10 caracteres)",
            reporte.errorDescripcion
        )
        assertFalse(reporte.valido)
    }

    @Test
    fun areaVacia_permiteValidarElFormulario() {
        val reporte = reporteValido.copy(area = "")

        assertNull(reporte.errorArea)
        assertTrue(reporte.valido)
    }
}