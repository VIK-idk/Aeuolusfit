package com.example.aeuolusfit;

import android.graphics.*;
import android.os.*;
import androidx.lifecycle.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

final class FotoHoy extends LiveData<FotoHoy.Estado> {
    static final class Estado {
        final String id;
        final long fecha;
        final boolean confirmada;
        final Bitmap foto;
        final int mensaje;
        Estado(int mensaje){this(null,0,false,null,mensaje);}
        Estado(String id,long fecha,boolean confirmada,Bitmap foto,int mensaje){
            this.id=id;this.fecha=fecha;this.confirmada=confirmada;this.foto=foto;this.mensaje=mensaje;
        }
    }
    private final String uid;
    private final Handler main=new Handler(Looper.getMainLooper());
    private String perfil;
    private int turno;
    private ListenerRegistration registro;
    private DocumentReference ref;
    FotoHoy(String uid){this.uid=uid;}
    static boolean deHoy(long fecha,long ahora){
        if(fecha<=0||fecha>ahora+30000||ahora-fecha>=86400000L)return false;
        Calendar a=Calendar.getInstance(),b=Calendar.getInstance();
        a.setTimeInMillis(fecha);b.setTimeInMillis(ahora);
        return a.get(Calendar.YEAR)==b.get(Calendar.YEAR)&&a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR);
    }
    void seleccionar(String id){
        if(Objects.equals(id,perfil))return;
        perfil=id;
        if(hasActiveObservers())escuchar();
    }
    void reintentar(){if(hasActiveObservers())escuchar();}
    @Override protected void onActive(){escuchar();}
    @Override protected void onInactive(){cerrar();}
    private void cerrar(){
        turno++;
        main.removeCallbacksAndMessages(null);
        if(registro!=null)registro.remove();
        registro=null;
        ref=null;
        setValue(null);
    }
    private void escuchar(){
        cerrar();
        if(perfil==null){setValue(new Estado(R.string.foto_falta_perfil));return;}
        if(uid==null||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
        DocumentReference actual=FirebaseFirestore.getInstance().collection("usuarios").document(uid)
                .collection("familiares").document(perfil);
        ref=actual;
        registro=actual.addSnapshotListener(MetadataChanges.INCLUDE,(d,error)->{
            if(ref!=actual||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
            int n=++turno;
            main.removeCallbacksAndMessages(null);
            if(d==null){setValue(new Estado(R.string.foto_error));return;}
            if(d.getMetadata().isFromCache()){
                main.postDelayed(()->{
                    if(turno==n)setValue(new Estado(R.string.foto_error));
                },1800);
                return;
            }
            Long fecha=d.getLong("fotoMs");
            String id=d.getString("fotoId");
            Blob bytes=d.getBlob("fotoHoy");
            if(fecha==null||id==null||bytes==null||!deHoy(fecha,System.currentTimeMillis())){
                setValue(new Estado(R.string.foto_vacia));return;
            }
            boolean ok=Boolean.TRUE.equals(d.getBoolean("fotoRevisada"));
            setValue(null);
            FormularioFoto.FOTOS.execute(()->{
                byte[] datos=bytes.toBytes();
                BitmapFactory.Options op=new BitmapFactory.Options();
                op.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(datos,0,datos.length,op);
                Bitmap bmp=op.outWidth>0&&op.outWidth<=1280&&op.outHeight>0&&op.outHeight<=1280?
                        BitmapFactory.decodeByteArray(datos,0,datos.length):null;
                main.post(()->{
                    if(turno!=n||ref!=actual||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
                    if(bmp==null){setValue(new Estado(R.string.foto_error));return;}
                    setValue(new Estado(id,fecha,ok,bmp,0));
                    revisarDia(n,fecha);
                });
            });
        });
    }
    private void revisarDia(int n,long fecha){
        if(n!=turno)return;
        if(!deHoy(fecha,System.currentTimeMillis()))setValue(new Estado(R.string.foto_vacia));
        else main.postDelayed(()->revisarDia(n,fecha),15000);
    }
    static Map<String,Object> borrar(){
        Map<String,Object> cambios=new HashMap<>();
        for(String k:new String[]{"fotoId","fotoHoy","fotoMs","fotoCaducaMs","fotoRevisada"})cambios.put(k,FieldValue.delete());
        return cambios;
    }
    void cambiar(Estado vista,boolean eliminar,MutableLiveData<String> aviso){
        DocumentReference actual=ref;
        if(vista!=getValue()||actual==null||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
        FirebaseFirestore.getInstance().runTransaction(tx->{
            DocumentSnapshot d=tx.get(actual);
            DocumentReference config=DatosInicialesFirestore.config(uid).document("estado_actual");
            if(!actual.getId().equals(tx.get(config).getString("perfilActivo")))throw new IllegalStateException();
            if(!vista.id.equals(d.getString("fotoId"))||!deHoy(vista.fecha,System.currentTimeMillis()))
                throw new IllegalStateException();
            if(eliminar)tx.update(actual,borrar());
            else tx.update(actual,"fotoRevisada",true);
            return null;
        }).addOnFailureListener(e->aviso.setValue("No se guardó el cambio. Revisa la foto actual y la conexión."));
    }
}
