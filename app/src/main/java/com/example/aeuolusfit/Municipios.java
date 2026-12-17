package com.example.aeuolusfit;

import android.content.Context;
import java.io.*;
import java.util.*;
import java.text.Normalizer;
import java.util.concurrent.*;

final class Municipios {
    static final ExecutorService IO=Executors.newFixedThreadPool(2);
    private static volatile List<Municipios> lista;
    final String codigo,nombre,etiqueta,clave;
    final double lat,lon;
    Municipios(String fila){
        String[] f=fila.split("\\|");
        codigo=f[0]; nombre=f[1]; etiqueta=nombre+" · "+f[2];
        clave=normalizar(nombre);
        lat=Double.parseDouble(f[3]); lon=Double.parseDouble(f[4]);
    }
    static String normalizar(String texto){
        return Normalizer.normalize(texto.trim().toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","");
    }
    @Override public String toString(){return etiqueta;}
    static synchronized List<Municipios> cargar(Context c){
        if(lista!=null)return lista;
        List<Municipios> datos=new ArrayList<>();
        try(BufferedReader br=new BufferedReader(new InputStreamReader(c.getResources().openRawResource(R.raw.municipios),"UTF-8"))){
            String fila;
            while((fila=br.readLine())!=null) datos.add(new Municipios(fila));
            lista=datos;
            return datos;
        }catch(IOException e){return Collections.emptyList();}
    }
    static Municipios buscar(List<Municipios> datos,String texto){
        String clave=normalizar(texto);
        Municipios encontrado=null;
        int n=0;
        for(Municipios m:datos){
            if(m.codigo.equals(texto)||m.etiqueta.equals(texto))return m;
            if(m.clave.equals(clave)||Arrays.asList(m.clave.split("/")).contains(clave)){
                encontrado=m; n++;
            }
        }
        return n==1?encontrado:null;
    }
}
