package com.example.aeuolusfit;

import org.junit.Test;
import java.io.StringReader;
import java.util.*;
import static org.junit.Assert.*;

public class MotorTest {
    @Test public void fotoSoloDeHoy(){
        Calendar c=Calendar.getInstance();
        c.set(2026,11,16,0,1,0);
        long ahora=c.getTimeInMillis();
        assertTrue(FotoHoy.deHoy(ahora-30000,ahora));
        assertFalse(FotoHoy.deHoy(ahora-120000,ahora));
        assertFalse(FotoHoy.deHoy(ahora+60000,ahora));
        assertFalse(FotoHoy.deHoy(0,ahora));
    }
    @Test public void limiteDeUnaHora(){
        long ahora=9_000_000;
        assertTrue(Motor.usarSensor(0.,ahora-3600000,ahora));
        assertTrue(Motor.usarSensor(-4.,ahora-300000,ahora));
        assertFalse(Motor.usarSensor(17.,ahora-3600001,ahora));
        assertFalse(Motor.usarSensor(null,ahora,ahora));
        assertFalse(Motor.usarSensor(Double.NaN,ahora,ahora));
        assertFalse(Motor.usarSensor(24.,0,ahora));
        assertFalse(Motor.usarSensor(24.,ahora+30001,ahora));
    }
    @Test public void aprendizaje(){
        assertEquals(-1,Motor.aprender(0,-1),0);
        assertEquals(3,Motor.aprender(3,0),0);
        assertEquals(10,Motor.aprender(10,1),0);
        assertEquals(-10,Motor.aprender(-10,-1),0);
    }
    @Test public void prendas(){
        Prenda p=new Prenda("1","Lana","Jersey","Frío","","u","perfil_1");
        assertTrue(Motor.visible(p,"perfil_1"));
        assertFalse(Motor.visible(p,"perfil_2"));
        assertTrue(Motor.visible(new Prenda(),"perfil_1"));
        assertTrue(Motor.sugerir(10,true,Arrays.asList(p)).contains("Lana"));
        assertFalse(Motor.sugerir(30,false,Arrays.asList(p)).contains("Lana"));
        assertTrue(Motor.sugerir(12,true,Collections.emptyList()).contains("paraguas"));
    }
    @Test public void municipios(){
        Municipios a=new Municipios("46250|València|Valencia|39.47|-0.37");
        Municipios b=new Municipios("03014|Alacant/Alicante|Alicante|38.34|-0.48");
        List<Municipios> lista=Arrays.asList(a,b);
        assertSame(a,Municipios.buscar(lista,"Valencia"));
        assertSame(b,Municipios.buscar(lista,"alicante"));
        assertSame(a,Municipios.buscar(lista,a.etiqueta));
        assertNull(Municipios.buscar(lista,""));
        assertNull(Municipios.buscar(Arrays.asList(a,a),"Valencia"));
    }
    @Test public void prediccion()throws Exception{
        org.kxml2.io.KXmlParser parser=new org.kxml2.io.KXmlParser();
        parser.setInput(new StringReader("<raiz><dia fecha='2026-12-16'><temperatura periodo='20'>6</temperatura>"+
                "<temperatura periodo='21'>-1</temperatura><prob_precipitacion periodo='1901'>65</prob_precipitacion>"+
                "<estado_cielo periodo='21' descripcion='Cubierto'/></dia>"+
                "<dia fecha='2026-12-17'><temperatura periodo='21'>15</temperatura></dia></raiz>"));
        AemetRepository p=AemetRepository.leer(parser,"2026-12-16 21");
        assertEquals(-1,p.temperatura,0);
        assertEquals(65,p.lluvia);
        assertEquals(6,p.max);
        assertEquals("Cubierto",p.cielo);
        assertNotEquals(AemetRepository.hora("35001",0),AemetRepository.hora("46250",0));
    }
}
