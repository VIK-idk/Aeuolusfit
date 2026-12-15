package com.example.aeuolusfit;

final class Lectura {
    static boolean reciente(long ahora,long fecha) {
        return fecha>0 && fecha<=ahora+30000 && ahora-fecha<120000;
    }
    static String estado(long ahora,long fecha) {
        if (fecha<=0 || fecha>ahora+30000) return "Sin fecha fiable";
        long min=Math.max(0,ahora-fecha)/60000;
        if (min<2) return min==0 ? "Al día" : "Hace 1 min";
        return (min>=5 ? "Sin datos recientes" : "Desactualizado") + " · hace " + min + " min";
    }
}
