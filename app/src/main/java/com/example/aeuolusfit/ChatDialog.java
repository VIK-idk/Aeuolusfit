package com.example.aeuolusfit;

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
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.common.util.concurrent.*;
import androidx.core.content.ContextCompat;

public class ChatDialog extends DialogFragment {
    private ListenerRegistration registro;
    private ListenableFuture<GenerateContentResponse> consulta;
    public ChatDialog(){super(R.layout.dialog_chat_ia);}
    @Override public void onStart(){
        super.onStart();
        requireDialog().getWindow().setBackgroundDrawableResource(android.R.color.transparent);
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
        ui.tvSubtituloChatIA.setText("Gemini · Ayuda con AeolusFit");
        String guia;
        try (java.io.InputStream archivo = getResources().openRawResource(R.raw.guia_asistente);
             java.io.BufferedReader lector = new java.io.BufferedReader(
                     new java.io.InputStreamReader(archivo, java.nio.charset.StandardCharsets.UTF_8))) {
            StringBuilder contenido = new StringBuilder();
            String linea;
            while ((linea = lector.readLine()) != null) contenido.append(linea).append('\n');
            guia = contenido.toString();
        } catch (java.io.IOException error) {
            ui.tvEstadoEscribiendo.setText("No se pudo cargar la guía de AeolusFit.");
            ui.tvEstadoEscribiendo.setVisibility(View.VISIBLE);
            ui.btnEnviarMensajeChat.setEnabled(false);
            return;
        }
        ui.btnCerrarChat.setOnClickListener(x->dismiss());
        List<MensajeChat> mensajes=new ArrayList<>();
        AdaptadorChat adapter=new AdaptadorChat(mensajes);
        ui.rvMensajesChat.setLayoutManager(new LinearLayoutManager(requireContext()));
        ui.rvMensajesChat.setAdapter(adapter);
        FirebaseFirestore db=FirebaseFirestore.getInstance();
        CollectionReference chat=db.collection("usuarios").document(uid).collection("familiares").document(id).collection("mensajesChat");
        ui.btnEnviarMensajeChat.setEnabled(false);
        registro=chat.orderBy("timestamp").limitToLast(20).addSnapshotListener((s,e)->{
            if(getView()!=v)return;
            if(consulta == null) ui.btnEnviarMensajeChat.setEnabled(true);
            if(s==null)return;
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
            List<MensajeChat> historial = new ArrayList<>(mensajes);
            long enviado = System.currentTimeMillis();
            chat.document().set(mensaje(texto, true, enviado)).addOnFailureListener(error -> {
                if (getView() == v) Toast.makeText(requireContext(), "No se pudo guardar tu mensaje.", Toast.LENGTH_SHORT).show();
            });
            ui.etMensajeChat.setText("");
            ui.btnEnviarMensajeChat.setEnabled(false);
            ui.tvEstadoEscribiendo.setText("Gemini está respondiendo…");
            ui.tvEstadoEscribiendo.setVisibility(View.VISIBLE);
            consulta = AsistenteRepository.responder(texto, vm.consejo, vm.prevision, guia, vm.perfil, historial);
            Futures.addCallback(consulta, new FutureCallback<GenerateContentResponse>() {
                @Override public void onSuccess(GenerateContentResponse respuesta) {
                    if (!vigente()) return;
                    String resultado = respuesta.getText();
                    if (resultado == null || resultado.isBlank()) {
                        mostrarError("Gemini no devolvió texto. Prueba a reformular la pregunta.");
                        return;
                    }
                    ui.tvEstadoEscribiendo.setVisibility(View.GONE);
                    long ahora = Math.max(enviado + 1, System.currentTimeMillis());
                    chat.document().set(mensaje(resultado.substring(0, Math.min(11000, resultado.length())), false, ahora)).addOnSuccessListener(ignorado -> {
                        if (vigente()) ui.btnEnviarMensajeChat.setEnabled(true);
                    }).addOnFailureListener(error -> {
                        if (vigente()) mostrarError("No se pudo guardar la conversación.");
                    });
                }

                @Override public void onFailure(Throwable error) {
                    if (!vigente()) return;
                    android.util.Log.w("AeolusGemini", error.getClass().getSimpleName());
                    mostrarError("Gemini no está disponible. Comprueba la conexión o vuelve a intentarlo.");
                }

                private boolean vigente() {
                    return getView() == v && vm.perfil != null && id.equals(vm.perfil.getId())
                            && uid.equals(FirebaseAuth.getInstance().getUid());
                }

                private void mostrarError(String mensaje) {
                    ui.btnEnviarMensajeChat.setEnabled(true);
                    ui.tvEstadoEscribiendo.setText(mensaje);
                    ui.tvEstadoEscribiendo.setVisibility(View.VISIBLE);
                }
            }, ContextCompat.getMainExecutor(requireContext()));
        });
    }
    private Map<String,Object> mensaje(String texto,boolean usuario,long ms){
        Map<String,Object> d=new HashMap<>();
        d.put("texto",texto);d.put("esUsuario",usuario);d.put("timestamp",ms);
        return d;
    }
    @Override public void onDestroyView() {
        if (registro != null) registro.remove();
        super.onDestroyView();
        if (consulta != null) consulta.cancel(true);
    }
}
