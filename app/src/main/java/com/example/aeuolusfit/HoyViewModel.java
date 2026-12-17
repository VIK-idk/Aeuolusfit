package com.example.aeuolusfit;

import android.app.Application;
import android.os.*;
import androidx.lifecycle.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class HoyViewModel extends AndroidViewModel {
    final List<Familiar> perfiles=new ArrayList<>();
    final List<Prenda> prendas=new ArrayList<>();
    final MutableLiveData<DocumentSnapshot> modulo=new MutableLiveData<>();
    final MutableLiveData<Long> cambios=new MutableLiveData<Long>(){
        @Override protected void onActive(){if(uid!=null)reloj.run();}
        @Override protected void onInactive(){main.removeCallbacks(reloj);}
    };
    final MutableLiveData<Integer> revisionPerfiles=new MutableLiveData<>();
    final MutableLiveData<Integer> revisionPrendas=new MutableLiveData<>();
    private int revision;
    private String ultimoPerfil;
    private boolean actualizarPerfiles,actualizarPrendas;
    final MutableLiveData<String> aviso=new MutableLiveData<>();
    final String uid=FirebaseAuth.getInstance().getUid();
    final FotoHoy fotoHoy=new FotoHoy(uid);
    private final FirebaseFirestore db=FirebaseFirestore.getInstance();
    private final List<ListenerRegistration> escuchas=new ArrayList<>();
    private final Handler main=new Handler(Looper.getMainLooper());
    private String activo,localidad;
    private Municipios municipio;
    private AemetRepository tiempo;
    private long consulta,fecha;
    private boolean ocupado,fin;
    private Double sensor;
    boolean errorPrendas,guardando;
    String ciudad="Elige tu municipio en Cuenta",fuente="",prevision="",consejo="";
    Familiar perfil;
    Double temperatura;
    private final Runnable reloj=new Runnable(){
        public void run(){ actualizar(); main.postDelayed(this,15000); }
    };

    public HoyViewModel(Application app){
        super(app);
        if(uid==null)return;
        CollectionReference config=DatosInicialesFirestore.config(uid);
        escuchas.add(config.document("perfiles").addSnapshotListener((d,e)->{
            actualizarPerfiles=true;
            perfiles.clear();
            if(d!=null)for(String id:DatosInicialesFirestore.ids(d)){
                Familiar f=new Familiar();
                f.setId(id);
                f.setNombre(Objects.toString(d.getString(id+".nombre"),"Perfil"));
                f.avatar=Objects.toString(d.getString(id+".avatar"),"");
                f.rotacion=!Boolean.FALSE.equals(d.getBoolean(id+".rotacion"));
                f.aprendizaje=!Boolean.FALSE.equals(d.getBoolean(id+".aprendizaje"));
                Double a=d.getDouble(id+".ajuste");
                f.ajuste=a==null?0:a;
                f.setSensacionTermica(String.format(Locale.getDefault(),"Ajuste %+.0f °C",f.ajuste));
                perfiles.add(f);
            }
            if(e!=null)aviso.setValue("No se pudieron leer los perfiles");
            actualizar();
        }));
        escuchas.add(config.document("estado_actual").addSnapshotListener((d,e)->{
            activo=d==null?null:d.getString("perfilActivo");
            actualizar();
        }));
        escuchas.add(db.collection("prendas").whereEqualTo("uidUsuario",uid).addSnapshotListener((s,e)->{
            actualizarPrendas=true;
            prendas.clear();
            errorPrendas=e!=null;
            if(s!=null)for(QueryDocumentSnapshot d:s){
                Prenda p=d.toObject(Prenda.class);
                p.setId(d.getId());
                prendas.add(p);
            }
            actualizar();
        }));
        escuchas.add(db.collection("dispositivos_iot").document("M001").addSnapshotListener(MetadataChanges.INCLUDE,(d,e)->{
            if(d!=null&&d.getMetadata().isFromCache())return;
            modulo.setValue(d);
            sensor=d==null?null:d.getDouble("temperatura");
            Long ms=d==null?null:d.getLong("climaMs");
            fecha=ms==null?0:ms;
            actualizar();
        }));
        escuchas.add(db.collection("usuarios").document(uid).addSnapshotListener((d,e)->{
            String lugar=d==null?"":Objects.toString(d.getString("municipioINE"),Objects.toString(d.getString("localidad"),""));
            if(lugar.equals(localidad))return;
            localidad=lugar;
            municipio=null; tiempo=null; consulta=0; ocupado=false;
            ciudad="Elige tu municipio en Cuenta";
            actualizar();
            Municipios.IO.execute(()->{
                Municipios m=Municipios.buscar(Municipios.cargar(app),lugar);
                main.post(()->{
                    if(!fin && lugar.equals(localidad) && m!=null){
                        municipio=m; ciudad=m.nombre; actualizar();
                    }
                });
            });
        }));
    }

    private void actualizar(){
        if(fin||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
        long ahora=System.currentTimeMillis();
        if(municipio!=null&&cambios.hasActiveObservers()){
            Municipios lugar=municipio;
            if(tiempo!=null&&!tiempo.hora.equals(AemetRepository.hora(lugar.codigo,ahora))){
                tiempo=null; consulta=0;
            }
            if(!ocupado && tiempo==null && ahora-consulta>=180000){
                ocupado=true; consulta=ahora;
                Municipios.IO.execute(()->{
                    AemetRepository resultado=null;
                    try{resultado=AemetRepository.consultar(lugar.codigo);}catch(Exception ignored){}
                    AemetRepository datos=resultado;
                    main.post(()->{
                        if(!fin&&lugar==municipio){
                            ocupado=false; tiempo=datos; actualizar();
                        }
                    });
                });
            }
        }
        boolean usar=Motor.usarSensor(sensor,fecha,ahora);
        temperatura=usar?sensor:tiempo==null?null:tiempo.temperatura;
        fuente=usar?"Sensor M001 · "+Lectura.estado(ahora,fecha):
                (temperatura==null?"Sin temperatura actual":"Previsión AEMET · "+tiempo.hora.substring(11)+" h")+
                (sensor==null?"":"\nSensor · "+Lectura.estado(ahora,fecha));
        prevision=tiempo==null?(ocupado?"Consultando AEMET…":municipio==null?"":"Previsión no disponible"):
                "AEMET · "+tiempo.cielo+(tiempo.min<=tiempo.max?"  "+tiempo.min+"° / "+tiempo.max+"°":"")+
                (tiempo.lluvia<0?"":"  ·  Lluvia "+tiempo.lluvia+" %");
        perfil=perfiles.isEmpty()?null:perfiles.get(0);
        for(Familiar f:perfiles)if(f.getId().equals(activo))perfil=f;
        for(Familiar f:perfiles)f.setSeleccionado(f==perfil);
        consejo=perfil==null?"Crea un perfil para recibir recomendaciones.":temperatura==null?
                "Necesitamos una lectura del sensor o una previsión de tu localidad.":
                Motor.sugerir(temperatura+perfil.ajuste,tiempo!=null&&tiempo.lluvia>=40,visibles());
        String actual=perfil==null?null:perfil.getId();
        fotoHoy.seleccionar(Objects.equals(actual,activo)?actual:null);
        boolean cambio=!Objects.equals(actual,ultimoPerfil);
        ultimoPerfil=actual;
        if(cambio||actualizarPerfiles)revisionPerfiles.setValue(++revision);
        if(cambio||actualizarPerfiles||actualizarPrendas)revisionPrendas.setValue(++revision);
        actualizarPerfiles=actualizarPrendas=false;
        cambios.setValue(ahora);
    }
    List<Prenda> visibles(){
        List<Prenda> lista=new ArrayList<>();
        for(Prenda p:prendas)if(Motor.visible(p,perfil==null?"":perfil.getId()))lista.add(p);
        return lista;
    }
    void seleccionar(Familiar f){
        CollectionReference c=DatosInicialesFirestore.config(uid);
        db.runTransaction(tx->{
            if(!tx.get(c.document("perfiles")).contains(f.getId()))throw new IllegalStateException();
            DatosInicialesFirestore.activar(tx,c.document("estado_actual"),f.getId());
            return null;
        }).addOnFailureListener(e->aviso.setValue("No se pudo cambiar de perfil"));
    }
    void votar(int voto){
        if(guardando||perfil==null||!perfil.aprendizaje)return;
        String id=perfil.getId();
        CollectionReference c=DatosInicialesFirestore.config(uid);
        DocumentReference ref=c.document("perfiles");
        guardando=true;
        db.runTransaction(tx->{
            DocumentSnapshot d=tx.get(ref);
            if(!id.equals(tx.get(c.document("estado_actual")).getString("perfilActivo"))
                    ||!d.contains(id)||Boolean.FALSE.equals(d.getBoolean(id+".aprendizaje")))throw new IllegalStateException();
            Double a=d.getDouble(id+".ajuste");
            double nuevo=Motor.aprender(a==null?0:a,voto);
            tx.update(ref,id+".ajuste",nuevo,id+".ultimoVoto",voto);
            return nuevo;
        }).addOnCompleteListener(t->{
            guardando=false;
            aviso.setValue(t.isSuccessful()?String.format(Locale.getDefault(),"Respuesta guardada · %+.0f °C",t.getResult()):
                    "No se guardó la respuesta. Revisa el perfil y la conexión.");
        });
    }
    @Override protected void onCleared(){
        fin=true;
        main.removeCallbacksAndMessages(null);
        for(ListenerRegistration r:escuchas)r.remove();
    }
}
