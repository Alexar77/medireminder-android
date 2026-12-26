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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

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
                                    Executors.newSingleThreadExecutor().execute(() -> seedTimeTerms(getInstance(context)));
                                }
                            })
                            .build();
                }
            }
        }
        return INSTANCE;
    }
    private static void seedTimeTerms(AppDatabase db) {
        List<TimeTerm> list = new ArrayList<>();
        String[] labels = {"before-breakfast","at-breakfast","after-breakfast","before-lunch","at-lunch","after-lunch","before-dinner","at-dinner","after-dinner"};
        for (int i = 0; i < labels.length; i++) {
            TimeTerm t = new TimeTerm(); t.id = i+1; t.label = labels[i]; t.sortOrder = i+1; list.add(t);
        }
        db.timeTermDao().insertAll(list);
    }
}
