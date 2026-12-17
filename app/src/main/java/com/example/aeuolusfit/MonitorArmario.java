package com.example.aeuolusfit;

import android.app.*;
import android.content.*;
import android.os.*;
import androidx.core.app.NotificationCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

public class MonitorArmario extends Service {
    private static final String CANAL="monitor";
    private final Handler reloj=new Handler(Looper.getMainLooper());
    private ListenerRegistration registro;
    private FirebaseAuth.AuthStateListener sesion;
    private final Runnable finalizar=this::stopSelf;

    @Override public IBinder onBind(Intent intent){return null;}

    private Notification estado(String texto){
        PendingIntent parar=PendingIntent.getService(this,0,new Intent(this,MonitorArmario.class)
                .setAction("detener"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(this,CANAL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("AeolusFit · Monitor de 2 minutos")
                .setContentText(texto).setOngoing(true).setOnlyAlertOnce(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Detener",parar).build();
    }

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null || "detener".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(registro!=null)return START_NOT_STICKY;
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(new NotificationChannel(CANAL,"Monitor en directo",NotificationManager.IMPORTANCE_LOW));
        startForeground(29,estado("Consultando el módulo…"));
        reloj.postDelayed(finalizar,120000);
        String uid=FirebaseAuth.getInstance().getUid();
        sesion=auth->{if(uid==null || !uid.equals(auth.getUid()))stopSelf();};
        FirebaseAuth.getInstance().addAuthStateListener(sesion);
        registro=FirebaseFirestore.getInstance().document("dispositivos_iot/M001")
                .addSnapshotListener(MetadataChanges.INCLUDE,(doc,error)->{
                    if(error!=null || doc==null){stopSelf();return;}
                    if(doc.getMetadata().isFromCache())return;
                    Long fecha=doc.getLong("armarioMs");
                    Boolean puerta=doc.getBoolean("puertaAbierta");
                    String texto=fecha==null || puerta==null || !Lectura.reciente(System.currentTimeMillis(),fecha)
                            ? "Sin datos recientes de la puerta" : (puerta ? "Puerta abierta" : "Puerta cerrada")
                            +" · "+new java.text.SimpleDateFormat("HH:mm:ss",java.util.Locale.getDefault()).format(new java.util.Date(fecha));
                    nm.notify(29,estado(texto));
                });
        return START_NOT_STICKY;
    }

    @Override public void onDestroy(){
        reloj.removeCallbacks(finalizar);
        if(registro!=null)registro.remove();
        if(sesion!=null)FirebaseAuth.getInstance().removeAuthStateListener(sesion);
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
