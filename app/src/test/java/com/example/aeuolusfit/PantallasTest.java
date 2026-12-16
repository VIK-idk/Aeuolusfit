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
@Config(sdk=34)
public class PantallasTest {
    @Test @Config(qualifiers="w320dp-h568dp") public void estrecha(){comprobar(320,568);}
    @Test @Config(qualifiers="w360dp-h640dp-night") public void noche(){comprobar(360,640);}
    @Test @Config(qualifiers="w411dp-h891dp") public void normal(){comprobar(411,891);}
    @Test @Config(qualifiers="sw600dp-w600dp-h960dp") public void tablet(){comprobar(600,960);}
    @Test @Config(qualifiers="w640dp-h360dp-land") public void apaisada(){comprobar(640,360);}

    private void comprobar(int ancho,int alto){
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(R.style.Theme_Aeuolusfit);
        float densidad=a.getResources().getDisplayMetrics().density;
        int w=Math.round(ancho*densidad), h=Math.round(alto*densidad);
        int[] pantallas={R.layout.login,R.layout.register,R.layout.activity_onboarding,
                R.layout.activity_main,R.layout.fragment_hoy,R.layout.fragment_catalogo,
                R.layout.fragment_familia,R.layout.fragment_armario,R.layout.cuenta,
                R.layout.editar_perfil,R.layout.prenda,R.layout.dialog_chat_ia,
                R.layout.activity_conectar_dispositivo,R.layout.dialog_acerca_de};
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
            if(recurso==R.layout.login)assertTrue(v.findViewById(R.id.btnLogin).getHeight()>=48*densidad);
        }
        a.finish();
    }
}
