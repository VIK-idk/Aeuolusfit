package com.example.aeuolusfit;

import android.graphics.*;
import android.widget.*;
import android.util.Base64;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.*;

abstract class FormularioFoto extends Formulario {
    protected ImageView foto;
    protected String imagen;
    protected boolean cambio,procesando;
    static final java.util.concurrent.ExecutorService FOTOS=java.util.concurrent.Executors.newFixedThreadPool(2);
    private File archivo;
    private final androidx.activity.result.ActivityResultLauncher<android.net.Uri> camara=
            registerForActivityResult(new ActivityResultContracts.TakePicture(),ok->{
                if(archivo==null)return;
                if(ok)procesar(android.net.Uri.fromFile(archivo));else archivo.delete();
            });
    protected void tomar(){
        try{
            File dir=new File(getCacheDir(),"capturas");
            dir.mkdirs();
            archivo=File.createTempFile("foto",".jpg",dir);
            camara.launch(androidx.core.content.FileProvider.getUriForFile(this,getPackageName()+".captura",archivo));
        }catch(Exception e){aviso("No se pudo abrir la cámara. Prueba la galería.");}
    }
    @Override protected void onCreate(android.os.Bundle b){
        super.onCreate(b);
        if(b!=null && b.containsKey("archivo"))archivo=new File(b.getString("archivo"));
        if(b!=null && b.containsKey("mini")){
            imagen=b.getString("mini");cambio=true;
            getWindow().getDecorView().post(()->{if(foto!=null){cambio=false;cargarMiniatura(imagen);cambio=true;}});
        }
    }
    @Override protected void onSaveInstanceState(android.os.Bundle b){
        super.onSaveInstanceState(b);
        if(archivo!=null)b.putString("archivo",archivo.getPath());
        if(cambio)b.putString("mini",imagen);
    }
    protected final androidx.activity.result.ActivityResultLauncher<String> elegir =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::procesar);
    private void procesar(android.net.Uri uri){
                if (uri==null) return;
                procesando=true;
                FOTOS.execute(() -> {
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
                        try(InputStream in=getContentResolver().openInputStream(uri)){
                            int o=new android.media.ExifInterface(in).getAttributeInt("Orientation",1);
                            Matrix m=new Matrix();m.postRotate(o==6?90:o==8?270:o==3?180:0);
                            original=Bitmap.createBitmap(original,0,0,original.getWidth(),original.getHeight(),m,true);
                        }catch(IOException ignored){}
                        Bitmap mini=android.media.ThumbnailUtils.extractThumbnail(original,256,256);
                        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                        mini.compress(Bitmap.CompressFormat.JPEG,82,bytes);
                        String encoded=Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
                        runOnUiThread(() -> { imagen=encoded; cambio=true; mostrarFoto(mini); });
                    } catch(Exception e) { runOnUiThread(()->aviso("No se pudo leer la imagen")); }
                finally {
                        if("file".equals(uri.getScheme())&&archivo!=null)archivo.delete();
                        runOnUiThread(()->procesando=false);
                    }
                });
    }


    protected void mostrarFoto(Bitmap bitmap){foto.setImageBitmap(bitmap);}

    protected void cargarMiniatura(String str) {
        if (str==null || str.isEmpty() || cambio) return;
        try {
            byte[] data=Base64.decode(str, Base64.DEFAULT);
            mostrarFoto(BitmapFactory.decodeByteArray(data,0,data.length));
        } catch (IllegalArgumentException ex) { aviso("Imagen no disponible"); }
    }
}
