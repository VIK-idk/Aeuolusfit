package com.example.aeuolusfit;

import android.app.*;
import android.content.*;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import com.google.firebase.messaging.*;
import java.util.*;

public class Avisos extends FirebaseMessagingService {
    static final String[] tipos={"puerta","desconexion","reconexion","lluvia","conjunto","humedad"};
    static final String[] nombres={"Puerta abierta","Dispositivo sin conexión","Conexión recuperada","Lluvia prevista","Conjunto diario","Humedad elevada"};
    static SharedPreferences prefs(Context c,String uid) {
        return c.getSharedPreferences("avisos_"+uid,MODE_PRIVATE);
    }
    static DocumentReference movil(Context c,String uid) {
        SharedPreferences p=prefs(c,uid);
        if (!p.contains("id")) p.edit().putString("id",UUID.randomUUID().toString()).apply();
        return FirebaseFirestore.getInstance().collection("usuarios").document(uid)
                .collection("moviles").document(p.getString("id",""));
    }
    static void registrar(Context c) {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> guardar(c,token));
    }
    private static void guardar(Context c,String token) {
        String uid=FirebaseAuth.getInstance().getUid();
        if (uid==null) return;
        Map<String,Object> datos=new HashMap<>();
        datos.put("token",token);
        for (String tipo:tipos) datos.put(tipo,prefs(c,uid).getBoolean(tipo,true));
        movil(c,uid).set(datos,SetOptions.merge()).addOnFailureListener(e ->
                android.util.Log.w("Avisos","Registro pendiente",e));
    }
    @Override public void onNewToken(String token) { guardar(this,token); }
    @Override public void onMessageReceived(RemoteMessage msg) {
        Map<String,String> data=msg.getData();
        String uid=FirebaseAuth.getInstance().getUid(),tipo=data.get("tipo");
        int i=Arrays.asList(tipos).indexOf(tipo);
        if (uid==null || !uid.equals(data.get("uid")) || i<0 || !prefs(this,uid).getBoolean(tipo,true)) return;
        if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm=getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(new NotificationChannel(
                "armario", "Armario y clima",NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent abrir=PendingIntent.getActivity(this,0,new Intent(this,LoginActivity.class),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(100+i,new NotificationCompat.Builder(this,"armario")
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(nombres[i])
                .setContentText(data.get("texto")).setStyle(new NotificationCompat.BigTextStyle().bigText(data.get("texto")))
                .setContentIntent(abrir).setAutoCancel(true).build());
    }
}
