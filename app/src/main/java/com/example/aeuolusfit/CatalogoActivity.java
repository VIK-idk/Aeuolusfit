package com.example.aeuolusfit;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.recyclerview.widget.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class CatalogoActivity extends Formulario {
    private final List<Prenda> prendas=new ArrayList<>();
    private ListenerRegistration registro;
    private AdaptadorPrendas adaptador;
    private TextView resumen;
    private Spinner filtro;
    private final String[] categorias={"Todas las categorías","Camiseta","Pantalón","Jersey","Chaqueta","Abrigo","Calzado","Accesorios","Otros"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        iniciar("Mis prendas");
        boton("+ Añadir prenda",v->startActivity(new Intent(this,PrendaActivity.class)));
        filtro=new Spinner(this);
        filtro.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,categorias));
        filtro.setContentDescription("Filtrar por categoría");
        panel.addView(filtro,new LinearLayout.LayoutParams(-1,dp(48)));
        resumen=texto("Consultando tu armario…",14);
        RecyclerView lista=new RecyclerView(this);
        lista.setNestedScrollingEnabled(false);
        lista.setLayoutManager(new GridLayoutManager(this,2));
        adaptador=new AdaptadorPrendas(prendas);
        adaptador.setOnItemClickListener(v->startActivity(new Intent(this,PrendaActivity.class).putExtra("id",(String)v.getTag())));
        lista.setAdapter(adaptador);
        panel.addView(lista);
        filtro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> v){}
            public void onItemSelected(AdapterView<?> v,android.view.View item,int pos,long id){consultar();}
        });
    }

    @Override protected void onStart(){super.onStart();consultar();}
    @Override protected void onStop(){if(registro!=null)registro.remove();super.onStop();}
    private void consultar(){
        if(registro!=null)registro.remove();
        String uid=FirebaseAuth.getInstance().getUid();
        if(uid==null){finish();return;}
        Query q=FirebaseFirestore.getInstance().collection("prendas").whereEqualTo("uidUsuario",uid);
        if(filtro.getSelectedItemPosition()>0)q=q.whereEqualTo("categoria",filtro.getSelectedItem());
        registro=q.addSnapshotListener((snapshot,error)->{
            prendas.clear();
            if(snapshot!=null) for(QueryDocumentSnapshot doc:snapshot){
                Prenda p=doc.toObject(Prenda.class);
                p.setId(doc.getId());
                prendas.add(p);
            }
            resumen.setText(error!=null ? "No se pudo consultar el armario." : prendas.isEmpty() ?
                    "Sin prendas en esta selección." : prendas.size()+" en total · Toca una prenda para editarla");
            adaptador.notifyDataSetChanged();
        });
    }
}
