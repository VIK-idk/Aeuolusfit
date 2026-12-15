package com.example.aeuolusfit;

import android.os.Bundle;
import android.content.*;
import android.widget.*;
import android.graphics.*;
import android.text.InputType;
import android.util.Base64;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.*;
import java.io.*;
import java.util.*;

public class MiPerfilActivity extends Formulario {
    private ImageView foto;
    private String imagen;
    private boolean cambio;
    private final androidx.activity.result.ActivityResultLauncher<String> elegir =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri==null) return;
                new Thread(() -> {
                    try {
                        BitmapFactory.Options opts=new BitmapFactory.Options();
                        opts.inJustDecodeBounds=true;
                        try (InputStream in=getContentResolver().openInputStream(uri)) {
                            BitmapFactory.decodeStream(in,null,opts);
                        }
                        opts.inSampleSize=1;
                        while (Math.max(opts.outHeight,opts.outWidth)/opts.inSampleSize>768) opts.inSampleSize*=2;
                        opts.inJustDecodeBounds=false;
                        Bitmap original;
                        try (InputStream in=getContentResolver().openInputStream(uri)) {
                            original=BitmapFactory.decodeStream(in,null,opts);
                        }
                        Bitmap mini=android.media.ThumbnailUtils.extractThumbnail(original,256,256);
                        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                        mini.compress(Bitmap.CompressFormat.JPEG,82,bytes);
                        String encoded=Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
                        runOnUiThread(() -> { imagen=encoded; cambio=true; foto.setImageBitmap(mini); });
                    } catch(Exception e) { runOnUiThread(()->aviso("No se pudo leer la imagen")); }
                }).start();
            });

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FirebaseAuth auth=FirebaseAuth.getInstance();
        FirebaseUser u=auth.getCurrentUser();
        if (u==null) { finish(); return; }
        String uid=u.getUid();
        DocumentReference ref=FirebaseFirestore.getInstance().collection("usuarios").document(uid);
        iniciar("Cuenta y ajustes");
        foto=new ImageView(this);
        foto.setImageResource(android.R.drawable.ic_menu_myplaces);
        foto.setContentDescription("Foto de cuenta");
        panel.addView(foto,new LinearLayout.LayoutParams(-1,dp(100)));
        boton("Elegir foto",v->elegir.launch("image/*"));
        texto(Objects.toString(u.getEmail(),"Sin correo"),16);
        EditText nombre=campo("Nombre",InputType.TYPE_CLASS_TEXT);
        EditText tel=campo("Teléfono de contacto",InputType.TYPE_CLASS_PHONE);
        EditText edad=campo("Edad",InputType.TYPE_CLASS_NUMBER);
        EditText ciudad=campo("Localidad",InputType.TYPE_CLASS_TEXT);
        Button guardar=boton("Guardar cambios",v->{
            String n=nombre.getText().toString().trim(), t=tel.getText().toString().trim();
            if (n.isEmpty()) { nombre.setError("Escribe tu nombre"); return; }
            if (!t.isEmpty() && !android.util.Patterns.PHONE.matcher(t).matches()) { tel.setError("Revisa el teléfono"); return; }
            Map<String,Object> datos=new HashMap<>();
            datos.put("nombre",n);
            datos.put("telefono",t);
            datos.put("localidad",ciudad.getText().toString().trim());
            try {
                int anios=Integer.parseInt(edad.getText().toString());
                if (anios<1 || anios>120) throw new NumberFormatException();
                datos.put("edad",anios);
            } catch(NumberFormatException e) { edad.setError("Introduce una edad entre 1 y 120"); return; }
            if (cambio) datos.put("fotoMiniatura",imagen);
            ref.set(datos,SetOptions.merge()).addOnSuccessListener(this,x->{
                if (cambio) getSharedPreferences("miniaturas",MODE_PRIVATE).edit().putString(uid,imagen).apply();
                aviso("Cuenta actualizada");
            })
                    .addOnFailureListener(this,e->aviso("No se pudo guardar la cuenta"));
        });
        guardar.setEnabled(false);
        ref.get().addOnSuccessListener(this,d->{
            nombre.setText(Objects.toString(d.getString("nombre"),u.getDisplayName()));
            tel.setText(d.getString("telefono"));
            ciudad.setText(d.getString("localidad"));
            edad.setText(Objects.toString(d.get("edad"),""));
            if (!cambio && d.getString("fotoMiniatura")!=null) {
                try {
                    byte[] bytes=Base64.decode(d.getString("fotoMiniatura"),Base64.DEFAULT);
                    foto.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));
                    getSharedPreferences("miniaturas",MODE_PRIVATE).edit().putString(uid,d.getString("fotoMiniatura")).apply();
                } catch(IllegalArgumentException ignored) {}
            }
            guardar.setEnabled(true);
        }).addOnFailureListener(this,e->aviso("No se pudo cargar la cuenta"));
        boolean clave=false;
        for (UserInfo proveedor:u.getProviderData()) if ("password".equals(proveedor.getProviderId())) clave=true;
        if (clave && u.getEmail()!=null) boton("Cambiar contraseña",v->new AlertDialog.Builder(this)
                .setTitle("Cambiar contraseña").setMessage("Enviaremos un enlace a "+u.getEmail())
                .setNegativeButton("Cancelar",null).setPositiveButton("Enviar",(d,i)->
                        auth.sendPasswordResetEmail(u.getEmail()).addOnSuccessListener(this,x->aviso("Revisa tu correo"))
                                .addOnFailureListener(this,e->aviso("No se pudo enviar el enlace"))).show());
        else texto("Gestiona tu contraseña desde tu proveedor de inicio de sesión.",14);
        texto("Notificaciones",23);
        texto("Elige qué avisos quieres recibir en este móvil.",15);
        for (int i=0;i<Avisos.tipos.length;i++) {
            String tipo=Avisos.tipos[i];
            androidx.appcompat.widget.SwitchCompat s=new androidx.appcompat.widget.SwitchCompat(this);
            s.setText(Avisos.nombres[i]);
            s.setTextColor(0xff304331);
            s.setMinHeight(dp(50));
            s.setChecked(Avisos.prefs(this,uid).getBoolean(tipo,true));
            s.setOnCheckedChangeListener((btn,valor)->{
                Avisos.prefs(this,uid).edit().putBoolean(tipo,valor).apply();
                Avisos.registrar(this);
            });
            panel.addView(s);
        }
        boton("Permisos de notificación",v->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+getPackageName()))));
        texto("Ayuda",23);
        boton("Repetir bienvenida",v->startActivity(new Intent(this,OnboardingActivity.class).putExtra("repetir",true)));
        boton("Acerca de AeolusFit",v->new AlertDialog.Builder(this).setView(R.layout.dialog_acerca_de).show());
        boton("Cerrar sesión",v->{
            Avisos.movil(this,uid).delete();
            getSharedPreferences("miniaturas",MODE_PRIVATE).edit().remove(uid).apply();
            getSystemService(android.app.NotificationManager.class).cancelAll();
            auth.signOut();
            startActivity(new Intent(this,LoginActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        });
    }
}
