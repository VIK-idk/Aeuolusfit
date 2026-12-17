package com.example.aeuolusfit;

import com.google.firebase.firestore.*;
import java.util.*;

final class DatosInicialesFirestore {
    static CollectionReference config(String uid) {
        return FirebaseFirestore.getInstance().collection("usuarios").document(uid).collection("configuracion");
    }

    static List<String> ids(DocumentSnapshot doc) {
        List<String> ids = new ArrayList<>();
        if (doc.exists()) for (String id : doc.getData().keySet()) {
            if (id.matches("perfil_[A-Za-z0-9_-]+") && doc.get(id) instanceof Map) ids.add(id);
        }
        Collections.sort(ids);
        return ids;
    }

    // Solo retirar las plantillas intactas. Conservar perfiles personalizados y su historial.
    static void migrar(String uid) {
        DocumentReference ref = config(uid).document("perfiles");
        DocumentReference estado = config(uid).document("estado_actual");
        String[] originales = {"Lucía (Friolera)", "Pablo (Caluroso)", "Emma (Ext. Friolera)", "Carlos (Ext. Caluroso)"};
        double[] grados = {-5,5,-10,10};
        FirebaseFirestore.getInstance().runTransaction(tx -> {
            DocumentSnapshot doc = tx.get(ref);
            if (doc.contains("versionPerfiles")) return null;
            String activo = tx.get(estado).getString("perfilActivo");
            List<String> claves = ids(doc);
            Map<String,Object> cambios = new HashMap<>();
            cambios.put("versionPerfiles", 2);
            for (int i=0; i<4; i++) {
                String id = "perfil_" + (i+1);
                if (claves.contains(id) && originales[i].equals(doc.getString(id+".nombre"))
                        && Double.valueOf(grados[i]).equals(doc.getDouble(id+".ajuste"))
                        && ((Map<?,?>)doc.get(id)).size()==2) {
                    cambios.put(id, FieldValue.delete());
                    claves.remove(id);
                }
            }
            tx.set(ref, cambios, SetOptions.merge());
            if (!claves.contains(activo)) activar(tx, estado, claves.isEmpty() ? "" : claves.get(0));
            return null;
        }).addOnFailureListener(e -> android.util.Log.w("Perfiles","Migración pendiente",e));
    }

    static void activar(Transaction tx, DocumentReference estado, String id) {
        tx.set(estado, Collections.singletonMap("perfilActivo", id), SetOptions.merge());
    }
}
