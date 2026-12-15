package com.example.aeuolusfit;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HoyFragment extends Fragment implements Aplicacion.OnClimaChangeListener {

    private RecyclerView rvPerfilesHoy;
    private AdaptadorPerfilesChip adaptadorPerfiles;
    private final List<Familiar> listaPerfiles = new ArrayList<>();
    private final List<Prenda> listaPrendas = new ArrayList<>();

    private TextView tvSaludo, tvUbicacionClima, tvTemperaturaHoy, tvHumedadHoy, tvEstadoClima;
    private TextView tvMaxMinHoy, tvPronosticoTarde, tvAlertaTexto;
    private TextView tvParaUsuario, tvTituloConjunto, tvDescripcionConjunto;
    private TextView tvContadorPrendas, tvEstadoSensores;
    private ExtendedFloatingActionButton fabFeedbackIA;

    private final List<MensajeChat> mensajesConversacion = new ArrayList<>();
    private AdaptadorChat adaptadorChat;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private Aplicacion appGlobal;

    private Familiar familiarSeleccionado = null;
    private String ultimaConsulta;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_hoy, container, false);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        appGlobal = (Aplicacion) requireActivity().getApplication();
        appGlobal.liberarLecturas();
        hayClima=false; vigente=false; climaMs=0; armarioMs=0; puerta="Armario";

        tvSaludo = v.findViewById(R.id.tvSaludo);
        tvUbicacionClima = v.findViewById(R.id.tvUbicacionClima);
        tvTemperaturaHoy = v.findViewById(R.id.tvTemperaturaHoy);
        tvHumedadHoy = v.findViewById(R.id.tvHumedadHoy);
        tvEstadoClima = v.findViewById(R.id.tvEstadoClima);
        tvMaxMinHoy = v.findViewById(R.id.tvMaxMinHoy);
        tvPronosticoTarde = v.findViewById(R.id.tvPronosticoTarde);
        tvAlertaTexto = v.findViewById(R.id.tvAlertaTexto);
        tvParaUsuario = v.findViewById(R.id.tvParaUsuario);
        tvTituloConjunto = v.findViewById(R.id.tvTituloConjunto);
        tvDescripcionConjunto = v.findViewById(R.id.tvDescripcionConjunto);
        tvContadorPrendas = v.findViewById(R.id.tvContadorPrendas);
        tvContadorPrendas.setOnClickListener(x->startActivity(new Intent(requireContext(),CatalogoActivity.class)));
        tvEstadoSensores = v.findViewById(R.id.tvEstadoSensores);
        rvPerfilesHoy = v.findViewById(R.id.rvPerfilesHoy);
        fabFeedbackIA = v.findViewById(R.id.fabFeedbackIA);

        configurarSaludoYHora();
        configurarRecyclerViewPerfiles();
        cargarPerfilesTermicosOficiales();
        escucharPrendasReales();
        escucharModuloIoTFibestore();

        onClimaActualizado();

        ImageView btnCompartir = v.findViewById(R.id.btnCompartirConjunto);
        btnCompartir.setOnClickListener(view -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, "AeolusFit: " + tvTituloConjunto.getText() + " (" + tvTemperaturaHoy.getText() + ")");
            startActivity(Intent.createChooser(i, "Compartir conjunto"));
        });

        MaterialCardView cardAlerta = v.findViewById(R.id.cardAlertaLluvia);
        cardAlerta.setOnClickListener(view -> new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Previsión de lluvia").setMessage(tvAlertaTexto.getText())
                .setPositiveButton("Cerrar",null).show());

        MaterialButton btnVerConjunto = v.findViewById(R.id.btnVerConjunto);
        btnVerConjunto.setOnClickListener(view -> {
            if (familiarSeleccionado==null) {
                ((ViewPager2)requireActivity().findViewById(R.id.viewpager)).setCurrentItem(1,true);
                return;
            }
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle(tvTituloConjunto.getText()).setMessage(tvDescripcionConjunto.getText()+"\n\n"+
                            familiarSeleccionado.getSensacionTermica()+"\n"+tvEstadoSensores.getText())
                    .setPositiveButton("Cerrar",null).show();
        });

        fabFeedbackIA.setOnClickListener(view -> mostrarDialogoFeedback());

        return v;
    }

    private void mostrarDialogoFeedback() {
        if (familiarSeleccionado == null) return;
        if (!vigente) {
            Toast.makeText(requireContext(),"Espera una lectura reciente para consultar el conjunto.",Toast.LENGTH_SHORT).show();
            return;
        }

        Dialog dialog = new Dialog(requireContext());
        dialog.setContentView(R.layout.dialog_chat_ia);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, (int) (getResources().getDisplayMetrics().heightPixels * 0.85));
        }

        TextView tvTitulo = dialog.findViewById(R.id.tvTituloChatIA);
        TextView tvSubtitulo = dialog.findViewById(R.id.tvSubtituloChatIA);
        RecyclerView rvChat = dialog.findViewById(R.id.rvMensajesChat);
        EditText etInput = dialog.findViewById(R.id.etMensajeChat);
        View btnEnviar = dialog.findViewById(R.id.btnEnviarMensajeChat);
        TextView tvPensando = dialog.findViewById(R.id.tvEstadoEscribiendo);

        tvTitulo.setText("Hablando con " + familiarSeleccionado.getNombre());
        tvSubtitulo.setText("T: " + tvTemperaturaHoy.getText() + " · " + familiarSeleccionado.getSensacionTermica());

        mensajesConversacion.clear();
        rvChat.setLayoutManager(new LinearLayoutManager(getContext()));
        adaptadorChat = new AdaptadorChat(mensajesConversacion);
        rvChat.setAdapter(adaptadorChat);

        if (currentUser != null) {
            db.collection("usuarios").document(currentUser.getUid())
                    .collection("familiares").document(familiarSeleccionado.getId())
                    .collection("mensajesChat")
                    .orderBy("timestamp", Query.Direction.ASCENDING)
                    .limitToLast(20)
                    .get()
                    .addOnSuccessListener(snapshots -> {
                        if (snapshots != null && !snapshots.isEmpty()) {
                            mensajesConversacion.clear();
                            for (QueryDocumentSnapshot doc : snapshots) {
                                String txt = doc.getString("texto");
                                Boolean esUsr = doc.getBoolean("esUsuario");
                                Long ts = doc.getLong("timestamp");
                                String hora = ts != null ? new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(ts)) : "";
                                mensajesConversacion.add(new MensajeChat(txt, Boolean.TRUE.equals(esUsr), hora));
                            }
                            adaptadorChat.notifyDataSetChanged();
                            rvChat.scrollToPosition(mensajesConversacion.size() - 1);
                        } else {
                            String hora = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                            mensajesConversacion.add(new MensajeChat(
                                    "¡Hola " + familiarSeleccionado.getNombre() + "! Hoy tenemos " + tvTemperaturaHoy.getText() + ". ¿Tienes alguna duda sobre el tiempo o cómo te sentiste con la ropa?",
                                    false,
                                    hora
                            ));
                            adaptadorChat.notifyDataSetChanged();
                        }
                    });
        }

        dialog.findViewById(R.id.btnCerrarChat).setOnClickListener(x -> dialog.dismiss());

        btnEnviar.setOnClickListener(v -> {
            if (!Lectura.reciente(System.currentTimeMillis(),climaMs)) {
                dialog.dismiss();
                return;
            }
            String texto = etInput.getText().toString().trim();
            if (texto.isEmpty()) return;

            String hora = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            mensajesConversacion.add(new MensajeChat(texto, true, hora));
            adaptadorChat.notifyItemInserted(mensajesConversacion.size() - 1);
            rvChat.scrollToPosition(mensajesConversacion.size() - 1);

            etInput.setText("");
            tvPensando.setVisibility(View.VISIBLE);
            btnEnviar.setEnabled(false);

            RecomendadorHibridoIA.guardarMensajeEnFirestore(familiarSeleccionado.getId(), texto, true);

            RecomendadorHibridoIA.conversarConIA(familiarSeleccionado, texto, appGlobal, mensajesConversacion, respuestaIA -> {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        tvPensando.setVisibility(View.GONE);
                        btnEnviar.setEnabled(true);
                        String horaIA = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                        mensajesConversacion.add(new MensajeChat(respuestaIA, false, horaIA));
                        adaptadorChat.notifyItemInserted(mensajesConversacion.size() - 1);
                        rvChat.smoothScrollToPosition(mensajesConversacion.size() - 1);
                    });
                }
            });
        });

        dialog.show();
    }

    @Override
    public void onResume() {
        super.onResume();
        appGlobal.registrarListener(this);
        actualizar.run();
        onClimaActualizado();
    }

    @Override
    public void onPause() {
        super.onPause();
        appGlobal.desregistrarListener(this);
        reloj.removeCallbacks(actualizar);
    }

    @Override
    public void onClimaActualizado() {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (getView()==null) return;
            Double temp = appGlobal.getTemperaturaActual();
            Double hum = appGlobal.getHumedadActual();

            if (temp != null) {
                tvTemperaturaHoy.setText(Math.round(temp) + " °C");
            } else {
                tvTemperaturaHoy.setText("— °C");
            }

            if (hum != null) {
                tvHumedadHoy.setText("💧 Humedad: " + Math.round(hum) + " %");
            } else {
                tvHumedadHoy.setText("💧 Humedad: — %");
            }

            pintarEstado();
            tvEstadoClima.setText(appGlobal.getEstadoCielo());

            if (appGlobal.getMaxTemp() != 0 || appGlobal.getMinTemp() != 0) {
                tvMaxMinHoy.setText("Máx. " + appGlobal.getMaxTemp() + "° · Mín. " + appGlobal.getMinTemp() + "°");
            }
            tvPronosticoTarde.setText("🌧️ Tarde · " + appGlobal.getProbLluviaTarde() + " %");
            tvAlertaTexto.setText(appGlobal.getConsejoLluvia());

            if (familiarSeleccionado != null) {
                solicitarRecomendacion(familiarSeleccionado);
            }
        });
    }

    private long climaMs, armarioMs;
    private String puerta = "Armario";
    private boolean hayClima, vigente;
    private int peticion;
    private final List<com.google.firebase.firestore.ListenerRegistration> registros = new ArrayList<>();
    private final android.os.Handler reloj = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable actualizar = new Runnable() {
        public void run() {
            pintarEstado();
            reloj.postDelayed(this,10000);
        }
    };

    private void pintarEstado() {
        long ahora=System.currentTimeMillis();
        boolean anterior=vigente;
        vigente=hayClima && Lectura.reciente(ahora,climaMs);
        String clima=hayClima ? Lectura.estado(ahora,climaMs) : "Sin lecturas";
        tvEstadoSensores.setText("Clima · "+clima+"\n"+puerta+" · "+Lectura.estado(ahora,armarioMs));
        tvEstadoSensores.setTextColor(vigente && Lectura.reciente(ahora,armarioMs) ? 0xff416342 : 0xff94461b);
        tvUbicacionClima.setText(hayClima ? "M001 · "+clima : "Previsión exterior");
        if (anterior!=vigente && familiarSeleccionado!=null) solicitarRecomendacion(familiarSeleccionado);
    }

    private void escucharModuloIoTFibestore() {
        if (currentUser==null) return;
        registros.add(db.collection("dispositivos_iot").document("M001")
                .addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE,(doc,e)-> {
                    if (getView()==null) return;
                    if (e!=null || doc==null || !doc.exists()) {
                        appGlobal.liberarLecturas();
                        hayClima=false; climaMs=0; armarioMs=0;
                        puerta="Sin dispositivo vinculado";
                        onClimaActualizado();
                        return;
                    }
                    if (doc.getMetadata().isFromCache()) return;
                    Double temp=doc.getDouble("temperatura"), hum=doc.getDouble("humedad");
                    Long c=doc.getLong("climaMs"), a=doc.getLong("armarioMs");
                    armarioMs=a==null ? 0 : a;
                    puerta=doc.getBoolean("puertaAbierta")==null ? "Armario" :
                            Boolean.TRUE.equals(doc.getBoolean("puertaAbierta")) ? "Puerta abierta" : "Puerta cerrada";
                    if (Boolean.TRUE.equals(doc.getBoolean("presencia"))) puerta+=" · Presencia";
                    boolean cambio=!hayClima || !java.util.Objects.equals(temp,appGlobal.getTemperaturaActual())
                            || !java.util.Objects.equals(hum,appGlobal.getHumedadActual());
                    hayClima=temp!=null && hum!=null;
                    climaMs=c==null ? 0 : c;
                    if (hayClima && cambio) appGlobal.actualizarDesdeHardware(temp,hum);
                    pintarEstado();
                }));
    }

    @Override public void onDestroyView() {
        for (var reg : registros) reg.remove();
        registros.clear();
        reloj.removeCallbacks(actualizar);
        peticion++;
        ultimaConsulta=null;
        super.onDestroyView();
    }

    private void configurarSaludoYHora() {
        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hora >= 6 && hora < 14) tvSaludo.setText("¡Buenos días!");
        else if (hora >= 14 && hora < 21) tvSaludo.setText("¡Buenas tardes!");
        else tvSaludo.setText("¡Buenas noches!");

        tvEstadoSensores.setText("Esperando lecturas…");
    }

    private void configurarRecyclerViewPerfiles() {
        rvPerfilesHoy.setHasFixedSize(true);
        rvPerfilesHoy.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        adaptadorPerfiles = new AdaptadorPerfilesChip(listaPerfiles);

        adaptadorPerfiles.setOnPerfilClickListener((familiar, posicion) -> {
            seleccionarPerfilActivo(familiar, true);
        });

        rvPerfilesHoy.setAdapter(adaptadorPerfiles);
    }

    private void seleccionarPerfilActivo(Familiar familiar, boolean origenApp) {
        familiarSeleccionado = familiar;
        activo = familiar.getId();
        tvParaUsuario.setText("• Para " + familiar.getNombre());
        fabFeedbackIA.setText("¿Cómo se sintió " + familiar.getNombre() + "?");

        for (Familiar f : listaPerfiles) {
            f.setSeleccionado(f.getId().equals(familiar.getId()));
        }
        adaptadorPerfiles.notifyDataSetChanged();

        if (origenApp && currentUser != null) {
            Map<String, Object> update = new HashMap<>();
            update.put("perfilActivo", familiar.getId());

            db.collection("usuarios").document(currentUser.getUid())
                    .collection("configuracion").document("estado_actual")
                    .set(update, SetOptions.merge());
        }

        solicitarRecomendacion(familiar);
    }

    private String activo;
    private void cargarPerfilesTermicosOficiales() {
        if (currentUser==null) return;
        var config=DatosInicialesFirestore.config(currentUser.getUid());
        registros.add(config.document("perfiles").addSnapshotListener((doc,error)-> {
            if (doc==null) return;
            listaPerfiles.clear();
            for (String id : DatosInicialesFirestore.ids(doc)) {
                Familiar f=new Familiar();
                f.setId(id);
                f.setNombre(java.util.Objects.toString(doc.getString(id+".nombre"),"Perfil"));
                f.avatar=java.util.Objects.toString(doc.getString(id+".avatar"),"");
                f.setColorHex("#4F6342");
                Double ajuste=doc.getDouble(id+".ajuste");
                f.ajuste=ajuste==null ? 0 : ajuste;
                f.setSensacionTermica("Ajuste térmico: "+f.ajuste+" °C");
                listaPerfiles.add(f);
            }
            adaptadorPerfiles.notifyDataSetChanged();
            mostrarActivo();
        }));
        registros.add(config.document("estado_actual").addSnapshotListener((doc,error)-> {
            if (doc==null) return;
            activo=doc.getString("perfilActivo");
            mostrarActivo();
        }));
    }

    private void mostrarActivo() {
        if (listaPerfiles.isEmpty()) {
            familiarSeleccionado=null;
            ultimaConsulta=null;
            peticion++;
            tvParaUsuario.setText("Tu armario");
            tvTituloConjunto.setText("Crea tu primer perfil");
            tvDescripcionConjunto.setText("En Familia puedes elegir un avatar y ajustar cómo sientes la temperatura.");
            fabFeedbackIA.setVisibility(View.GONE);
            return;
        }
        fabFeedbackIA.setVisibility(View.VISIBLE);
        Familiar elegido=listaPerfiles.get(0);
        for (Familiar f:listaPerfiles) if (f.getId().equals(activo)) elegido=f;
        if (familiarSeleccionado!=elegido) seleccionarPerfilActivo(elegido,false);
    }

    private void solicitarRecomendacion(Familiar familiar) {

        if (!hayClima || !Lectura.reciente(System.currentTimeMillis(),climaMs)) {
            peticion++;
            ultimaConsulta=null;
            tvTituloConjunto.setText("Esperando datos recientes");
            tvDescripcionConjunto.setText("El conjunto se actualizará cuando llegue una nueva lectura de temperatura y humedad.");
            return;
        }
        String clave=familiar.getId()+"|"+familiar.getNombre()+"|"+familiar.ajuste+"|"+
                Math.round(appGlobal.getTemperaturaActual())+"|"+Math.round(appGlobal.getHumedadActual())+
                "|"+appGlobal.getProbLluviaTarde()+"|"+listaPrendas.size();
        if (clave.equals(ultimaConsulta)) return;
        ultimaConsulta=clave;
        int turno=++peticion;
        tvTituloConjunto.setText("Preparando tu conjunto…");
        tvDescripcionConjunto.setText(familiar.getSensacionTermica());
        RecomendadorHibridoIA.obtenerRecomendacion(familiar, appGlobal, new ArrayList<>(listaPrendas), (titulo, descripcion, esDesdeIA) -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (turno!=peticion || getView()==null || !Lectura.reciente(System.currentTimeMillis(),climaMs)) return;
                    tvTituloConjunto.setText(titulo);
                    tvDescripcionConjunto.setText(descripcion);
                });
            }
        });
    }

    private void escucharPrendasReales() {
        if (currentUser == null) return;
        registros.add(db.collection("prendas")
                .whereEqualTo("uidUsuario", currentUser.getUid())
                .addSnapshotListener((snapshots, error) -> {
                    listaPrendas.clear();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot d : snapshots) {
                            listaPrendas.add(d.toObject(Prenda.class));
                        }
                        int total = listaPrendas.size();
                        if (total == 0) {
                            tvContadorPrendas.setText("Mis prendas · 0 prendas");
                        } else {
                            tvContadorPrendas.setText("Mis prendas · " + total + " prendas");
                        }

                        if (familiarSeleccionado != null) {
                            solicitarRecomendacion(familiarSeleccionado);
                        }
                    }
                }));
    }
}
