package com.example.aeuolusfit;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class PrendaActivity extends FormularioFoto {
    @Override protected void mostrarFoto(android.graphics.Bitmap bitmap){
        super.mostrarFoto(bitmap);
        findViewById(R.id.sinFoto).setVisibility(bitmap==null?android.view.View.VISIBLE:android.view.View.GONE);
        findViewById(R.id.quitar).setVisibility(bitmap==null?android.view.View.GONE:android.view.View.VISIBLE);
    }
    private void listo(){
        findViewById(R.id.camara).setEnabled(true);
        findViewById(R.id.galeria).setEnabled(true);
        findViewById(R.id.guardar).setEnabled(true);
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        Spinner s=findViewById(R.id.propietario);
        if(s.getTag() instanceof List && s.getSelectedItemPosition()>=0){
            List<?> ids=(List<?>)s.getTag();
            b.putString("dueño",(String)ids.get(s.getSelectedItemPosition()));
        }
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        String uid=FirebaseAuth.getInstance().getUid();
        if(uid==null){finish();return;}
        String id=getIntent().getStringExtra("id");
        CollectionReference prendas=FirebaseFirestore.getInstance().collection("prendas");
        DocumentReference ref=id==null ? prendas.document() : prendas.document(id);
        iniciar(R.layout.prenda,id==null ? "Nueva prenda" : "Editar prenda");
        foto=findViewById(R.id.foto);
        findViewById(R.id.quitar).setOnClickListener(v->{
            if(procesando)return;
            imagen="";cambio=true;mostrarFoto(null);
        });
        accion(R.id.galeria,v->elegir.launch("image/*"));
        accion(R.id.camara,v->tomar());
        EditText nombre=findViewById(R.id.nombre);
        Spinner propietario=findViewById(R.id.propietario);
        List<String> ids=new ArrayList<>(), etiquetas=new ArrayList<>();
        ids.add("");etiquetas.add("Compartida");
        Spinner categoria=opciones(R.id.categoria,"Camiseta","Pantalón","Jersey","Chaqueta","Abrigo","Calzado","Accesorios","Otros");
        Spinner clima=opciones(R.id.clima,"Templado","Frío","Calor","Lluvia","Todo el año");
        Button guardar=accion(R.id.guardar,v->{
            if(procesando){aviso("Procesando fotografía…");return;}
            String n=nombre.getText().toString().trim();
            if(n.isEmpty() || n.length()>100){nombre.setError("Escribe entre 1 y 100 caracteres");return;}
            Map<String,Object> datos=new HashMap<>();
            datos.put("uidUsuario",uid);
            datos.put("id",ref.getId());
            datos.put("idFamiliar",ids.get(propietario.getSelectedItemPosition()));
            datos.put("nombre",n);
            datos.put("categoria",categoria.getSelectedItem().toString());
            datos.put("climaIdeal",clima.getSelectedItem().toString());
            if(cambio)datos.put("fotoMiniatura",imagen);
            v.setEnabled(false);
            (id==null ? ref.set(datos) : ref.update(datos)).addOnSuccessListener(this,x->finish())
                .addOnFailureListener(this,e->{v.setEnabled(true);aviso("No se pudo guardar la prenda");});
        });
        guardar.setEnabled(false);
        findViewById(R.id.camara).setEnabled(false);
        findViewById(R.id.galeria).setEnabled(false);
        findViewById(R.id.eliminar).setVisibility(android.view.View.GONE);
        DatosInicialesFirestore.config(uid).document("perfiles").get().addOnSuccessListener(this,doc->{
            for(String key:DatosInicialesFirestore.ids(doc)){
                ids.add(key);
                etiquetas.add(Objects.toString(doc.getString(key+".avatar"),"")+" "+doc.getString(key+".nombre"));
            }
            propietario.setTag(ids);
            propietario.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,etiquetas));
            propietario.setSelection(Math.max(0,ids.indexOf(b!=null&&b.containsKey("dueño")?b.getString("dueño"):getIntent().getStringExtra("perfil"))));
            if(id==null){listo();return;}
            ref.get().addOnSuccessListener(this,d->{
                if(!d.exists()){finish();return;}
                if(b==null||!b.containsKey("dueño")){
                    nombre.setText(d.getString("nombre"));
                    propietario.setSelection(Math.max(0,ids.indexOf(d.getString("idFamiliar"))));
                    seleccionar(categoria,d.getString("categoria"));
                    seleccionar(clima,d.getString("climaIdeal"));
                }
                cargarMiniatura(d.getString("fotoMiniatura"));
                listo();
            }).addOnFailureListener(this,e->{aviso("No se pudo abrir la prenda");finish();});
            accion(R.id.eliminar,v->new AlertDialog.Builder(this).setTitle("¿Eliminar esta prenda?")
                .setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(dialog,i)->ref.delete()
                .addOnSuccessListener(this,x->finish()).addOnFailureListener(this,e->aviso("No se pudo eliminar"))).show());
        }).addOnFailureListener(this,e->aviso("No se pudieron leer los perfiles"));
    }
    private Spinner opciones(int id,String... valores){
        Spinner s=findViewById(id);
        s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new ArrayList<>(Arrays.asList(valores))));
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
