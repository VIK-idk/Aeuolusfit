package com.example.aeuolusfit;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FamiliaFragment extends Fragment {

    private com.google.firebase.firestore.ListenerRegistration registro;
    private RecyclerView rvFamilia;
    private AdaptadorFamiliaLista adaptadorFamilia;
    private final List<Familiar> listaFamiliares = new ArrayList<>();
    private final Map<String, Double> mapaAjustesPerfiles = new HashMap<>();

    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_familia, container, false);

        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        rvFamilia = v.findViewById(R.id.rvListaFamilia);
        if (rvFamilia != null) {
            rvFamilia.setHasFixedSize(true);
            rvFamilia.setLayoutManager(new LinearLayoutManager(getContext()));

            adaptadorFamilia = new AdaptadorFamiliaLista(listaFamiliares);
            adaptadorFamilia.setOnItemClickListener(familiar -> {
                Intent intent = new Intent(getContext(), EditarPerfilActivity.class);
                intent.putExtra("id", familiar.getId());
                intent.putExtra("nombre", familiar.getNombre());

                double ajusteVal = mapaAjustesPerfiles.containsKey(familiar.getId()) ? mapaAjustesPerfiles.get(familiar.getId()) : 0.0;
                intent.putExtra("ajuste", ajusteVal);

                intent.putExtra("avatar", familiar.avatar);
                intent.putExtra("rotacion", familiar.rotacion);
                startActivity(intent);
            });

            rvFamilia.setAdapter(adaptadorFamilia);
        }

        v.findViewById(R.id.btnAnadirFamiliar).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), EditarPerfilActivity.class)));
        cargarPerfilesEnFamilia();

        return v;
    }

    private void cargarPerfilesEnFamilia() {
        if (currentUser == null) return;
        String uid = currentUser.getUid();

        registro = db.collection("usuarios").document(uid)
                .collection("configuracion").document("perfiles")
                .addSnapshotListener((docPerfiles, error) -> {
                    if (docPerfiles == null || !docPerfiles.exists()) return;

                    listaFamiliares.clear();
                    mapaAjustesPerfiles.clear();

                    for (String key : DatosInicialesFirestore.ids(docPerfiles)) {
                        if (docPerfiles.contains(key)) {
                            Map<String, Object> data = (Map<String, Object>) docPerfiles.get(key);
                            if (data != null) {
                                String nombre = (String) data.get("nombre");
                                double ajuste = data.containsKey("ajuste") ? ((Number) data.get("ajuste")).doubleValue() : 0.0;

                                mapaAjustesPerfiles.put(key, ajuste);

                                Familiar f = new Familiar();
                                f.setId(key);
                                f.avatar = Objects.toString(data.get("avatar"), "");
                                f.rotacion = !Boolean.FALSE.equals(data.get("rotacion"));
                                f.setNombre(nombre != null ? nombre : "Perfil");
                                f.setSensacionTermica("Ajuste térmico: " + ajuste + "°C");
                                f.setColorHex("#4F6342");

                                listaFamiliares.add(f);
                            }
                        }
                    }

                    if (adaptadorFamilia != null) {
                        adaptadorFamilia.notifyDataSetChanged();
                    }
                });
    }

    @Override public void onDestroyView() {
        if (registro != null) registro.remove();
        super.onDestroyView();
    }
}
