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

public class MiPerfilActivity extends FormularioFoto {
    private EditText[] campos;
    private String[] datosGuardados;
    private boolean guardando;

    private String[] valores() {
        String[] datos = new String[campos.length];
        for (int i = 0; i < campos.length; i++) datos[i] = campos[i].getText().toString().trim();
        return datos;
    }

    private boolean hayCambios() {
        return datosGuardados != null && (cambio || !Arrays.equals(datosGuardados, valores()));
    }

    private void actualizarBarra() {
        android.view.View barra = findViewById(R.id.barraGuardar);
        barra.setVisibility(hayCambios() || guardando ? android.view.View.VISIBLE : android.view.View.GONE);
        findViewById(R.id.guardar).setEnabled(!guardando);
    }

    @Override protected void mostrarFoto(Bitmap bitmap) {
        super.mostrarFoto(bitmap);
        if (campos != null) actualizarBarra();
    }

    private void abrirDatos() {
        mostrarSeccion(findViewById(R.id.filaPerfil), findViewById(R.id.seccionPerfil), true);
    }

    private static final int[] FILAS = {R.id.filaPerfil, R.id.filaTema, R.id.filaAcceso, R.id.filaAvisos, R.id.filaAyuda};
    private static final int[] SECCIONES = {R.id.seccionPerfil, R.id.seccionTema, R.id.seccionAcceso, R.id.seccionAvisos, R.id.seccionAyuda};
    private final androidx.activity.result.ActivityResultLauncher<String> avisosPermiso =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                if (concedido) Avisos.registrar(this);
            });
    private void configurarSecciones(Bundle estado) {
        for (int i = 0; i < FILAS.length; i++) {
            android.view.View seccion = findViewById(SECCIONES[i]);
            com.google.android.material.button.MaterialButton fila = findViewById(FILAS[i]);
            String clave = "seccion" + i;
            fila.setOnClickListener(v -> mostrarSeccion(fila, seccion, seccion.getVisibility() != android.view.View.VISIBLE));
            mostrarSeccion(fila, seccion, estado != null ? estado.getBoolean(clave) : i == 0 && getIntent().getBooleanExtra("abrirUbicacion", false));
        }
    }

    private void mostrarSeccion(com.google.android.material.button.MaterialButton fila, android.view.View seccion, boolean abierta) {
        seccion.setVisibility(abierta ? android.view.View.VISIBLE : android.view.View.GONE);
        androidx.core.view.ViewCompat.setStateDescription(fila, abierta ? "Expandida" : "Contraída");
        fila.setIconResource(abierta ? R.drawable.ic_volver : R.drawable.ic_siguiente);
    }

    @Override protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putStringArray("datosGuardados", datosGuardados);
        for (int i = 0; i < SECCIONES.length; i++) {
            estado.putBoolean("seccion" + i, findViewById(SECCIONES[i]).getVisibility() == android.view.View.VISIBLE);
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FirebaseAuth auth=FirebaseAuth.getInstance();
        FirebaseUser u=auth.getCurrentUser();
        if (u==null) { finish(); return; }
        String uid=u.getUid();
        DocumentReference ref=FirebaseFirestore.getInstance().collection("usuarios").document(uid);
        iniciar(R.layout.cuenta,"Cuenta y ajustes");
        configurarSecciones(b);
        foto=findViewById(R.id.foto);
        accion(R.id.galeria,v->elegir.launch("image/*"));
        ((TextView)findViewById(R.id.correo)).setText(Objects.toString(u.getEmail(),"Sin correo"));
        EditText nombre=findViewById(R.id.nombre),tel=findViewById(R.id.tel),edad=findViewById(R.id.edad);
        AutoCompleteTextView ciudad=prepararCiudad();
        campos = new EditText[]{nombre, tel, edad, ciudad};
        if (b != null) datosGuardados = b.getStringArray("datosGuardados");
        android.text.TextWatcher cambios = new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { actualizarBarra(); }
            public void afterTextChanged(android.text.Editable editable) {}
        };
        for (EditText campo : campos) campo.addTextChangedListener(cambios);
        Spinner modo=findViewById(R.id.modo);
        SharedPreferences prefs=getSharedPreferences("aspecto",0);
        modo.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Sistema","Claro","Oscuro"}));
        modo.setSelection(prefs.getInt("modo",0));
        modo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> v){}
            public void onItemSelected(AdapterView<?> v,android.view.View item,int pos,long id){
                if(pos==prefs.getInt("modo",0))return;
                prefs.edit().putInt("modo",pos).apply();
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(Aplicacion.MODOS[pos]);
            }
        });
        Button guardar=accion(R.id.guardar,v->{
            if (!hayCambios() || guardando) return;
            abrirDatos();
            String n=nombre.getText().toString().trim(), t=tel.getText().toString().trim();
            if (n.isEmpty()) { nombre.setError("Escribe tu nombre"); return; }
            if (!t.isEmpty() && !android.util.Patterns.PHONE.matcher(t).matches()) { tel.setError("Revisa el teléfono"); return; }
            Map<String,Object> datos=new HashMap<>();
            datos.put("nombre",n);
            datos.put("telefono",t);
            if(procesando){aviso("Procesando fotografía…");return;}
            if(!guardarCiudad(datos))return;
            try {
                int anios=Integer.parseInt(edad.getText().toString());
                if (anios<1 || anios>120) throw new NumberFormatException();
                datos.put("edad",anios);
            } catch(NumberFormatException e) { edad.setError("Introduce una edad entre 1 y 120"); return; }
            String[] enviados = valores();
            String fotoEnviada = cambio ? imagen : null;
            if (fotoEnviada != null) datos.put("fotoMiniatura",fotoEnviada);
            guardando = true;
            actualizarBarra();
            ref.set(datos,SetOptions.merge()).addOnSuccessListener(this,x->{
                datosGuardados = enviados;
                if (fotoEnviada != null) {
                    getSharedPreferences("miniaturas", MODE_PRIVATE).edit().putString(uid, fotoEnviada).apply();
                    if (Objects.equals(imagen, fotoEnviada)) cambio = false;
                }
                guardando = false;
                actualizarBarra();
                aviso("Cuenta actualizada");
            })
                    .addOnFailureListener(this,e->{guardando = false; actualizarBarra(); aviso("No se pudo guardar la cuenta");});
        });
        findViewById(R.id.galeria).setEnabled(false);
        ref.get().addOnSuccessListener(this,d->{
            if(datosGuardados==null){
                nombre.setText(Objects.toString(d.getString("nombre"),u.getDisplayName()));
                tel.setText(d.getString("telefono"));
                ciudad.setText(d.getString("localidad"),false);
                edad.setText(Objects.toString(d.get("edad"),""));
                datosGuardados = valores();
            }
            if (!cambio && d.getString("fotoMiniatura")!=null) {
                try {
                    byte[] bytes=Base64.decode(d.getString("fotoMiniatura"),Base64.DEFAULT);
                    foto.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));
                    getSharedPreferences("miniaturas",MODE_PRIVATE).edit().putString(uid,d.getString("fotoMiniatura")).apply();
                } catch(IllegalArgumentException ignored) {}
            }
            findViewById(R.id.galeria).setEnabled(true);
            actualizarBarra();
        }).addOnFailureListener(this,e->aviso("No se pudo cargar la cuenta"));
        boolean clave=false;
        for (UserInfo proveedor:u.getProviderData()) if ("password".equals(proveedor.getProviderId())) clave=true;
        if (clave && u.getEmail()!=null) {
            if (!u.isEmailVerified()) accion(R.id.verificar,v->u.sendEmailVerification()
                    .addOnSuccessListener(this,x->aviso("Te hemos enviado un enlace de verificación."))
                    .addOnFailureListener(this,e->aviso("No se pudo enviar el enlace. Inténtalo más tarde.")));
            accion(R.id.cambiar,v->{
                EditText nuevo=(EditText)getLayoutInflater().inflate(R.layout.correo_nuevo,null);
                new AlertDialog.Builder(this).setTitle("Verificar el nuevo correo").setView(nuevo)
                    .setNegativeButton("Cancelar",null).setPositiveButton("Enviar enlace",(d,i)->{
                        String email=nuevo.getText().toString().trim();
                        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {aviso("Correo no válido");return;}
                        u.verifyBeforeUpdateEmail(email)
                            .addOnSuccessListener(this,x->aviso("Verifica el nuevo correo y vuelve a iniciar sesión."))
                            .addOnFailureListener(this,e->aviso("Vuelve a iniciar sesión y comprueba el correo."));
                    }).show();
            });
        }
        if (clave && u.getEmail()!=null) accion(R.id.clave,v->new AlertDialog.Builder(this)
                .setTitle("Cambiar contraseña").setMessage("Enviaremos un enlace a "+u.getEmail())
                .setNegativeButton("Cancelar",null).setPositiveButton("Enviar",(d,i)->
                        auth.sendPasswordResetEmail(u.getEmail()).addOnSuccessListener(this,x->aviso("Revisa tu correo"))
                                .addOnFailureListener(this,e->aviso("No se pudo enviar el enlace"))).show());
        if(clave)findViewById(R.id.proveedor).setVisibility(android.view.View.GONE);
        int[] avisos={R.id.aviso0,R.id.aviso1,R.id.aviso2,R.id.aviso3,R.id.aviso4,R.id.aviso5};
        for (int i=0;i<Avisos.tipos.length;i++) {
            String tipo=Avisos.tipos[i];
            androidx.appcompat.widget.SwitchCompat s=findViewById(avisos[i]);
            s.setText(Avisos.nombres[i]);
            s.setChecked(Avisos.prefs(this,uid).getBoolean(tipo,true));
            s.setOnCheckedChangeListener((btn,valor)->{
                Avisos.prefs(this,uid).edit().putBoolean(tipo,valor).apply();
                Avisos.registrar(this);
            });
        }
        accion(R.id.permisos, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)) {
                avisosPermiso.launch(android.Manifest.permission.POST_NOTIFICATIONS);
            } else {
                startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
        });
        accion(R.id.permisosUbicacion, v -> startActivity(
                new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", getPackageName(), null))));
        accion(R.id.tutorial,v->startActivity(new Intent(this,OnboardingActivity.class).putExtra("repetir",true)));
        accion(R.id.acerca,v->{
            AlertDialog dialog=new AlertDialog.Builder(this).setView(R.layout.dialog_acerca_de).show();
            dialog.findViewById(R.id.btnCerrarDialog).setOnClickListener(x->dialog.dismiss());
        });
        accion(R.id.salir,v->{
            Avisos.movil(this,uid).delete();
            getSharedPreferences("miniaturas",MODE_PRIVATE).edit().remove(uid).apply();
            getSystemService(android.app.NotificationManager.class).cancelAll();
            auth.signOut();
            startActivity(new Intent(this,LoginActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        });
    }
}
