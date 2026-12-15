package com.example.aeuolusfit;

import org.junit.Test;
import static org.junit.Assert.*;

public class LecturaTest {
    @Test public void limites() {
        long fecha=1000000;
        assertTrue(Lectura.reciente(fecha+119999,fecha));
        assertFalse(Lectura.reciente(fecha+120000,fecha));
        assertEquals("Desactualizado · hace 2 min",Lectura.estado(fecha+120000,fecha));
        assertEquals("Sin datos recientes · hace 5 min",Lectura.estado(fecha+300000,fecha));
        assertFalse(Lectura.reciente(fecha,0));
        assertFalse(Lectura.reciente(fecha,fecha+60000));
    }
}
