package com.example.aeuolusfit;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.fragment.app.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.example.aeuolusfit.databinding.*;
import java.util.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.text.SimpleDateFormat;

public class ChatDialog extends DialogFragment {
    private ListenerRegistration registro;
    public ChatDialog(){super(R.layout.dialog_chat_ia);}
    @Override public void onStart(){
        super.onStart();
        requireDialog().getWindow().setLayout(-1,-1);
        requireDialog().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    @Override public void onViewCreated(View v,Bundle saved){
        DialogChatIaBinding ui=DialogChatIaBinding.bind(v);
        HoyViewModel vm=new ViewModelProvider(requireActivity()).get(HoyViewModel.class);
        String id=requireArguments().getString("perfil"),uid=requireArguments().getString("uid");
        if(!uid.equals(FirebaseAuth.getInstance().getUid())){dismissAllowingStateLoss();return;}
        vm.cambios.observe(getViewLifecycleOwner(),t->{
            if(vm.perfil==null||!id.equals(vm.perfil.getId()))dismissAllowingStateLoss();
            else ui.tvTituloChatIA.setText("Para "+vm.perfil.getNombre());
        });
        ui.tvSubtituloChatIA.setText(BuildConfig.ASISTENTE_URL.isEmpty()?"Asistente local · Ropa y tiempo":"Asistente en línea · Ropa y tiempo");
        ui.btnCerrarChat.setOnClickListener(x->dismiss());
        List<MensajeChat> mensajes=new ArrayList<>();
        AdaptadorChat adapter=new AdaptadorChat(mensajes);
        ui.rvMensajesChat.setLayoutManager(new LinearLayoutManager(requireContext()));
        ui.rvMensajesChat.setAdapter(adapter);
        FirebaseFirestore db=FirebaseFirestore.getInstance();
        CollectionReference chat=db.collection("usuarios").document(uid).collection("familiares").document(id).collection("mensajesChat");
        registro=chat.orderBy("timestamp").limitToLast(20).addSnapshotListener((s,e)->{
            if(s==null||getView()!=v)return;
            mensajes.clear();
            SimpleDateFormat fmt=new SimpleDateFormat("HH:mm",Locale.getDefault());
            for(QueryDocumentSnapshot d:s){
                Long t=d.getLong("timestamp");
                mensajes.add(new MensajeChat(d.getString("texto"),Boolean.TRUE.equals(d.getBoolean("esUsuario")),t==null?"":fmt.format(new Date(t))));
            }
            adapter.notifyDataSetChanged();
            if(!mensajes.isEmpty())ui.rvMensajesChat.scrollToPosition(mensajes.size()-1);
        });
        ui.btnEnviarMensajeChat.setOnClickListener(x->{
            String texto=ui.etMensajeChat.getText().toString().trim();
            if(texto.isEmpty()||vm.perfil==null||!id.equals(vm.perfil.getId())||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
            if(texto.length()>1500){ui.etMensajeChat.setError("Máximo 1500 caracteres");return;}
            ui.etMensajeChat.setText("");
            String q=Municipios.normalizar(texto);
            String respuesta=q.contains("lluv")||q.contains("paraguas")||q.contains("tiempo")?
                    vm.ciudad+" · "+vm.prevision:q.contains("temperatura")||q.contains("grados")?
                    vm.fuente+(vm.temperatura==null?"":" · "+vm.temperatura+" °C · Ajuste "+vm.perfil.ajuste+" °C"):
                    q.contains("frio")?"Añade una capa ligera. Si sueles pasar frío, pulsa Frío en Hoy.":
                    q.contains("calor")?"Prueba tejidos transpirables. Puedes ajustar tu perfil con Calor en Hoy.":vm.consejo;
            ui.btnEnviarMensajeChat.setEnabled(false);
            ui.tvEstadoEscribiendo.setVisibility(View.VISIBLE);
            AsistenteRepository.responder(texto,vm.consejo,vm.prevision,respuesta,resultado->{
                if(getView()!=v||vm.perfil==null||!id.equals(vm.perfil.getId())||!uid.equals(FirebaseAuth.getInstance().getUid()))return;
                ui.btnEnviarMensajeChat.setEnabled(true);
                ui.tvEstadoEscribiendo.setVisibility(View.GONE);
                long ahora=System.currentTimeMillis();
                WriteBatch batch=db.batch();
                batch.set(chat.document(),mensaje(texto,true,ahora));
                batch.set(chat.document(),mensaje(resultado,false,ahora+1));
                batch.commit().addOnFailureListener(e->{
                    if(getView()==v)Toast.makeText(requireContext(),"No se pudo guardar el mensaje",Toast.LENGTH_SHORT).show();
                });
            });
        });
    }
    private Map<String,Object> mensaje(String texto,boolean usuario,long ms){
        Map<String,Object> d=new HashMap<>();
        d.put("texto",texto);d.put("esUsuario",usuario);d.put("timestamp",ms);
        return d;
    }
    @Override public void onDestroyView(){if(registro!=null)registro.remove();super.onDestroyView();}
}
