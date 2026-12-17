package com.example.aeuolusfit;

import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

final class VerificacionFirebase {
    static void iniciar() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
        FirebaseAppCheck.getInstance().getAppCheckToken(false);
    }
}
