package com.example.medireminder;

import android.app.Application;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.worker.PrescriptionUpdateWorker;
import java.util.concurrent.TimeUnit;

public class App extends Application {
    public static final String WORK_NAME = "PrescriptionUpdateWorkerHourly";
    @Override public void onCreate() {
        super.onCreate();
        AppDatabase.getInstance(getApplicationContext());
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                PrescriptionUpdateWorker.class, 1, TimeUnit.HOURS).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request);
    }
}
