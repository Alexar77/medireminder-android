package com.example.medireminder.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.medireminder.R;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.export.ExportUtils;
import androidx.work.WorkManager;
import androidx.work.OneTimeWorkRequest;

public class PrescriptionDetailActivity extends AppCompatActivity {
    private AppDatabase db;
    private int uid;
    private PrescriptionDrug drug;
    private TextView tvAll;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_detail);
        db = AppDatabase.getInstance(getApplicationContext());
        tvAll = findViewById(R.id.tvAllFields);
        uid = getIntent().getIntExtra("uid", -1);
        if (uid <= 0) { Toast.makeText(this, "Invalid ID", Toast.LENGTH_SHORT).show(); finish(); return; }
        load();

    Button btnTaken = findViewById(R.id.btnMarkTaken);
    Button btnMap = findViewById(R.id.btnOpenMap);

        btnTaken.setOnClickListener(v -> {
            if (drug == null) return;
            drug.lastDateReceived = ExportUtils.todayIso();
            drug.hasReceivedToday = true;
            db.prescriptionDrugDao().update(drug);
            Toast.makeText(this, "Marked as taken today", Toast.LENGTH_SHORT).show();
            WorkManager.getInstance(this).enqueue(new OneTimeWorkRequest.Builder(com.example.medireminder.worker.PrescriptionUpdateWorker.class).build());
            load();
        });
        btnMap.setOnClickListener(v -> {
            if (drug == null) return;
            if (drug.doctorLocation == null || drug.doctorLocation.trim().isEmpty()) {
                Toast.makeText(this, "No doctor location", Toast.LENGTH_SHORT).show();
                return;
            }
            String q = Uri.encode(drug.doctorLocation);
            Uri gmmIntentUri = Uri.parse("geo:0,0?q=" + q);
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            try {
                startActivity(mapIntent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "No maps app installed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void load() {
        drug = db.prescriptionDrugDao().getByIdSync(uid);
        if (drug == null) { tvAll.setText("Prescription not found"); return; }
        String txt = ""
                + "uid: " + drug.uid + "\n"
                + "shortName: " + n(drug.shortName) + "\n"
                + "description: " + n(drug.description) + "\n"
                + "startDate: " + n(drug.startDate) + "\n"
                + "endDate: " + n(drug.endDate) + "\n"
                + "timeTermId: " + drug.timeTermId + "\n"
                + "doctorName: " + n(drug.doctorName) + "\n"
                + "doctorLocation: " + n(drug.doctorLocation) + "\n"
                + "isActive: " + drug.isActive + "\n"
                + "lastDateReceived: " + n(drug.lastDateReceived) + "\n"
                + "hasReceivedToday: " + drug.hasReceivedToday + "\n";
        tvAll.setText(txt.replace("\n", System.getProperty("line.separator")));
    }
    private String n(String s) { return s == null ? "null" : s; }
}
