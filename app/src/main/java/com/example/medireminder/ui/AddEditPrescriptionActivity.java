package com.example.medireminder.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.medireminder.R;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.data.model.TimeTerm;
import com.example.medireminder.export.ExportUtils;
import java.util.ArrayList;
import java.util.Calendar;
import androidx.work.WorkManager;
import androidx.work.OneTimeWorkRequest;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import com.google.android.material.datepicker.MaterialDatePicker;
//

public class AddEditPrescriptionActivity extends AppCompatActivity {
    private EditText etShortName, etDescription, etDoctorName, etDoctorLocation, etStartDate, etEndDate;
    private Spinner spTimeTerm;
    private AppDatabase db;
    private List<TimeTerm> terms = new ArrayList<>();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_prescription);
        db = AppDatabase.getInstance(getApplicationContext());
        etShortName = findViewById(R.id.etShortName);
        etDescription = findViewById(R.id.etDescription);
        etDoctorName = findViewById(R.id.etDoctorName);
        etDoctorLocation = findViewById(R.id.etDoctorLocation);
        etStartDate = findViewById(R.id.etStartDate);
        etEndDate = findViewById(R.id.etEndDate);
        spTimeTerm = findViewById(R.id.spTimeTerm);
        etStartDate.setText(ExportUtils.todayIso());
        etEndDate.setText(ExportUtils.shiftDaysIso(7));
        etStartDate.setOnClickListener(v -> showDatePicker(etStartDate));
        etEndDate.setOnClickListener(v -> showDatePicker(etEndDate));
        loadTerms();
        Button btnSave = findViewById(R.id.btnSave);
        btnSave.setOnClickListener(v -> save());
    }

    private void loadTerms() {
        terms = db.timeTermDao().getAllSync();
        List<String> labels = new ArrayList<>();
        for (TimeTerm t : terms) labels.add(t.label);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, labels);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spTimeTerm.setAdapter(adapter);
    }

    private void showDatePicker(EditText target) {
        MaterialDatePicker.Builder<Long> builder = MaterialDatePicker.Builder.datePicker()
                .setTheme(R.style.ThemeOverlay_MediReminder_DatePicker)
                .setTitleText("Select date");

        // Preselect the current value if valid
        String cur = target.getText().toString().trim();
        if (ExportUtils.isValidIsoDate(cur)) {
            String[] parts = cur.split("-");
            try {
                // MaterialDatePicker works with UTC midnights, not local time
                Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                c.set(Calendar.YEAR, Integer.parseInt(parts[0]));
                c.set(Calendar.MONTH, Integer.parseInt(parts[1]) - 1);
                c.set(Calendar.DAY_OF_MONTH, Integer.parseInt(parts[2]));
                c.set(Calendar.HOUR_OF_DAY, 0);
                c.set(Calendar.MINUTE, 0);
                c.set(Calendar.SECOND, 0);
                c.set(Calendar.MILLISECOND, 0);
                builder.setSelection(c.getTimeInMillis());
            } catch (Exception ignored) {}
        }

        MaterialDatePicker<Long> picker = builder.build();
        picker.addOnPositiveButtonClickListener(selection -> {
            Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            c.setTimeInMillis(selection);
            String iso = String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH)+1, c.get(Calendar.DAY_OF_MONTH));
            target.setText(iso);
        });
        picker.show(getSupportFragmentManager(), "date");
    }

    private void save() {
        String shortName = etShortName.getText().toString().trim();
        String start = etStartDate.getText().toString().trim();
        String end = etEndDate.getText().toString().trim();
        if (TextUtils.isEmpty(shortName)) { etShortName.setError("Required"); Toast.makeText(this, "Short name is required", Toast.LENGTH_SHORT).show(); return; }
        if (!ExportUtils.isValidIsoDate(start)) { etStartDate.setError("Invalid date"); Toast.makeText(this, "Start date invalid", Toast.LENGTH_SHORT).show(); return; }
        if (!ExportUtils.isValidIsoDate(end)) { etEndDate.setError("Invalid date"); Toast.makeText(this, "End date invalid", Toast.LENGTH_SHORT).show(); return; }
        if (start.compareTo(end) > 0) { etEndDate.setError("Must be after start"); Toast.makeText(this, "End date must be after start date", Toast.LENGTH_SHORT).show(); return; }
        int pos = spTimeTerm.getSelectedItemPosition();
        if (pos < 0 || pos >= terms.size()) { Toast.makeText(this, "Select time term", Toast.LENGTH_SHORT).show(); return; }
        PrescriptionDrug d = new PrescriptionDrug();
        d.shortName = shortName;
        d.description = etDescription.getText().toString().trim();
        d.startDate = start; d.endDate = end;
        d.timeTermId = terms.get(pos).id;
        d.doctorName = etDoctorName.getText().toString().trim();
        d.doctorLocation = etDoctorLocation.getText().toString().trim();
        d.isActive = false; d.hasReceivedToday = false; d.lastDateReceived = null;
        db.prescriptionDrugDao().insert(d);
        Toast.makeText(this, "Prescription saved", Toast.LENGTH_SHORT).show();
        WorkManager.getInstance(this).enqueue(new OneTimeWorkRequest.Builder(com.example.medireminder.worker.PrescriptionUpdateWorker.class).build());
        finish();
    }
}
