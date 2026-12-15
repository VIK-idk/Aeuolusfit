package com.example.aeuolusfit;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;

abstract class Formulario extends AppCompatActivity {
    LinearLayout panel;
    int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    void iniciar(String titulo) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xfffaf9f4);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24),dp(20),dp(24),dp(40));
        scroll.addView(panel);
        setContentView(scroll);
        TextView atras = texto("‹   Volver",16);
        atras.setMinHeight(dp(48));
        atras.setOnClickListener(v -> finish());
        texto(titulo,32).setTypeface(Typeface.SERIF);
    }
    TextView texto(String s,int tam) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(tam);
        t.setTextColor(tam>=20 ? 0xff293a29 : 0xff51654b);
        t.setPadding(0,dp(9),0,dp(9));
        panel.addView(t);
        return t;
    }
    EditText campo(String etiqueta,int tipo) {
        TextView label = texto(etiqueta,14);
        EditText e = new EditText(this);
        e.setId(View.generateViewId());
        label.setLabelFor(e.getId());
        e.setInputType(tipo);
        e.setSingleLine();
        e.setTextColor(0xff283828);
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Color.WHITE);
        fondo.setStroke(dp(1),0xffd0dac9);
        fondo.setCornerRadius(dp(14));
        e.setBackground(fondo);
        e.setPadding(dp(16),dp(14),dp(16),dp(14));
        panel.addView(e);
        return e;
    }
    MaterialButton boton(String titulo, View.OnClickListener evento) {
        MaterialButton b = new MaterialButton(this);
        b.setText(titulo);
        b.setAllCaps(false);
        b.setCornerRadius(dp(16));
        b.setMinHeight(dp(56));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff4f6342));
        b.setTextColor(Color.WHITE);
        b.setOnClickListener(evento);
        panel.addView(b);
        return b;
    }
    void aviso(String msg) { Toast.makeText(this,msg,Toast.LENGTH_LONG).show(); }
}
