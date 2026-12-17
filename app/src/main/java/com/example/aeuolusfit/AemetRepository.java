package com.example.aeuolusfit;

import java.util.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import org.xmlpull.v1.XmlPullParser;
import android.util.Xml;

final class AemetRepository {
    Double temperatura;
    int lluvia=-1, min=100, max=-100;
    String cielo="";
    String hora;
    static String hora(String codigo,long ahora){
        SimpleDateFormat fmt=new SimpleDateFormat("yyyy-MM-dd HH",Locale.ROOT);
        fmt.setTimeZone(TimeZone.getTimeZone(codigo.startsWith("35")||codigo.startsWith("38")?
                "Atlantic/Canary":"Europe/Madrid"));
        return fmt.format(new Date(ahora));
    }
    static AemetRepository consultar(String codigo)throws Exception{
        if(!codigo.matches("[0-9]{5}"))throw new IOException();
        HttpURLConnection c=(HttpURLConnection)new URL("https://www.aemet.es/xml/municipios_h/localidad_h_"+codigo+".xml").openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(10000);
        try(InputStream in=c.getInputStream()){
            XmlPullParser xml=Xml.newPullParser();
            xml.setInput(in,"ISO-8859-1");
            return leer(xml,hora(codigo,System.currentTimeMillis()));
        }finally{c.disconnect();}
    }
    static boolean enIntervalo(String periodo,int hora){
        if(periodo.length()!=4)return false;
        int inicio=Integer.parseInt(periodo.substring(0,2)),fin=Integer.parseInt(periodo.substring(2));
        return inicio<=hora&&(hora<fin||fin<inicio);
    }
    static AemetRepository leer(XmlPullParser xml,String momento)throws Exception{
        AemetRepository p=new AemetRepository();
        p.hora=momento;
        String h=momento.substring(11);
        int actual=Integer.parseInt(h);
        boolean hoy=false;
        while(xml.next()!=XmlPullParser.END_DOCUMENT){
            if(xml.getEventType()!=XmlPullParser.START_TAG)continue;
            String tag=xml.getName(), periodo=xml.getAttributeValue(null,"periodo");
            if(tag.equals("dia"))hoy=momento.substring(0,10).equals(xml.getAttributeValue(null,"fecha"));
            if(!hoy||periodo==null)continue;
            try{
                if(tag.equals("temperatura")){
                    int t=Integer.parseInt(xml.nextText().trim());
                    if(t < -80 || t > 65)continue;
                    if(h.equals(periodo))p.temperatura=(double)t;
                    p.min=Math.min(t,p.min);
                    p.max=Math.max(t,p.max);
                }else if(tag.equals("estado_cielo")&&h.equals(periodo)){
                    p.cielo=Objects.toString(xml.getAttributeValue(null,"descripcion"),"");
                }else if(tag.equals("prob_precipitacion")&&enIntervalo(periodo,actual)){
                    p.lluvia=Integer.parseInt(xml.nextText().trim());
                }
            }catch(NumberFormatException ignored){}
        }
        return p;
    }
}
