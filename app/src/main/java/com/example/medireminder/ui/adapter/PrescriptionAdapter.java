package com.example.medireminder.ui.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.content.ContextCompat;
import com.example.medireminder.R;
import com.example.medireminder.data.dao.PrescriptionDrugDao;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.VH> {
    public interface OnItemClick { void onItemClick(int uid); void onTakeClick(int uid); void onDeleteClick(int uid); }
    private final OnItemClick listener;
    private List<PrescriptionDrugDao.PrescriptionWithTerm> items = new ArrayList<>();

    public PrescriptionAdapter(OnItemClick l) { this.listener = l; }
    public void submit(List<PrescriptionDrugDao.PrescriptionWithTerm> list) { items = list == null ? new ArrayList<>() : list; notifyDataSetChanged(); }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int position) {
        PrescriptionDrugDao.PrescriptionWithTerm p = items.get(position);
        h.tvTitle.setText(p.shortName);
        h.tvSubtitle.setText("uid: " + p.uid);
        h.tvChip.setText(p.termLabel);
        final boolean taken = p.hasReceivedToday;
        h.btnTake.setText(taken ? "Taken \u2713" : "Take");
        h.btnTake.setEnabled(!taken);

        // Style A: green solid for Taken; blue solid for Take
        int blue = ContextCompat.getColor(h.itemView.getContext(), R.color.metallic_blue);
        int green = ContextCompat.getColor(h.itemView.getContext(), R.color.taken_green);
        h.btnTake.setStrokeWidth(0);
        h.btnTake.setStrokeColor(null);
        if (taken) {
            h.btnTake.setBackgroundTintList(ColorStateList.valueOf(green));
            h.btnTake.setTextColor(android.graphics.Color.WHITE);
        } else {
            h.btnTake.setBackgroundTintList(ColorStateList.valueOf(blue));
            h.btnTake.setTextColor(android.graphics.Color.WHITE);
        }

        h.itemView.setOnClickListener(v -> listener.onItemClick(p.uid));
        h.btnTake.setOnClickListener(v -> listener.onTakeClick(p.uid));
        if (h.btnDelete != null) {
            h.btnDelete.setOnClickListener(v -> listener.onDeleteClick(p.uid));
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSubtitle, tvChip; MaterialButton btnTake, btnDelete;
        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvChip = itemView.findViewById(R.id.tvChip);
            btnTake = itemView.findViewById(R.id.btnTake);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
