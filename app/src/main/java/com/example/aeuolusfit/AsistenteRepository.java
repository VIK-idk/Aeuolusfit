package com.example.aeuolusfit;

import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import android.os.*;

final class AsistenteRepository {
    static void responder(String pregunta,String consejo,String prevision,String local,Consumer<String> resultado){
        String url=BuildConfig.ASISTENTE_URL;
        if(url.isEmpty()){
            resultado.accept(local);
            return;
        }
        Municipios.IO.execute(()->{
            String respuesta=local;
            try{
                JSONObject solicitud=new JSONObject().put("pregunta",pregunta)
                        .put("conjunto",consejo).put("prevision",prevision);
                String texto=consultar(url,solicitud).trim();
                if(!texto.isEmpty()&&texto.length()<=4000)respuesta=texto;
            }catch(Exception ignored){}
            String finalizada=respuesta;
            new Handler(Looper.getMainLooper()).post(()->resultado.accept(finalizada));
        });
    }
    private static String consultar(String url,JSONObject datos)throws Exception{
        URL destino=new URL(url);
        if(!"https".equals(destino.getProtocol())||destino.getUserInfo()!=null)throw new IOException();
        HttpURLConnection c=(HttpURLConnection)destino.openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(10000);
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type","application/json; charset=utf-8");
        c.setDoOutput(true);
        try{
            try(OutputStream out=c.getOutputStream()){
                out.write(datos.toString().getBytes(StandardCharsets.UTF_8));
            }
            if(c.getResponseCode()!=200)throw new IOException();
            try(Reader in=new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8)){
                StringBuilder cuerpo=new StringBuilder();
                char[] bloque=new char[1024];
                int n;
                while((n=in.read(bloque))!=-1){
                    if(cuerpo.length()+n>32000)throw new IOException();
                    cuerpo.append(bloque,0,n);
                }
                return new JSONObject(cuerpo.toString()).getString("respuesta");
            }
        }finally{c.disconnect();}
    }
}
