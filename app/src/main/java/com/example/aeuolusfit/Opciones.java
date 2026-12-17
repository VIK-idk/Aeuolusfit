package com.example.aeuolusfit;

import android.content.Context;
import android.widget.ArrayAdapter;
import java.util.Arrays;
import java.util.List;

final class Opciones<T> extends ArrayAdapter<T> {
    Opciones(Context contexto, List<T> valores) {
        super(contexto, R.layout.valor_desplegable, valores);
        setDropDownViewResource(R.layout.opcion_desplegable);
    }

    Opciones(Context contexto, T[] valores) {
        this(contexto, Arrays.asList(valores));
    }
}
