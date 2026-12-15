package com.example.aeuolusfit;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class PrendaActivity extends FormularioFoto {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        String uid=FirebaseAuth.getInstance().getUid();
        if(uid==null){finish();return;}
        String id=getIntent().getStringExtra("id");
        CollectionReference prendas=FirebaseFirestore.getInstance().collection("prendas");
        DocumentReference ref=id==null ? prendas.document() : prendas.document(id);
        iniciar(id==null ? "Nueva prenda" : "Editar prenda");
        foto=new ImageView(this);
        foto.setImageResource(R.drawable.armario);
        foto.setContentDescription("Foto de la prenda");
        panel.addView(foto,new LinearLayout.LayoutParams(-1,dp(138)));
        boton("Elegir foto",v->elegir.launch("image/*"));
        EditText nombre=campo("Nombre",android.text.InputType.TYPE_CLASS_TEXT);
        Spinner categoria=opciones("Categoría","Camiseta","Pantalón","Jersey","Chaqueta","Abrigo","Calzado","Accesorios","Otros");
        Spinner clima=opciones("Clima ideal","Templado","Frío","Calor","Lluvia","Todo el año");
        Button guardar=boton("Guardar prenda",v->{
            String n=nombre.getText().toString().trim();
            if(n.isEmpty() || n.length()>100){nombre.setError("Escribe entre 1 y 100 caracteres");return;}
            Map<String,Object> datos=new HashMap<>();
            datos.put("uidUsuario",uid);
            datos.put("id",ref.getId());
            datos.put("nombre",n);
            datos.put("categoria",categoria.getSelectedItem().toString());
            datos.put("climaIdeal",clima.getSelectedItem().toString());
            if(cambio)datos.put("fotoMiniatura",imagen);
            v.setEnabled(false);
            (id==null ? ref.set(datos) : ref.update(datos)).addOnSuccessListener(this,x->finish())
                .addOnFailureListener(this,e->{v.setEnabled(true);aviso("No se pudo guardar la prenda");});
        });
        if(id!=null){
            guardar.setEnabled(false);
            ref.get().addOnSuccessListener(this,d->{
                if(!d.exists()){finish();return;}
                nombre.setText(d.getString("nombre"));
                seleccionar(categoria,d.getString("categoria"));
                seleccionar(clima,d.getString("climaIdeal"));
                cargarMiniatura(d.getString("fotoMiniatura"));
                guardar.setEnabled(true);
            }).addOnFailureListener(this,e->{aviso("No se pudo abrir la prenda");finish();});
            boton("Eliminar prenda",v->new AlertDialog.Builder(this).setTitle("¿Eliminar esta prenda?")
                .setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(dialog,i)->ref.delete()
                .addOnSuccessListener(this,x->finish()).addOnFailureListener(this,e->aviso("No se pudo eliminar"))).show());
        }
    }
    private Spinner opciones(String titulo,String... valores){
        texto(titulo,14);
        Spinner s=new Spinner(this);
        s.setContentDescription(titulo);
        s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new ArrayList<>(Arrays.asList(valores))));
        panel.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));
        return s;
    }
    @SuppressWarnings("unchecked")
    private void seleccionar(Spinner s,String valor){
        if(valor==null)return;
        ArrayAdapter<String> a=(ArrayAdapter<String>)s.getAdapter();
        if(a.getPosition(valor)<0)a.add(valor);
        s.setSelection(a.getPosition(valor));
    }
}
