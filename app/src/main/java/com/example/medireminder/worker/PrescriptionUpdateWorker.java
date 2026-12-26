package com.example.medireminder.worker;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.export.ExportUtils;

public class PrescriptionUpdateWorker extends Worker {
    public PrescriptionUpdateWorker(@NonNull Context context, @NonNull WorkerParameters params) { super(context, params); }
    @NonNull @Override public Result doWork() {
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        db.prescriptionDrugDao().refreshDailyFlags(ExportUtils.todayIso());
        return Result.success();
    }
}
