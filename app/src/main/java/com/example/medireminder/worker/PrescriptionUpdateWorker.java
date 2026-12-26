package com.example.medireminder.worker;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.medireminder.data.dao.PrescriptionDrugDao;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.export.ExportUtils;
import java.util.List;

public class PrescriptionUpdateWorker extends Worker {
    public PrescriptionUpdateWorker(@NonNull Context context, @NonNull WorkerParameters params) { super(context, params); }
    @NonNull @Override public Result doWork() {
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        PrescriptionDrugDao dao = db.prescriptionDrugDao();
        String today = ExportUtils.todayIso();
        List<PrescriptionDrug> all = dao.getAllSync();
        for (PrescriptionDrug d : all) {
            boolean active = (d.startDate != null && d.endDate != null &&
                    d.startDate.compareTo(today) <= 0 && d.endDate.compareTo(today) >= 0);
            boolean receivedToday = (d.lastDateReceived != null && d.lastDateReceived.equals(today));
            d.isActive = active; d.hasReceivedToday = receivedToday; dao.update(d);
        }
        return Result.success();
    }
}
