package com.example.aeuolusfit;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private final String[] nombresPestanas = new String[]{"Hoy", "Armario", "Perfiles", "Hogar"};
    private final int[] iconosPestanas = new int[]{
            R.drawable.nav_hoy, R.drawable.nav_armario, R.drawable.nav_perfiles, R.drawable.nav_hogar
    };

    // Notificaciones
    private final ActivityResultLauncher<String[]> requestPermissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
                Boolean notif = permissions.getOrDefault(android.Manifest.permission.POST_NOTIFICATIONS, false);
                if (Boolean.FALSE.equals(notif)) {
                    Toast.makeText(this, "Sin notificaciones no recibirás avisos de tu armario", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            irAlLogin();
            return;
        }

        DatosInicialesFirestore.migrar(currentUser.getUid());
        Avisos.registrar(this);

        // Configurar Pestañas con ViewPager2
        ViewPager2 viewPager = findViewById(R.id.viewpager);
        viewPager.setAdapter(new MiPagerAdapter(this));

        TabLayout tabs = findViewById(R.id.tabs);
        new TabLayoutMediator(tabs, viewPager, (tab, position) -> {
            tab.setText(nombresPestanas[position]);
            tab.setIcon(iconosPestanas[position]);
        }).attach();

        // Configurar botón de Perfil de la cabecera usando MaterialCardView
        MaterialCardView btnPerfilTop = findViewById(R.id.btnPerfilTop);
        if (btnPerfilTop != null) {
            btnPerfilTop.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, MiPerfilActivity.class));
            });
        }


        if (getIntent().getBooleanExtra("primerPerfil",false)) {
            getIntent().removeExtra("primerPerfil");
            viewPager.setCurrentItem(2,false);
            primerPerfil.launch(new Intent(this,EditarPerfilActivity.class)
                    .putExtra("ajuste",getIntent().getDoubleExtra("ajuste",0))
                    .putExtra("nombre",currentUser.getDisplayName()));
        } else solicitarPermisosNecesarios();
    }

    private final ActivityResultLauncher<Intent> primerPerfil=registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),result->solicitarPermisosNecesarios());

    @Override protected void onResume() {
        super.onResume();
        if (auth==null || auth.getUid()==null) return;
        android.widget.ImageView foto=findViewById(R.id.fotoCabecera);
        String mini=getSharedPreferences("miniaturas",MODE_PRIVATE).getString(auth.getUid(),null);
        android.graphics.Bitmap imagen = null;
        if (mini != null) {
            try {
                byte[] datos = android.util.Base64.decode(mini, android.util.Base64.DEFAULT);
                imagen = android.graphics.BitmapFactory.decodeByteArray(datos, 0, datos.length);
            } catch (IllegalArgumentException ignored) {
                // Una miniatura inválida se sustituye por el icono de cuenta.
            }
        }
        if (imagen == null) {
            foto.setPadding(6, 6, 6, 6);
            foto.setImageResource(android.R.drawable.ic_menu_myplaces);
            foto.setColorFilter(ContextCompat.getColor(this, R.color.leaf));
        } else {
            foto.setPadding(0, 0, 0, 0);
            foto.clearColorFilter();
            androidx.core.widget.ImageViewCompat.setImageTintList(foto, null);
            foto.setImageBitmap(imagen);
        }
    }

    private void solicitarPermisosNecesarios() {
        List<String> permisos = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                permisos.add(android.Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (!permisos.isEmpty() && !getPreferences(MODE_PRIVATE).getBoolean("avisoPermisoSolicitado",false)) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("avisoPermisoSolicitado",true).apply();
            requestPermissionsLauncher.launch(permisos.toArray(new String[0]));
        }
    }

    // Adaptador de pestañas
    public static class MiPagerAdapter extends FragmentStateAdapter {
        public MiPagerAdapter(FragmentActivity activity) {
            super(activity);
        }

        @Override
        public int getItemCount() {
            return 4;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0: return new HoyFragment();
                case 1: return new CatalogoFragment();
                case 2: return new FamiliaFragment();
                case 3: return new ArmarioFragment();
                default: return new HoyFragment();
            }
        }
    }

    private void irAlLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}