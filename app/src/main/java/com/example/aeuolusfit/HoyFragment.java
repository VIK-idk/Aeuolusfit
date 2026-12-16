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

public class HoyFragment extends Fragment {
    private PanelFoto panelFoto;
    @Override public void onDestroyView(){
        if(panelFoto!=null)panelFoto.cerrar();
        panelFoto=null;
        super.onDestroyView();
    }
    public HoyFragment(){super(R.layout.fragment_hoy);}
    @Override public void onViewCreated(View v,Bundle saved){
        FragmentHoyBinding ui=FragmentHoyBinding.bind(v);
        HoyViewModel vm=new ViewModelProvider(requireActivity()).get(HoyViewModel.class);
        panelFoto=new PanelFoto(this,ui.fotoHoy,vm);
        AdaptadorPerfilesChip chips=new AdaptadorPerfilesChip(vm.perfiles);
        ui.chips.setLayoutManager(new LinearLayoutManager(requireContext(),LinearLayoutManager.HORIZONTAL,false));
        ui.chips.setAdapter(chips);
        chips.setOnPerfilClickListener((f,i)->vm.seleccionar(f));
        ui.localizar.setOnClickListener(x->startActivity(new Intent(requireContext(),MiPerfilActivity.class).putExtra("abrirUbicacion",true)));
        ui.abrir.setOnClickListener(x->{
            if(vm.perfil==null)startActivity(new Intent(requireContext(),EditarPerfilActivity.class));
            else ((androidx.viewpager2.widget.ViewPager2)requireActivity().findViewById(R.id.viewpager)).setCurrentItem(1);
        });
        ui.frio.setOnClickListener(x->vm.votar(-1));
        ui.bien.setOnClickListener(x->vm.votar(0));
        ui.calor.setOnClickListener(x->vm.votar(1));
        ui.chat.setOnClickListener(x->{
            if(vm.perfil==null)return;
            ChatDialog chat=new ChatDialog();
            Bundle args=new Bundle();
            args.putString("perfil",vm.perfil.getId());
            args.putString("uid",vm.uid);
            chat.setArguments(args);
            chat.show(getChildFragmentManager(),"chat");
        });
        vm.aviso.observe(getViewLifecycleOwner(),s->{
            if(s!=null){Toast.makeText(requireContext(),s,Toast.LENGTH_SHORT).show();vm.aviso.setValue(null);}
        });
        vm.revisionPerfiles.observe(getViewLifecycleOwner(),n->{
            chips.notifyDataSetChanged();
            if(vm.perfil!=null)ui.chips.scrollToPosition(vm.perfiles.indexOf(vm.perfil));
        });
        vm.cambios.observe(getViewLifecycleOwner(),t->{
            Familiar f=vm.perfil;

            ui.chips.setVisibility(f==null?View.GONE:View.VISIBLE);
            ui.ciudad.setText(vm.ciudad);
            ui.temperatura.setText(vm.temperatura==null?"— °C":String.format(Locale.getDefault(),"%.1f °C",vm.temperatura));
            ui.fuente.setText(vm.fuente);
            ui.prevision.setText(vm.prevision);
            ui.localizar.setVisibility(vm.prevision.isEmpty()?View.VISIBLE:View.GONE);
            ui.titulo.setText(f==null?"Tu primer conjunto":"Para "+f.getNombre());
            ui.consejo.setText(vm.consejo);
            ui.abrir.setText(f==null?"Crear perfil":"Ver armario  ·  "+vm.visibles().size());
            ui.votos.setVisibility(f!=null&&f.aprendizaje&&vm.temperatura!=null?View.VISIBLE:View.GONE);
            ui.chat.setVisibility(f==null?View.GONE:View.VISIBLE);
        });
    }
}
