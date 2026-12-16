package com.example.aeuolusfit;

final class Familiar {
    private String id,nombre,colorHex,sensacionTermica;
    private boolean seleccionado;
    double ajuste;
    String avatar="";
    boolean aprendizaje=true,rotacion=true;

    String getId(){return id;}
    void setId(String id){this.id=id;}
    String getNombre(){return nombre;}
    void setNombre(String nombre){this.nombre=nombre;}
    String getColorHex(){return colorHex;}
    void setColorHex(String color){colorHex=color;}
    boolean isSeleccionado(){return seleccionado;}
    void setSeleccionado(boolean valor){seleccionado=valor;}
    String getSensacionTermica(){return sensacionTermica;}
    void setSensacionTermica(String texto){sensacionTermica=texto;}
    String getInicial(){
        if(!avatar.isEmpty())return avatar;
        if(nombre==null||nombre.trim().isEmpty())return "—";
        return new String(Character.toChars(Character.toUpperCase(nombre.trim().codePointAt(0))));
    }
}
