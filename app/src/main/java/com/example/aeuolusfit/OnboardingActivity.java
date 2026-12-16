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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

public class OnboardingActivity extends Formulario {
    private ActivityOnboardingBinding ui;
    private int pagina;
    private boolean repetir;
    private final String[] titulos={"Tu día, de un vistazo","Un armario para todos","A tu medida"};
    private final String[] textos={
        "Hoy combina el sensor de casa con la previsión de tu municipio. Si pasa más de una hora sin lecturas, verás la temperatura prevista por AEMET.",
        "Añade prendas con la cámara o la galería. Elige un perfil o compártelas. En Hogar puedes vincular el prototipo y comprobar sus sensores.",
        "Elige cómo sueles sentir la temperatura. En Hoy podrás afinar tu perfil con Frío, Cómodo o Calor."};
    @Override protected void onCreate(Bundle estado){
        super.onCreate(estado);
        String uid=FirebaseAuth.getInstance().getUid();
        if(uid==null){finish();return;}
        ui=ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(ui.getRoot());
        repetir=getIntent().getBooleanExtra("repetir",false);
        if(estado!=null)pagina=estado.getInt("pagina");
        prepararCiudad();
        ui.uso.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Personal","Familiar"}));
        ui.grados.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int i,boolean user){valor();}
        });
        ui.atras.setOnClickListener(v->{pagina--;mostrar();});
        ui.seguir.setOnClickListener(v->{
            if(pagina<2){pagina++;mostrar();return;}
            if(repetir){finish();return;}
            Map<String,Object> d=new HashMap<>();
            try{
                int edad=Integer.parseInt(ui.edad.getText().toString());
                if(edad<1||edad>120)throw new NumberFormatException();
                d.put("edad",edad);
            }catch(NumberFormatException e){ui.edad.setError("Introduce una edad entre 1 y 120");return;}
            if(!guardarCiudad(d))return;
            int ajuste=ui.grados.getProgress()-10;
            d.put("sensacionTermica",ajuste<0?"Suele tener frío":ajuste>0?"Suele tener calor":"Neutra");
            d.put("tipoUsoArmario",ui.uso.getSelectedItemPosition()==0?"personal":"familiar");
            d.put("onboardingCompletado",true);
            ui.seguir.setEnabled(false);
            FirebaseFirestore.getInstance().collection("usuarios").document(uid).set(d,SetOptions.merge())
                    .addOnSuccessListener(this,x->{
                        startActivity(new Intent(this,MainActivity.class).putExtra("primerPerfil",true)
                            .putExtra("ajuste",(double)ajuste).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
                        finish();
                    }).addOnFailureListener(this,e->{ui.seguir.setEnabled(true);aviso("No se pudo guardar. Reintenta con conexión.");});
        });
        mostrar();
    }
    private void valor(){ui.valor.setText(String.format(Locale.getDefault(),"%+d °C",ui.grados.getProgress()-10));}
    private void mostrar(){
        ui.paso.setText("AEOLUSFIT     /     0"+(pagina+1)+"   DE   03");
        ui.titulo.setText(titulos[pagina]);
        ui.detalle.setText(textos[pagina]);
        ui.portada.setImageResource(pagina==0?R.drawable.paisaje:pagina==1?R.drawable.conjunto:R.drawable.punto);
        ui.portada.setVisibility(pagina==2&&!repetir?View.GONE:View.VISIBLE);
        ui.datos.setVisibility(pagina==2&&!repetir?View.VISIBLE:View.GONE);
        ui.atras.setVisibility(pagina==0?View.GONE:View.VISIBLE);
        ui.seguir.setText(pagina==2?(repetir?"Terminar":"Crear mi perfil"):"Continuar");
        ui.getRoot().scrollTo(0,0);
        valor();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("pagina",pagina);}
}
