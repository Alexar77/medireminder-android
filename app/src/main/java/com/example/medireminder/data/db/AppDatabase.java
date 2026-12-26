package com.example.medireminder.data.db;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.medireminder.data.dao.PrescriptionDrugDao;
import com.example.medireminder.data.dao.TimeTermDao;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.data.model.TimeTerm;

@Database(entities = {PrescriptionDrug.class, TimeTerm.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;
    public abstract PrescriptionDrugDao prescriptionDrugDao();
    public abstract TimeTermDao timeTermDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, "medireminder.db")
                            .allowMainThreadQueries()
                            .addCallback(new Callback() {
                                @Override public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    seedTimeTerms(db);
                                }
                            })
                            .build();
                }
            }
        }
        return INSTANCE;
    }
    /** Runs while the database is being created, so the time terms are there before the first screen reads them. */
    private static void seedTimeTerms(SupportSQLiteDatabase db) {
        String[] labels = {"before-breakfast","at-breakfast","after-breakfast","before-lunch","at-lunch","after-lunch","before-dinner","at-dinner","after-dinner"};
        for (int i = 0; i < labels.length; i++) {
            db.execSQL("INSERT INTO TimeTerm (id, label, sortOrder) VALUES (?, ?, ?)", new Object[]{i + 1, labels[i], i + 1});
        }
    }
}
