package com.example.aeuolusfit;

import android.view.*;
import android.widget.ImageView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.example.aeuolusfit.databinding.FotoHoyBinding;
import java.text.SimpleDateFormat;
import java.util.*;

final class PanelFoto {
    private final Fragment fragmento;
    private final FotoHoyBinding ui;
    private final HoyViewModel vm;
    private AlertDialog dialogo;
    private String perfilAnterior,ultimaFoto;
    private com.google.android.material.snackbar.Snackbar avisoFoto;
    PanelFoto(Fragment f,FotoHoyBinding ui,HoyViewModel vm){
        fragmento=f;
        this.ui=ui;
        this.vm=vm;
        ui.ayudaFoto.setOnClickListener(v->
            new GuiaFotoDialog().show(f.getChildFragmentManager(),"guiaFoto"));
        ui.reintentarFoto.setOnClickListener(v->vm.fotoHoy.reintentar());
        vm.revisionPerfiles.observe(f.getViewLifecycleOwner(),n->{
            ui.getRoot().setVisibility(vm.perfil==null?View.GONE:View.VISIBLE);
            if(vm.perfil!=null)ui.tituloFoto.setText(f.getString(R.string.foto_titulo,vm.perfil.getNombre()));
        });
        vm.fotoHoy.observe(f.getViewLifecycleOwner(),this::mostrar);
    }
    void cerrar(){
        if(avisoFoto!=null)avisoFoto.dismiss();
        avisoFoto=null;
        if(dialogo!=null)dialogo.dismiss();
        dialogo=null;
        if(fragmento.getActivity()!=null)
            fragmento.requireActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private void mostrar(FotoHoy.Estado estado){
        cerrar();
        boolean hay=estado!=null&&estado.foto!=null;
        ui.imagenHoy.setImageDrawable(null);
        ui.imagenHoy.setVisibility(hay?View.VISIBLE:View.GONE);
        ui.borrarFoto.setVisibility(hay?View.VISIBLE:View.GONE);
        String perfil=vm.perfil==null?null:vm.perfil.getId();
        if(!Objects.equals(perfilAnterior,perfil)){
            perfilAnterior=perfil;
            ultimaFoto=null;
        }
        boolean vacia=estado!=null&&estado.mensaje==R.string.foto_vacia;
        if(vacia)ultimaFoto="";
        ui.pistaCamara.setVisibility(vacia?View.VISIBLE:View.GONE);
        ui.reintentarFoto.setVisibility(estado!=null&&estado.mensaje==R.string.foto_error?View.VISIBLE:View.GONE);
        ui.ayudaFoto.setText(hay?R.string.foto_repetir:R.string.foto_ayuda);
        ui.confirmarFoto.setVisibility(hay&&!estado.confirmada?View.VISIBLE:View.GONE);
        ui.imagenHoy.setOnClickListener(null);
        ui.confirmarFoto.setOnClickListener(null);
        ui.borrarFoto.setOnClickListener(null);
        if(!hay){
            ui.estadoFoto.setText(estado==null?R.string.foto_cargando:estado.mensaje);
            return;
        }
        fragmento.requireActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        String hora=new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(estado.fecha));
        ui.estadoFoto.setText(fragmento.getString(estado.confirmada?R.string.foto_ok:R.string.foto_pendiente,hora));
        ui.imagenHoy.setImageBitmap(estado.foto);
        if(ultimaFoto!=null&&!ultimaFoto.equals(estado.id)&&!estado.confirmada
                &&fragmento.isResumed()&&vm.perfil!=null){
            androidx.fragment.app.Fragment guia=fragmento.getChildFragmentManager().findFragmentByTag("guiaFoto");
            if(guia instanceof GuiaFotoDialog)((GuiaFotoDialog)guia).dismissAllowingStateLoss();
            avisoFoto=com.google.android.material.snackbar.Snackbar.make(fragmento.requireView(),
                    fragmento.getString(R.string.foto_recibida,vm.perfil.getNombre()),
                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG);
            avisoFoto.setAnchorView(fragmento.requireActivity().findViewById(R.id.tabs));
            avisoFoto.setAction(R.string.foto_ver,v->{
                android.widget.ScrollView scroll=(android.widget.ScrollView)fragmento.requireView();
                scroll.smoothScrollTo(0,ui.getRoot().getTop());
            }).show();
        }
        ultimaFoto=estado.id;
        ui.imagenHoy.setOnClickListener(v->{
            ImageView img=(ImageView)fragmento.getLayoutInflater().inflate(R.layout.foto_ampliada,null);
            img.setImageBitmap(estado.foto);
            dialogo=new AlertDialog.Builder(v.getContext()).setView(img)
                    .setPositiveButton(android.R.string.ok,null).create();
            dialogo.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            dialogo.show();
        });
        ui.confirmarFoto.setOnClickListener(v->preguntar(estado,false));
        ui.borrarFoto.setOnClickListener(v->preguntar(estado,true));
    }
    private void preguntar(FotoHoy.Estado estado,boolean borrar){
        if(vm.perfil==null)return;
        int accion=borrar?R.string.foto_borrar:R.string.foto_confirmar;
        dialogo=new AlertDialog.Builder(fragmento.requireContext()).setTitle(accion)
                .setMessage(borrar?fragmento.getString(R.string.foto_borrado):
                    fragmento.getString(R.string.foto_validar,vm.perfil.getNombre()))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(accion,(d,i)->vm.fotoHoy.cambiar(estado,borrar,vm.aviso)).show();
    }
}
