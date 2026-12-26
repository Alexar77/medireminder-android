package com.example.medireminder.ui;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.medireminder.R;
import com.example.medireminder.data.dao.PrescriptionDrugDao;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.export.ExportUtils;
import com.example.medireminder.ui.adapter.PrescriptionAdapter;
import com.example.medireminder.worker.PrescriptionUpdateWorker;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.OutputStream;
import java.util.List;

public class MainActivity extends AppCompatActivity implements PrescriptionAdapter.OnItemClick {

    private RecyclerView recyclerView;
    private PrescriptionAdapter adapter;
    private TextView emptyView;
    private SwipeRefreshLayout swipeRefresh;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        db = AppDatabase.getInstance(getApplicationContext());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        recyclerView = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.emptyView);
        adapter = new PrescriptionAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        db.prescriptionDrugDao().getActiveOrdered().observe(this, new Observer<List<PrescriptionDrugDao.PrescriptionWithTerm>>() {
            @Override
            public void onChanged(List<PrescriptionDrugDao.PrescriptionWithTerm> items) {
                adapter.submit(items);
                emptyView.setVisibility(items == null || items.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });

        swipeRefresh.setOnRefreshListener(() -> { runWorkerOnce(); refreshNow(); swipeRefresh.setRefreshing(false); });

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setOnClickListener(v -> startActivity(new Intent(this, AddEditPrescriptionActivity.class)));

        FloatingActionButton fabDelete = findViewById(R.id.fabDelete);
        if (fabDelete != null) {
            fabDelete.setOnClickListener(v -> showDeleteByIdsDialogStyled());
        }
    }

    @Override
    public void onItemClick(int uid) {
        Intent i = new Intent(this, PrescriptionDetailActivity.class);
        i.putExtra("uid", uid);
        startActivity(i);
    }

    @Override
    public void onTakeClick(int uid) {
        PrescriptionDrug d = db.prescriptionDrugDao().getByIdSync(uid);
        if (d == null) {
            Toast.makeText(this, "Item not found", Toast.LENGTH_SHORT).show();
            return;
        }
        d.lastDateReceived = ExportUtils.todayIso();
        d.hasReceivedToday = true;
        db.prescriptionDrugDao().update(d);
        Toast.makeText(this, "Marked as taken", Toast.LENGTH_SHORT).show();
        refreshNow();
    }

    @Override
    public void onDeleteClick(int uid) {
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View content = inflater.inflate(R.layout.dialog_confirm_delete, null, false);
        android.widget.TextView tvMessage = content.findViewById(R.id.tvMessage);
        // Optional: show shortName if available
        com.example.medireminder.data.model.PrescriptionDrug d = db.prescriptionDrugDao().getByIdSync(uid);
        if (d != null && d.shortName != null && !d.shortName.trim().isEmpty()) {
            tvMessage.setText("Are you sure you want to delete '" + d.shortName + "'?");
        }

        android.widget.Button btnCancel = content.findViewById(R.id.btnCancel);
        android.widget.Button btnDelete = content.findViewById(R.id.btnDelete);

        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setView(content)
                .create();
        if (dlg.getWindow() != null) {
            // Transparent window so only the card layout is visible (no white surround)
            dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        btnCancel.setOnClickListener(v -> dlg.dismiss());
        btnDelete.setOnClickListener(v -> {
            int rows = db.prescriptionDrugDao().deleteById(uid);
            Toast.makeText(this, rows > 0 ? "Drug deleted" : "Nothing deleted", Toast.LENGTH_SHORT).show();
            dlg.dismiss();
            refreshNow();
        });
        dlg.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The day may have changed since the hourly worker last ran
        db.prescriptionDrugDao().refreshDailyFlags(ExportUtils.todayIso());
        refreshNow();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        // Ensure metallic blue tint if iconTint attr ignored on some devices
        for (int i = 0; i < menu.size(); i++) {
            MenuItem it = menu.getItem(i);
            if (it.getIcon() != null) {
                if (it.getItemId() == R.id.action_delete_by_ids) {
                    // Keep native colors for the enhanced two-tone delete icon (red circle + white can)
                    // No tint applied here so it stays two-tone.
                } else {
                    android.graphics.drawable.Drawable wrap = androidx.core.graphics.drawable.DrawableCompat.wrap(it.getIcon());
                    androidx.core.graphics.drawable.DrawableCompat.setTint(wrap, androidx.core.content.ContextCompat.getColor(this, R.color.metallic_blue));
                    it.setIcon(wrap);
                }
            }
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_export_txt) {
            exportActive(false);
            return true;
        } else if (id == R.id.action_export_html) {
            exportActive(true);
            return true;
        } else if (id == R.id.action_seed) {
            seedSamples();
            return true;
        } else if (id == R.id.action_delete_by_ids) {
            showDeleteByIdsDialogStyled();
            return true;
        } else if (id == R.id.action_provider_ui) {
            startActivity(new Intent(this, ProviderTestActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showDeleteByIdsDialogStyled() {
        android.view.View content = getLayoutInflater().inflate(R.layout.dialog_delete_by_ids, null);
        android.widget.EditText input = content.findViewById(R.id.etIds);
        android.widget.Button btnCancel = content.findViewById(R.id.btnCancel);
        android.widget.Button btnDelete = content.findViewById(R.id.btnDelete);

        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setView(content)
                .create();
        if (dlg.getWindow() != null) {
            // Transparent window so only the card layout is visible (no white surround)
            dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        btnCancel.setOnClickListener(v -> dlg.dismiss());
        btnDelete.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "No IDs entered", Toast.LENGTH_SHORT).show();
                return;
            }
            String[] parts = text.split(",");
            int totalDeleted = 0;
            for (String part : parts) {
                try {
                    int id = Integer.parseInt(part.trim());
                    int rows = db.prescriptionDrugDao().deleteById(id);
                    totalDeleted += rows;
                } catch (NumberFormatException e) {
                    // skip invalid
                }
            }
            Toast.makeText(this, "Deleted rows: " + totalDeleted, Toast.LENGTH_SHORT).show();
            refreshNow();
            dlg.dismiss();
        });
        dlg.show();
    }

    private void showDeleteByIdsDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Delete by ID(s)");
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Enter IDs separated by commas");
        // Match dark dialog: white text on dark field with subtle gray stroke
        input.setTextColor(android.graphics.Color.WHITE);
        input.setHintTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.input_hint_on_dark));
        input.setPadding(48,48,48,24);
        // Remove custom background so it matches the dialog surface
        input.setBackground(null);
        builder.setView(input);
        builder.setPositiveButton("Delete", (dialog, which) -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "No IDs entered", Toast.LENGTH_SHORT).show();
                return;
            }
            String[] parts = text.split(",");
            int totalDeleted = 0;
            for (String part : parts) {
                try {
                    int id = Integer.parseInt(part.trim());
                    int rows = db.prescriptionDrugDao().deleteById(id);
                    totalDeleted += rows;
                } catch (NumberFormatException e) {
                    // skip invalid
                }
            }
            Toast.makeText(this, "Deleted rows: " + totalDeleted, Toast.LENGTH_SHORT).show();
            refreshNow();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        android.app.AlertDialog dlg = builder.show();
        if (dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE) != null) {
            android.widget.Button b = dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            b.setAllCaps(false);
            b.setTextColor(android.graphics.Color.WHITE);
            android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
            shape.setColor(androidx.core.content.ContextCompat.getColor(this, R.color.metallic_blue));
            shape.setCornerRadius(64f); // more rounded
            b.setBackground(shape);
            b.setPadding(56,28,56,28);
        }
        if (dlg.getButton(android.app.AlertDialog.BUTTON_NEGATIVE) != null) {
            android.widget.Button b2 = dlg.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
            b2.setAllCaps(false);
            // Make Cancel text white and keep background transparent
            b2.setTextColor(android.graphics.Color.WHITE);
            b2.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        }
    }

    private void seedSamples() {
        String today = ExportUtils.todayIso();
        String in7 = ExportUtils.shiftDaysIso(7);
        String yesterday = ExportUtils.shiftDaysIso(-1);

        for (int i = 0; i < 3; i++) {
            PrescriptionDrug d = new PrescriptionDrug();
            d.shortName = "Drug " + (i + 1);
            d.description = "Sample description " + (i + 1);
            d.startDate = i == 0 ? today : yesterday;
            d.endDate = in7;
            d.timeTermId = i + 1;
            d.doctorName = "Dr. Smith";
            d.doctorLocation = "Athens, Greece";
            d.isActive = false;
            d.hasReceivedToday = false;
            d.lastDateReceived = null;
            db.prescriptionDrugDao().insert(d);
        }
        Toast.makeText(this, "Inserted sample prescriptions", Toast.LENGTH_SHORT).show();
        runWorkerOnce();
        refreshNow();
    }

    private void runWorkerOnce() {
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(PrescriptionUpdateWorker.class).build();
        WorkManager.getInstance(this).enqueue(req);
        Toast.makeText(this, "Periodic update enqueued", Toast.LENGTH_SHORT).show();
    }

    private void refreshNow() {
        List<PrescriptionDrugDao.PrescriptionWithTerm> list = db.prescriptionDrugDao().getActiveOrderedSync();
        adapter.submit(list);
        if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
    }

    private void exportActive(boolean html) {
        if (Build.VERSION.SDK_INT < 29) {
            Toast.makeText(this, "Export requires Android 10+ for MediaStore Downloads", Toast.LENGTH_LONG).show();
            return;
        }
        List<PrescriptionDrugDao.PrescriptionWithTerm> items = db.prescriptionDrugDao().getActiveOrderedSync();
        String content = html ? ExportUtils.toHtml(items) : ExportUtils.toText(items);
        String name = html ? "medireminder_export.html" : "medireminder_export.txt";

        ContentResolver cr = getContentResolver();
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
        cv.put(MediaStore.Downloads.MIME_TYPE, html ? "text/html" : "text/plain");
        cv.put(MediaStore.Downloads.RELATIVE_PATH, "Download/");
        Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) {
            Toast.makeText(this, "Export failed: cannot create file", Toast.LENGTH_LONG).show();
            return;
        }
        try (OutputStream os = cr.openOutputStream(uri)) {
            if (os != null) {
                os.write(content.getBytes());
                os.flush();
            } else {
                Toast.makeText(this, "Export failed: cannot open stream", Toast.LENGTH_LONG).show();
                return;
            }
        } catch (Exception e) {
            Toast.makeText(this, "Export error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(this, "Exported to Downloads: " + name, Toast.LENGTH_SHORT).show();
        try {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(uri, html ? "text/html" : "text/plain");
            view.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(view, html ? "Open in browser" : "Open text file"));
        } catch (Exception e) {
            Toast.makeText(this, "No app to open the file", Toast.LENGTH_LONG).show();
        }
    }

}
