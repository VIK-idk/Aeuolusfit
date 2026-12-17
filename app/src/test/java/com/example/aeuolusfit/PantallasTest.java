package com.example.aeuolusfit;

import android.app.Activity;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, application=android.app.Application.class)
public class PantallasTest {
    @Test @Config(qualifiers="w320dp-h568dp") public void estrecha(){comprobar(320,568);}
    @Test @Config(qualifiers="w360dp-h640dp-night") public void noche(){comprobar(360,640);}
    @Test @Config(qualifiers="w411dp-h891dp") public void normal(){comprobar(411,891);}
    @Test @Config(qualifiers="sw600dp-w600dp-h960dp") public void tablet(){comprobar(600,960);}
    @Test @Config(qualifiers="w640dp-h360dp-land") public void apaisada(){comprobar(640,360);}

    @Test @Config(qualifiers="w360dp-h640dp-night")
    public void negroRealYPrendasSinFoto(){
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(R.style.Theme_Aeuolusfit);
        assertEquals(android.graphics.Color.BLACK,a.getColor(R.color.paper));
        FrameLayout contenedor=new FrameLayout(a);
        View editar=a.getLayoutInflater().inflate(R.layout.prenda,contenedor,false);
        assertNull(((ImageView)editar.findViewById(R.id.foto)).getDrawable());
        assertEquals(View.VISIBLE,editar.findViewById(R.id.sinFoto).getVisibility());
        View ficha=a.getLayoutInflater().inflate(R.layout.elemento_prenda,contenedor,false);
        AdaptadorPrendas.ViewHolder holder=new AdaptadorPrendas.ViewHolder(ficha);
        holder.foto.setImageResource(R.drawable.coleccion);
        holder.personaliza(new Prenda());
        assertNull(holder.foto.getDrawable());
        assertEquals(View.VISIBLE,ficha.findViewById(R.id.sinFoto).getVisibility());
        a.finish();
    }

    @Test public void guiaDeCaptura(){
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(R.style.Theme_Aeuolusfit);
        View hoy=a.getLayoutInflater().inflate(R.layout.fragment_hoy,new FrameLayout(a),false);
        assertNotNull(hoy.findViewById(R.id.pistaCamara));
        assertEquals(View.GONE,hoy.findViewById(R.id.confirmarFoto).getVisibility());
        assertTrue(a.getString(R.string.foto_instruccion).contains("pulsa C"));
        assertTrue(a.getString(R.string.foto_cuenta).contains("3, 2, 1"));
        assertTrue(a.getString(R.string.foto_cuenta).contains("pulsa A"));
        assertTrue(a.getString(R.string.foto_manual).contains("BOOT"));
        a.finish();
    }

    private void comprobar(int ancho,int alto){
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(R.style.Theme_Aeuolusfit);
        float densidad=a.getResources().getDisplayMetrics().density;
        int w=Math.round(ancho*densidad), h=Math.round(alto*densidad);
        int[] pantallas={R.layout.login,R.layout.register,R.layout.activity_onboarding,
                R.layout.activity_main,R.layout.fragment_hoy,R.layout.fragment_catalogo,
                R.layout.fragment_familia,R.layout.fragment_armario,R.layout.cuenta,
                R.layout.editar_perfil,R.layout.prenda,R.layout.dialog_chat_ia,
                R.layout.activity_conectar_dispositivo,R.layout.dialog_acerca_de,R.layout.guia_foto};
        for(int recurso:pantallas){
            View v=LayoutInflater.from(a).inflate(recurso,new FrameLayout(a),false);
            int altoVista=recurso==R.layout.fragment_catalogo||recurso==R.layout.fragment_familia?
                    h-Math.round(144*densidad):h;
            v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(altoVista,View.MeasureSpec.EXACTLY));
            v.layout(0,0,w,altoVista);
            assertEquals(w,v.getWidth());
            if(recurso==R.layout.fragment_catalogo)assertTrue("Sin espacio para las prendas",v.findViewById(R.id.lista).getHeight()>0);
            if(recurso==R.layout.fragment_familia)assertTrue("Sin espacio para perfiles",v.findViewById(R.id.rvListaFamilia).getHeight()>0);
            if(recurso==R.layout.prenda){
                View camara=v.findViewById(R.id.camara),galeria=v.findViewById(R.id.galeria);
                assertTrue("Separación entre botones",galeria.getLeft()-camara.getRight()>=8*densidad);
                assertTrue("Área táctil",camara.getHeight()>=48*densidad);
            }
            if(recurso==R.layout.login)assertTrue(v.findViewById(R.id.btnLogin).getHeight()>=48*densidad);
        }
        a.finish();
    }
}
