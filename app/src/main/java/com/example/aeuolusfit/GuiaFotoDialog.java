package com.example.aeuolusfit;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

public class GuiaFotoDialog extends DialogFragment {
    @NonNull @Override public Dialog onCreateDialog(Bundle saved){
        return new AlertDialog.Builder(requireContext())
                .setView(R.layout.guia_foto)
                .setPositiveButton(android.R.string.ok,null).create();
    }
}
