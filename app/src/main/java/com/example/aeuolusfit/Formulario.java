package com.example.aeuolusfit;

import android.widget.*;
import android.view.View;
import android.content.pm.PackageManager;
import android.location.*;
import java.util.*;
import androidx.activity.result.contract.ActivityResultContracts;

abstract class Formulario extends androidx.appcompat.app.AppCompatActivity {
    private List<Municipios> municipios=Collections.emptyList();
    private AutoCompleteTextView ciudad;
    protected void aviso(String mensaje){Toast.makeText(this,mensaje,Toast.LENGTH_SHORT).show();}
    protected void iniciar(int layout,String titulo){
        setContentView(layout);
        ((TextView)findViewById(R.id.titulo)).setText(titulo);
        findViewById(R.id.volver).setOnClickListener(v->finish());
    }
    protected Button accion(int id,View.OnClickListener evento){
        Button b=findViewById(id);
        b.setVisibility(View.VISIBLE);
        b.setOnClickListener(evento);
        return b;
    }
    protected AutoCompleteTextView prepararCiudad(){
        ciudad=findViewById(R.id.ciudad);
        View gps=findViewById(R.id.gps);
        gps.setEnabled(false);
        Municipios.IO.execute(()->{
            List<Municipios> lista=Municipios.cargar(getApplication());
            runOnUiThread(()->{
                if(isDestroyed())return;
                municipios=lista;
                ciudad.setAdapter(new ArrayAdapter<Municipios>(this,android.R.layout.simple_dropdown_item_1line,lista){
                    @Override public Filter getFilter(){return filtro;}
                    final Filter filtro=new Filter(){
                        protected FilterResults performFiltering(CharSequence texto){
                            String q=Municipios.normalizar(Objects.toString(texto,""));
                            List<Municipios> r=new ArrayList<>();
                            if(q.length()>=2)for(Municipios m:lista){
                                if(m.clave.contains(q))r.add(m);
                                if(r.size()==60)break;
                            }
                            FilterResults res=new FilterResults();res.values=r;res.count=r.size();return res;
                        }
                        @SuppressWarnings("unchecked")
                        protected void publishResults(CharSequence s,FilterResults res){
                            if(res.values==null)return;
                            resultados=(List<Municipios>)res.values;
                            notifyDataSetChanged();
                        }
                    };
                    List<Municipios> resultados=Collections.emptyList();
                    @Override public int getCount(){return resultados.size();}
                    @Override public Municipios getItem(int i){return resultados.get(i);}
                });
                gps.setEnabled(true);
            });
        });
        gps.setOnClickListener(v->permiso.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION));
        return ciudad;
    }
    protected boolean guardarCiudad(Map<String,Object> datos){
        Municipios m=Municipios.buscar(municipios,ciudad.getText().toString());
        if(m==null){ciudad.setError("Elige un municipio de la lista");ciudad.requestFocus();return false;}
        datos.put("municipioINE",m.codigo);datos.put("localidad",m.etiqueta);
        datos.put("latitud",m.lat);datos.put("longitud",m.lon);
        return true;
    }
    private final androidx.activity.result.ActivityResultLauncher<String> permiso=
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),ok->{
                LocationManager lm=getSystemService(LocationManager.class);
                if(!ok||lm==null||checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
                    aviso("Puedes escribir el municipio manualmente");return;
                }
                try{
                    if(android.os.Build.VERSION.SDK_INT>=30 && lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)){
                        lm.getCurrentLocation(LocationManager.NETWORK_PROVIDER,null,getMainExecutor(),this::ubicar);
                    }else ubicar(lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER));
                }catch(SecurityException|IllegalArgumentException ex){ubicar(null);}
            });
    private void ubicar(Location loc){
        if(isDestroyed())return;
        if(loc==null||System.currentTimeMillis()-loc.getTime()>1800000){aviso("Sin ubicación reciente. Escribe tu municipio.");return;}
        Municipios cercano=null;
        double menor=0.25;
        for(Municipios m:municipios){
            double x=(m.lon-loc.getLongitude())*Math.cos(Math.toRadians(loc.getLatitude())),y=m.lat-loc.getLatitude();
            if(x*x+y*y<menor){menor=x*x+y*y;cercano=m;}
        }
        if(cercano==null){aviso("Elige un municipio español");return;}
        ciudad.setText(cercano.etiqueta,false);
        aviso("Comprueba el municipio sugerido antes de guardar");
    }
}
