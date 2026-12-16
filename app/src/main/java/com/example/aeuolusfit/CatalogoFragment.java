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

public class CatalogoFragment extends Fragment {
    private int columnas(){
        android.content.res.Configuration c=getResources().getConfiguration();
        int ancho=c.screenWidthDp-(c.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE?248:0);
        return Math.max(ancho>=300?2:1,ancho/175);
    }
    public CatalogoFragment(){super(R.layout.fragment_catalogo);}
    @Override public void onViewCreated(View v,Bundle saved){
        FragmentCatalogoBinding ui=FragmentCatalogoBinding.bind(v);
        HoyViewModel vm=new ViewModelProvider(requireActivity()).get(HoyViewModel.class);
        List<Prenda> prendas=new ArrayList<>();
        AdaptadorPrendas a=new AdaptadorPrendas(prendas);
        ui.lista.setLayoutManager(new GridLayoutManager(requireContext(),columnas()));
        ui.lista.setAdapter(a);
        a.setOnItemClickListener(x->startActivity(new Intent(requireContext(),PrendaActivity.class).putExtra("id",(String)x.getTag())));
        ui.crear.setOnClickListener(x->startActivity(new Intent(requireContext(),PrendaActivity.class)
                .putExtra("perfil",vm.perfil==null?"":vm.perfil.getId())));
        String[] opciones={"Todas las categorías","Sin perfil · Reasignar","Camiseta","Pantalón","Jersey","Chaqueta","Abrigo","Calzado","Accesorios","Otros"};
        ui.filtro.setAdapter(new ArrayAdapter<>(requireContext(),android.R.layout.simple_spinner_dropdown_item,opciones));
        Runnable mostrar=()->{
            int pos=ui.filtro.getSelectedItemPosition();
            prendas.clear();
            if(pos==1){
                Set<String> ids=new HashSet<>();
                for(Familiar f:vm.perfiles)ids.add(f.getId());
                for(Prenda p:vm.prendas)if(!Motor.visible(p,"")&&!ids.contains(p.getIdFamiliar()))prendas.add(p);
            }else for(Prenda p:vm.visibles())if(pos<=0||opciones[pos].equals(p.getCategoria()))prendas.add(p);
            ui.perfil.setText(pos==1?"Prendas de perfiles eliminados":vm.perfil==null?"Compartidas":vm.perfil.getNombre()+" y compartidas");
            ui.resumen.setText(vm.errorPrendas?"Error al leer el armario":prendas.isEmpty()?"Sin prendas en esta selección":prendas.size()+" en total · Toca para editar");
            a.notifyDataSetChanged();
        };
        ui.filtro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> v){}
            public void onItemSelected(AdapterView<?> v,View item,int pos,long id){mostrar.run();}
        });
        vm.revisionPrendas.observe(getViewLifecycleOwner(),t->mostrar.run());
    }
}
