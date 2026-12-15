package com.example.aeuolusfit;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class EditarPerfilActivity extends Formulario {
    private String id, avatar;
    private EditText nombre;
    private SeekBar grados;
    private CheckBox rotacion;
    private boolean nuevo;
    private Button guardar;
    private CollectionReference config;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) { finish(); return; }
        config = DatosInicialesFirestore.config(uid);
        id = getIntent().getStringExtra("id");
        nuevo = id == null;
        if (nuevo) id = "perfil_" + System.currentTimeMillis() + "_" + UUID.randomUUID();
        iniciar(nuevo ? "Crear perfil" : "Editar perfil");
        avatar = Objects.toString(getIntent().getStringExtra("avatar"),"🌿");
        if (avatar.isEmpty()) avatar="🌿";
        TextView icono = texto(avatar + "   Cambiar avatar",20);
        icono.setOnClickListener(v -> {
            String[] opciones = {"🌿","🦊","🐼","🌙","🌻","🐳","🐱","☀️","🍄","🦉"};
            new AlertDialog.Builder(this).setTitle("Elige un avatar").setItems(opciones,(d,i)-> {
                avatar = opciones[i];
                icono.setText(avatar + "   Cambiar avatar");
            }).show();
        });
        nombre = campo("Nombre",android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nombre.setText(getIntent().getStringExtra("nombre"));
        texto("Sensibilidad térmica",21);
        texto("−10°  Friolero      ·      Neutro      ·      Caluroso  +10°",14);
        grados = new SeekBar(this);
        grados.setMax(20);
        grados.setProgress(10 + (int)getIntent().getDoubleExtra("ajuste",0));
        grados.setMinimumHeight(dp(48));
        grados.setContentDescription("Ajuste térmico");
        panel.addView(grados);
        TextView valor = texto("",18);
        Runnable mostrar = () -> {
            int ajuste = grados.getProgress()-10;
            valor.setText(String.format(Locale.getDefault(),"%+d °C   ·   A 20 °C sentirías %d °C", ajuste,20+ajuste));
        };
        mostrar.run();
        grados.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int i,boolean u){ mostrar.run(); }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        rotacion = new CheckBox(this);
        rotacion.setText("Incluir en la rotación del M5Stack");
        rotacion.setTextColor(0xff33422d);
        rotacion.setChecked(getIntent().getBooleanExtra("rotacion",true));
        panel.addView(rotacion);
        texto("El ajuste aprende de tus comentarios sobre frío y calor.",14);
        guardar = boton("Guardar perfil",v -> aplicar(false));
        if (!nuevo) boton("Eliminar perfil",v -> new AlertDialog.Builder(this)
                .setTitle("¿Eliminar este perfil?")
                .setMessage("Se retirará de la app y de la rotación del M5Stack.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,i)->aplicar(true)).show())
                .setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff934a40));
    }

    private void aplicar(boolean borrar) {
        if (!guardar.isEnabled()) return;
        String n = nombre.getText().toString().trim();
        if (!borrar && (n.isEmpty() || n.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>31
                || n.contains("\"") || n.contains("\\"))) {
            nombre.setError("Usa un nombre breve sin comillas ni barras invertidas (máx. 31 bytes)");
            return;
        }
        Map<String,Object> perfil = new HashMap<>();
        perfil.put("nombre",n);
        perfil.put("ajuste",(double)grados.getProgress()-10);
        perfil.put("avatar",avatar);
        perfil.put("rotacion",rotacion.isChecked());
        DocumentReference ref = config.document("perfiles"), estado = config.document("estado_actual");
        guardar.setEnabled(false);
        FirebaseFirestore.getInstance().runTransaction(tx -> {
            DocumentSnapshot doc = tx.get(ref);
            String activo = tx.get(estado).getString("perfilActivo");
            List<String> ids = DatosInicialesFirestore.ids(doc);
            if (!nuevo && !ids.contains(id)) throw new IllegalStateException("Perfil eliminado");
            if (borrar) {
                tx.update(ref,id,FieldValue.delete());
                ids.remove(id);
            } else {
                tx.set(ref,Collections.singletonMap(id,perfil),SetOptions.merge());
                if (nuevo) ids.add(id);
            }
            if (!ids.contains(activo)) DatosInicialesFirestore.activar(tx,estado,ids.isEmpty() ? "" : ids.get(0));
            return null;
        }).addOnSuccessListener(this,ok -> finish()).addOnFailureListener(this,e -> {
            guardar.setEnabled(true);
            aviso("No se pudo guardar. Comprueba la conexión y vuelve a intentarlo.");
        });
    }
}
