package com.example.aeuolusfit;

import android.graphics.*;
import android.widget.*;
import android.util.Base64;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.*;

abstract class FormularioFoto extends Formulario {
    protected ImageView foto;
    protected String imagen;
    protected boolean cambio;
    protected final androidx.activity.result.ActivityResultLauncher<String> elegir =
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


    protected void cargarMiniatura(String str) {
        if (str==null || cambio) return;
        try {
            byte[] data=Base64.decode(str, Base64.DEFAULT);
            foto.setImageBitmap(BitmapFactory.decodeByteArray(data,0,data.length));
        } catch (IllegalArgumentException ex) { aviso("Imagen no disponible"); }
    }
}
