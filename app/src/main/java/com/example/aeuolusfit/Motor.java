package com.example.aeuolusfit;

import java.util.*;

final class Motor {
    static boolean usarSensor(Double t,long fecha,long ahora){
        return t!=null && Double.isFinite(t) && fecha>0 && fecha<=ahora+30000 && ahora-fecha<=3600000;
    }
    static double aprender(double actual,int voto){
        return Math.max(-10,Math.min(10,actual+Integer.signum(voto)));
    }
    static boolean visible(Prenda p,String perfil){
        String id=p.getIdFamiliar();
        return id==null||!id.startsWith("perfil_")||id.equals(perfil);
    }
    static String sugerir(double t,boolean lluvia,List<Prenda> prendas){
        String clima=t<16?"Frío":t>=25?"Calor":"Templado";
        Map<String,Prenda> conjunto=new LinkedHashMap<>();
        for(Prenda p:prendas){
            String c=p.getClimaIdeal(),tipo=p.getCategoria();
            if(tipo==null||p.getNombre()==null)continue;
            if(!clima.equals(c)&&!"Todo el año".equals(c)&&!(lluvia&&"Lluvia".equals(c)))continue;
            if(t>=25 && Arrays.asList("Jersey","Chaqueta","Abrigo").contains(tipo))continue;
            if(t>=16 && "Abrigo".equals(tipo))continue;
            String grupo=tipo.equals("Abrigo")?"Chaqueta":tipo;
            if(!conjunto.containsKey(grupo)||"Lluvia".equals(c)
                    ||"Todo el año".equals(conjunto.get(grupo).getClimaIdeal()))conjunto.put(grupo,p);
        }
        StringJoiner piezas=new StringJoiner(" · ");
        for(Prenda p:conjunto.values())piezas.add(p.getNombre());
        String consejo=t<10?"Usa una capa térmica y abrigo.":t<16?"Combina jersey y chaqueta.":
                t<25?"Lleva una capa ligera que puedas quitarte.":"Elige tejidos ligeros y transpirables.";
        return consejo+(lluvia?" Lleva paraguas.":"")+(piezas.length()==0?"":"\n\nDe tu armario\n"+piezas);
    }
}
