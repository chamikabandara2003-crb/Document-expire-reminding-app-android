package com.example.documentexpiryreminder;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(Document doc);
    }

    private final List<Document> items = new ArrayList<>();
    private final OnItemClick listener;

    public DocumentAdapter(OnItemClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Document> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    private String iconFor(String category) {
        switch (category) {
            case "Passport":
                return "\uD83D\uDEC2";
            case "ID Card":
                return "\uD83C\uDD94";
            case "Driving License":
                return "\uD83D\uDE97";
            case "Insurance":
                return "\uD83D\uDEE1";
            case "Certificate":
                return "\uD83C\uDF93";
            default:
                return "\uD83D\uDCC4";
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_document, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Document doc = items.get(position);
        Status status = Utils.statusOf(doc.getExpiryDate());
        long days = Utils.daysUntil(doc.getExpiryDate());

        int color;
        int background;
        switch (status) {
            case VALID:
                color = Color.parseColor("#2E9E5B");
                background = Color.parseColor("#E6F6EC");
                break;
            case EXPIRING:
                color = Color.parseColor("#E69A1C");
                background = Color.parseColor("#FDF3DF");
                break;
            default:
                color = Color.parseColor("#D64545");
                background = Color.parseColor("#FBE9E9");
                break;
        }

        holder.textName.setText(doc.getName());
        holder.textCategory.setText(doc.getCategory());
        holder.textIcon.setText(iconFor(doc.getCategory()));
        holder.cardIcon.setCardBackgroundColor(background);
        holder.textStatus.setText("\u25CF " + status.getLabel());
        holder.textStatus.setTextColor(color);
        holder.textExpiry.setText("Expires " + doc.getExpiryDate());
        holder.cardDays.setCardBackgroundColor(background);

        holder.textDaysBig.setTextColor(color);
        holder.textDaysSmall.setTextColor(color);
        if (days == 0) {
            holder.textDaysBig.setTextSize(16);
            holder.textDaysBig.setText("Today");
            holder.textDaysSmall.setText("");
        } else {
            long shown = Math.abs(days);
            holder.textDaysBig.setTextSize(24);
            holder.textDaysBig.setText(String.valueOf(shown));
            if (days < 0) {
                holder.textDaysSmall.setText("days ago");
            } else {
                holder.textDaysSmall.setText(shown == 1 ? "day left" : "days left");
            }
        }

        holder.itemView.setOnClickListener(view -> listener.onItemClick(doc));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final MaterialCardView cardIcon;
        final MaterialCardView cardDays;
        final TextView textIcon;
        final TextView textName;
        final TextView textCategory;
        final TextView textStatus;
        final TextView textExpiry;
        final TextView textDaysBig;
        final TextView textDaysSmall;

        Holder(View view) {
            super(view);
            cardIcon = view.findViewById(R.id.cardIcon);
            cardDays = view.findViewById(R.id.cardDays);
            textIcon = view.findViewById(R.id.textIcon);
            textName = view.findViewById(R.id.textName);
            textCategory = view.findViewById(R.id.textCategory);
            textStatus = view.findViewById(R.id.textStatus);
            textExpiry = view.findViewById(R.id.textExpiry);
            textDaysBig = view.findViewById(R.id.textDaysBig);
            textDaysSmall = view.findViewById(R.id.textDaysSmall);
        }
    }
}