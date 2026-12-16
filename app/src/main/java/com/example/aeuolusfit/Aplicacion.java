package com.example.aeuolusfit;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class Aplicacion extends Application {
    static final int[] MODOS={-1,1,2};
    @Override public void onCreate(){
        super.onCreate();
        VerificacionFirebase.iniciar();
        AppCompatDelegate.setDefaultNightMode(MODOS[getSharedPreferences("aspecto",0).getInt("modo",0)]);
    }
}
