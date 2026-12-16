package com.example.aeuolusfit;

import android.content.*;
import android.hardware.*;
import androidx.core.content.ContextCompat;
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

public class ArmarioFragment extends Fragment implements SensorEventListener {
    private TextView entorno;
    private SensorManager sensores;
    private String luz="Sin sensor de luz", bateria="";
    private final BroadcastReceiver receptor=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            int nivel=i.getIntExtra("level",-1), escala=i.getIntExtra("scale",100);
            bateria=nivel<0 || escala<=0 ? "" : " · Batería "+(nivel*100/escala)+" %";
            entorno.setText("Móvil · "+luz+bateria);
        }
    };
    @Override public void onSensorChanged(SensorEvent event){
        luz=Math.round(event.values[0])+" lux";
        entorno.setText("Móvil · "+luz+bateria);
    }
    @Override public void onAccuracyChanged(Sensor sensor,int precision){}
    @Override public void onStart(){
        super.onStart();
        ContextCompat.registerReceiver(requireContext(),receptor,new IntentFilter(Intent.ACTION_BATTERY_CHANGED),ContextCompat.RECEIVER_NOT_EXPORTED);
        Sensor sensor=sensores.getDefaultSensor(Sensor.TYPE_LIGHT);
        if(sensor!=null)sensores.registerListener(this,sensor,SensorManager.SENSOR_DELAY_NORMAL);
    }
    @Override public void onStop(){
        sensores.unregisterListener(this);
        requireContext().unregisterReceiver(receptor);
        super.onStop();
    }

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
        view.findViewById(R.id.abrirCatalogo).setOnClickListener(v->((androidx.viewpager2.widget.ViewPager2)requireActivity().findViewById(R.id.viewpager)).setCurrentItem(1));
        entorno=view.findViewById(R.id.entornoMovil);
        sensores=requireContext().getSystemService(SensorManager.class);
        view.findViewById(R.id.monitorPuerta).setOnClickListener(v->{
            if(sinAcceso || !Lectura.reciente(System.currentTimeMillis(),armario)){
                android.widget.Toast.makeText(requireContext(),"Se necesita una lectura reciente de la puerta.",android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            if(!androidx.core.app.NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()){
                android.widget.Toast.makeText(requireContext(),"Activa las notificaciones desde Cuenta y ajustes.",android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            ContextCompat.startForegroundService(requireContext(),new Intent(requireContext(),MonitorArmario.class));
        });
        escucharSensoresArmario();

        return view;
    }

    private TextView resumen,subtitulo;
    private long clima,armario;
    private boolean sinAcceso;
    private com.google.firebase.firestore.ListenerRegistration registro;
    private final android.os.Handler reloj=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable actualizar=new Runnable(){
        public void run(){
            long ahora=System.currentTimeMillis();
            int recientes=(Lectura.reciente(ahora,clima)?1:0)+(Lectura.reciente(ahora,armario)?1:0);
            resumen.setText(recientes+" de 2 al día");
            subtitulo.setText("Clima · "+Lectura.estado(ahora,clima)+"\nPuerta · "+Lectura.estado(ahora,armario));
            subtitulo.setTextColor(recientes==2 ? requireContext().getColor(R.color.leaf) : requireContext().getColor(R.color.warning));
            if(sinAcceso){
                resumen.setText("Sin vincular");
                subtitulo.setText("Esta cuenta no tiene acceso al módulo M001.");
            }
            reloj.postDelayed(this,10000);
        }
    };
    @Override public void onResume(){ super.onResume(); actualizar.run(); }
    @Override public void onPause(){ reloj.removeCallbacks(actualizar); super.onPause(); }
    @Override public void onDestroyView(){ registro.remove(); super.onDestroyView(); }

    private void escucharSensoresArmario() {
        registro=db.collection("dispositivos_iot").document("M001").addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE,(doc,e)->{
            if (getView()==null) return;
            sinAcceso=e!=null;
            if(doc==null){
                clima=armario=0;
                tvTempModuloArmario.setText("— °C");
                tvHumModuloArmario.setText("— %");
                tvEstadoPuerta.setText("Sin datos");
                reloj.removeCallbacks(actualizar);
                if(isResumed())actualizar.run();
                return;
            }
            if(doc.getMetadata().isFromCache())return;
            Double t=doc.getDouble("temperatura"), h=doc.getDouble("humedad");
            Long c=doc.getLong("climaMs"),a=doc.getLong("armarioMs");
            clima=c==null ? 0:c;
            armario=a==null ? 0:a;
            tvTempModuloArmario.setText(t==null ? "— °C" : Math.round(t)+" °C");
            tvHumModuloArmario.setText(h==null ? "— %" : Math.round(h)+" %");
            Boolean abierta=doc.getBoolean("puertaAbierta");
            String estado=abierta==null ? "Sin lecturas" : abierta ? "Abierta" : "Cerrada";
            tvEstadoPuerta.setText(estado+(Boolean.TRUE.equals(doc.getBoolean("presencia")) ? " · Presencia" : ""));
            tvEstadoPuerta.setTextColor(Boolean.TRUE.equals(abierta) ? requireContext().getColor(R.color.warning) : requireContext().getColor(R.color.leaf));
            reloj.removeCallbacks(actualizar);
            if (isResumed()) actualizar.run();
        });
    }
}
