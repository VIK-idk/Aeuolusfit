package com.example.aeuolusfit;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.fragment.app.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.example.aeuolusfit.databinding.*;
import java.util.*;

public class FamiliaFragment extends Fragment {
    public FamiliaFragment(){super(R.layout.fragment_familia);}
    @Override public void onViewCreated(View v,Bundle saved){
        HoyViewModel vm=new ViewModelProvider(requireActivity()).get(HoyViewModel.class);
        RecyclerView lista=v.findViewById(R.id.rvListaFamilia);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        AdaptadorFamiliaLista a=new AdaptadorFamiliaLista(vm.perfiles);
        lista.setAdapter(a);
        a.setOnItemClickListener(f->startActivity(new Intent(requireContext(),EditarPerfilActivity.class)
                .putExtra("id",f.getId()).putExtra("nombre",f.getNombre()).putExtra("avatar",f.avatar)
                .putExtra("ajuste",f.ajuste).putExtra("rotacion",f.rotacion).putExtra("aprendizaje",f.aprendizaje)));
        v.findViewById(R.id.btnAnadirFamiliar).setOnClickListener(x->startActivity(new Intent(requireContext(),EditarPerfilActivity.class)));
        vm.revisionPerfiles.observe(getViewLifecycleOwner(),t->a.notifyDataSetChanged());
    }
}
