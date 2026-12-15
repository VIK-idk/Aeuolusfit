package com.example.aeuolusfit;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.FirebaseFirestore;

public class ArmarioFragment extends Fragment {

    // Vistas de la Interfaz
    private TextView tvEstadoPuerta, tvTempModuloArmario, tvHumModuloArmario;
    private MaterialCardView cardDispositivoArmario, cardDispositivoModulo;
    private MaterialButton btnIrConectarDispositivo;

    private FirebaseFirestore db;

    public ArmarioFragment() {
        // Constructor público vacío requerido
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_armario, container, false);

        // 1. Inicializar Base de Datos
        db = FirebaseFirestore.getInstance();

        // 2. Vincular elementos visuales (findViewById)
        tvEstadoPuerta = view.findViewById(R.id.tvEstadoPuerta);
        tvTempModuloArmario = view.findViewById(R.id.tvTempModuloArmario);
        tvHumModuloArmario = view.findViewById(R.id.tvHumModuloArmario);
        cardDispositivoArmario = view.findViewById(R.id.cardDispositivoArmario);
        cardDispositivoModulo = view.findViewById(R.id.cardDispositivoModulo);
        btnIrConectarDispositivo = view.findViewById(R.id.btnIrConectarDispositivo);

        // 3. Configurar clic para conectar dispositivos
        View.OnClickListener abrirAsistente = v -> {
            Intent intent = new Intent(getContext(), ConectarDispositivoActivity.class);
            startActivity(intent);
        };

        if (btnIrConectarDispositivo != null) btnIrConectarDispositivo.setOnClickListener(abrirAsistente);
        if (cardDispositivoArmario != null) cardDispositivoArmario.setOnClickListener(abrirAsistente);
        if (cardDispositivoModulo != null) cardDispositivoModulo.setOnClickListener(abrirAsistente);

        // 4. Iniciar escucha en tiempo real
        subtitulo=view.findViewById(R.id.tvSubtituloArmario);
        resumen=view.findViewById(R.id.tvResumenDispositivos);
        escucharSensoresArmario();

        return view;
    }

    private TextView resumen,subtitulo;
    private long clima,armario;
    private com.google.firebase.firestore.ListenerRegistration registro;
    private final android.os.Handler reloj=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable actualizar=new Runnable(){
        public void run(){
            long ahora=System.currentTimeMillis();
            int recientes=(Lectura.reciente(ahora,clima)?1:0)+(Lectura.reciente(ahora,armario)?1:0);
            resumen.setText(recientes+" de 2 al día");
            subtitulo.setText("Clima · "+Lectura.estado(ahora,clima)+"\nPuerta · "+Lectura.estado(ahora,armario));
            subtitulo.setTextColor(recientes==2 ? 0xff416342 : 0xff94461b);
            reloj.postDelayed(this,10000);
        }
    };
    @Override public void onResume(){ super.onResume(); actualizar.run(); }
    @Override public void onPause(){ reloj.removeCallbacks(actualizar); super.onPause(); }
    @Override public void onDestroyView(){ registro.remove(); super.onDestroyView(); }

    private void escucharSensoresArmario() {
        registro=db.collection("dispositivos_iot").document("M001").addSnapshotListener((doc,e)->{
            if (doc==null || getView()==null) return;
            Double t=doc.getDouble("temperatura"), h=doc.getDouble("humedad");
            Long c=doc.getLong("climaMs"),a=doc.getLong("armarioMs");
            clima=c==null ? 0:c;
            armario=a==null ? 0:a;
            tvTempModuloArmario.setText(t==null ? "— °C" : Math.round(t)+" °C");
            tvHumModuloArmario.setText(h==null ? "— %" : Math.round(h)+" %");
            Boolean abierta=doc.getBoolean("puertaAbierta");
            String estado=abierta==null ? "Sin lecturas" : abierta ? "Abierta" : "Cerrada";
            tvEstadoPuerta.setText(estado+(Boolean.TRUE.equals(doc.getBoolean("presencia")) ? " · Presencia" : ""));
            tvEstadoPuerta.setTextColor(Boolean.TRUE.equals(abierta) ? 0xff94461b : 0xff416342);
            reloj.removeCallbacks(actualizar);
            if (isResumed()) actualizar.run();
        });
    }
}
