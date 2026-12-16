package com.example.aeuolusfit;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class AdaptadorPerfilesChip extends RecyclerView.Adapter<AdaptadorPerfilesChip.ViewHolder> {

    public interface OnPerfilClickListener {
        void onPerfilClick(Familiar familiar, int posicion);
    }

    private final List<Familiar> listaPerfiles;
    private OnPerfilClickListener listener;

    public AdaptadorPerfilesChip(List<Familiar> listaPerfiles) {
        this.listaPerfiles = listaPerfiles;
    }

    public void setOnPerfilClickListener(OnPerfilClickListener listener) {
        this.listener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public MaterialCardView cardChip, cardAvatar;
        public TextView tvInicialChip, tvNombreChip;

        public ViewHolder(View itemView) {
            super(itemView);
            cardChip = itemView.findViewById(R.id.cardChip);
            cardAvatar = itemView.findViewById(R.id.cardAvatar);
            tvInicialChip = itemView.findViewById(R.id.tvInicialChip);
            tvNombreChip = itemView.findViewById(R.id.tvNombreChip);
        }

        public void bind(Familiar familiar, boolean seleccionado) {
            tvInicialChip.setText(familiar.getInicial());
            try {
                cardAvatar.setCardBackgroundColor(Color.parseColor(familiar.getColorHex()));
            } catch (Exception e) {
                cardAvatar.setCardBackgroundColor(Color.parseColor("#E8CEBF"));
            }

            if (seleccionado) {
                cardChip.setCardBackgroundColor(itemView.getContext().getColor(R.color.leaf));
                cardChip.setStrokeWidth(0);
                tvNombreChip.setText(familiar.getNombre() + " ✓");
                tvNombreChip.setTextColor(itemView.getContext().getColor(R.color.onleaf));
                tvNombreChip.setTypeface(null, Typeface.BOLD);
            } else {
                cardChip.setCardBackgroundColor(itemView.getContext().getColor(R.color.paper));
                cardChip.setStrokeWidth(3);
                cardChip.setStrokeColor(Color.parseColor("#D4D6CF"));
                tvNombreChip.setText(familiar.getNombre());
                tvNombreChip.setTextColor(itemView.getContext().getColor(R.color.muted));
                tvNombreChip.setTypeface(null, Typeface.NORMAL);
            }
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_perfil_chip, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Familiar familiar = listaPerfiles.get(position);
        holder.bind(familiar, familiar.isSeleccionado());

        holder.itemView.setOnClickListener(v -> {
            int posActual = holder.getBindingAdapterPosition();
            if (posActual != RecyclerView.NO_POSITION) {
                

                if (listener != null) {
                    listener.onPerfilClick(listaPerfiles.get(posActual), posActual);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaPerfiles.size();
    }
}