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
        iniciar(R.layout.editar_perfil,nuevo ? "Crear perfil" : "Editar perfil");
        avatar = b==null?Objects.toString(getIntent().getStringExtra("avatar"),"🌿"):b.getString("avatar","🌿");
        if (avatar.isEmpty()) avatar="🌿";
        TextView icono = findViewById(R.id.avatar);
        icono.setText(avatar+"   Cambiar avatar");
        icono.setOnClickListener(v -> {
            String[] opciones = {"🌿","🦊","🐼","🌙","🌻","🐳","🐱","☀️","🍄","🦉"};
            new AlertDialog.Builder(this).setTitle("Elige un avatar").setItems(opciones,(d,i)-> {
                avatar = opciones[i];
                icono.setText(avatar + "   Cambiar avatar");
            }).show();
        });
        nombre=findViewById(R.id.nombre);
        nombre.setText(getIntent().getStringExtra("nombre"));
        grados=findViewById(R.id.grados);
        grados.setProgress(10 + (int)getIntent().getDoubleExtra("ajuste",0));
        TextView valor=findViewById(R.id.valor);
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
        ((CheckBox)findViewById(R.id.aprender)).setChecked(getIntent().getBooleanExtra("aprendizaje",true));
        rotacion=findViewById(R.id.rotacion);
        rotacion.setChecked(getIntent().getBooleanExtra("rotacion",true));
        guardar=accion(R.id.guardar,v -> aplicar(false));
        findViewById(R.id.eliminar).setVisibility(nuevo?android.view.View.GONE:android.view.View.VISIBLE);
        if (!nuevo) accion(R.id.eliminar,v -> new AlertDialog.Builder(this)
                .setTitle("¿Eliminar este perfil?")
                .setMessage("Se retirará de la pantalla. Sus prendas quedarán en Sin perfil para que puedas reasignarlas.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,i)->aplicar(true)).show());
    }

    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        b.putString("avatar",avatar);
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
        perfil.put("aprendizaje",((CheckBox)findViewById(R.id.aprender)).isChecked());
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
                tx.set(config.getParent().collection("familiares").document(id),FotoHoy.borrar(),SetOptions.merge());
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
