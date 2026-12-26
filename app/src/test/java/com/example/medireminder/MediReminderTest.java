package com.example.medireminder;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.work.Configuration;
import androidx.work.ListenableWorker;
import androidx.work.testing.SynchronousExecutor;
import androidx.work.testing.TestWorkerBuilder;
import androidx.work.testing.WorkManagerTestInitHelper;
import com.example.medireminder.data.dao.PrescriptionDrugDao;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.export.ExportUtils;
import com.example.medireminder.ui.AddEditPrescriptionActivity;
import com.example.medireminder.ui.MainActivity;
import com.example.medireminder.ui.PrescriptionDetailActivity;
import com.example.medireminder.worker.PrescriptionUpdateWorker;
import com.google.android.material.datepicker.MaterialDatePicker;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = MediReminderTest.TestApp.class)
public class MediReminderTest {
    /** The real App, with a WorkManager that runs immediately. */
    public static class TestApp extends App {
        @Override public void onCreate() {
            WorkManagerTestInitHelper.initializeTestWorkManager(this,
                    new Configuration.Builder().setExecutor(new SynchronousExecutor()).build());
            super.onCreate();
        }
    }

    private static final Uri DRUGS = Uri.parse("content://com.example.medireminder.provider/prescriptions");
    private Context context;
    private AppDatabase db;
    private PrescriptionDrugDao dao;
    private ContentResolver resolver;

    @Before public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        db = AppDatabase.getInstance(context);
        dao = db.prescriptionDrugDao();
        resolver = context.getContentResolver();
    }

    @After public void tearDown() throws Exception {
        db.close();
        Field f = AppDatabase.class.getDeclaredField("INSTANCE");
        f.setAccessible(true);
        f.set(null, null);
    }

    private PrescriptionDrug drug(String name, String start, String end) {
        PrescriptionDrug d = new PrescriptionDrug();
        d.shortName = name; d.description = ""; d.startDate = start; d.endDate = end; d.timeTermId = 2;
        d.uid = (int) dao.insert(d);
        return d;
    }

    private void runWorker() throws Exception {
        PrescriptionUpdateWorker w = TestWorkerBuilder.from(context, PrescriptionUpdateWorker.class, Runnable::run).build();
        assertEquals(ListenableWorker.Result.success(), w.doWork());
    }

    @Test public void timeTermsExistAsSoonAsTheDatabaseOpens() {
        assertEquals(9, db.timeTermDao().getAllSync().size());
    }

    @Test public void workerActivatesOnlyCurrentPrescriptions() throws Exception {
        String today = ExportUtils.todayIso();
        PrescriptionDrug now = drug("now", today, today);
        PrescriptionDrug past = drug("past", ExportUtils.shiftDaysIso(-5), ExportUtils.shiftDaysIso(-1));
        PrescriptionDrug future = drug("future", ExportUtils.shiftDaysIso(1), ExportUtils.shiftDaysIso(5));
        runWorker();
        assertTrue(dao.getByIdSync(now.uid).isActive);
        assertFalse(dao.getByIdSync(past.uid).isActive);
        assertFalse(dao.getByIdSync(future.uid).isActive);
    }

    @Test public void yesterdaysDoseIsNotShownAsTakenToday() {
        PrescriptionDrug d = drug("A", ExportUtils.shiftDaysIso(-2), ExportUtils.shiftDaysIso(2));
        d.isActive = true; d.hasReceivedToday = true; d.lastDateReceived = ExportUtils.shiftDaysIso(-1);
        dao.update(d);
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            shadowOf(Looper.getMainLooper()).idle();
            assertFalse(dao.getActiveOrderedSync().get(0).hasReceivedToday);
        }
    }

    @Test public void savedPrescriptionAppearsInTheListAndCanBeTaken() {
        try (ActivityScenario<AddEditPrescriptionActivity> s = ActivityScenario.launch(AddEditPrescriptionActivity.class)) {
            s.onActivity(a -> {
                ((EditText) a.findViewById(R.id.etShortName)).setText("Depon");
                a.findViewById(R.id.btnSave).performClick();
            });
        }
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            shadowOf(Looper.getMainLooper()).idle();
            s.onActivity(a -> {
                RecyclerView rv = a.findViewById(R.id.recycler);
                assertEquals(1, rv.getAdapter().getItemCount());
                assertEquals(View.GONE, a.findViewById(R.id.emptyView).getVisibility());
                a.onTakeClick(dao.getAllSync().get(0).uid);
            });
        }
        assertEquals(ExportUtils.todayIso(), dao.getAllSync().get(0).lastDateReceived);
    }

    @Test public void endBeforeStartIsRefused() {
        try (ActivityScenario<AddEditPrescriptionActivity> s = ActivityScenario.launch(AddEditPrescriptionActivity.class)) {
            s.onActivity(a -> {
                ((EditText) a.findViewById(R.id.etShortName)).setText("Depon");
                ((EditText) a.findViewById(R.id.etStartDate)).setText("2026-02-10");
                ((EditText) a.findViewById(R.id.etEndDate)).setText("2026-02-09");
                a.findViewById(R.id.btnSave).performClick();
            });
        }
        assertTrue(dao.getAllSync().isEmpty());
    }

    @Test public void datePickerOpensOnTheDateInTheField() {
        try (ActivityScenario<AddEditPrescriptionActivity> s = ActivityScenario.launch(AddEditPrescriptionActivity.class)) {
            s.onActivity(a -> {
                ((EditText) a.findViewById(R.id.etStartDate)).setText("2026-02-10");
                a.findViewById(R.id.etStartDate).performClick();
                a.getSupportFragmentManager().executePendingTransactions();
                Fragment f = a.getSupportFragmentManager().findFragmentByTag("date");
                Long millis = (Long) ((MaterialDatePicker<?>) f).getSelection();
                // MaterialDatePicker works with UTC midnights
                assertEquals("2026-02-10", java.time.Instant.ofEpochMilli(millis).toString().substring(0, 10));
            });
        }
    }

    @Test public void mapButtonWithoutAMapsAppDoesNotCrash() {
        PrescriptionDrug d = drug("A", ExportUtils.todayIso(), ExportUtils.todayIso());
        d.doctorLocation = "Athens"; dao.update(d);
        shadowOf((android.app.Application) context).checkActivities(true);
        Intent i = new Intent(context, PrescriptionDetailActivity.class).putExtra("uid", d.uid);
        try (ActivityScenario<PrescriptionDetailActivity> s = ActivityScenario.launch(i)) {
            s.onActivity(a -> a.findViewById(R.id.btnOpenMap).performClick());
        }
    }

    @Test public void providerInsertReadUpdateDelete() {
        ContentValues v = new ContentValues();
        v.put("shortName", "Depon");
        Uri row = resolver.insert(DRUGS, v);
        try (Cursor c = resolver.query(row, null, null, null, null)) {
            assertTrue(c.moveToFirst());
            assertEquals("Depon", c.getString(c.getColumnIndexOrThrow("shortName")));
        }
        ContentValues up = new ContentValues();
        up.put("description", "after food");
        assertEquals(1, resolver.update(row, up, null, null));
        assertEquals("after food", dao.getAllSync().get(0).description);
        assertEquals(1, resolver.delete(row, null, null));
        assertEquals(0, resolver.delete(row, null, null));
    }

    @Test public void providerDoesNotTouchAnotherRowForAnIdOutOfRange() {
        PrescriptionDrug d = drug("A", ExportUtils.todayIso(), ExportUtils.todayIso());
        long wrapped = (1L << 32) + d.uid;
        assertEquals(0, resolver.delete(Uri.withAppendedPath(DRUGS, String.valueOf(wrapped)), null, null));
        assertEquals(0, resolver.delete(Uri.withAppendedPath(DRUGS, "99999999999999999999"), null, null));
        assertNotNull(dao.getByIdSync(d.uid));
    }

    @Test public void providerRefusesAnUnknownTimeTermAndBadDates() {
        ContentValues v = new ContentValues();
        v.put("shortName", "X"); v.put("timeTermId", 77);
        assertThrows(IllegalArgumentException.class, () -> resolver.insert(DRUGS, v));
        ContentValues w = new ContentValues();
        w.put("shortName", "X"); w.put("startDate", "tomorrow");
        assertThrows(IllegalArgumentException.class, () -> resolver.insert(DRUGS, w));
        PrescriptionDrug d = drug("A", ExportUtils.todayIso(), ExportUtils.todayIso());
        ContentValues n = new ContentValues();
        n.putNull("timeTermId");
        assertThrows(IllegalArgumentException.class,
                () -> resolver.update(Uri.withAppendedPath(DRUGS, "" + d.uid), n, null, null));
        assertEquals(1, dao.getAllSync().size());
    }

    @Test public void otherAppsNeedAPermissionForTheProvider() throws Exception {
        ProviderInfo p = context.getPackageManager().resolveContentProvider("com.example.medireminder.provider", 0);
        assertNotNull(p.readPermission);
        assertNotNull(p.writePermission);
    }

    @Test public void htmlExportEscapesText() {
        PrescriptionDrugDao.PrescriptionWithTerm p = new PrescriptionDrugDao.PrescriptionWithTerm();
        p.shortName = "<b>A&B</b>";
        List<PrescriptionDrugDao.PrescriptionWithTerm> l = Collections.singletonList(p);
        assertTrue(ExportUtils.toHtml(l).contains("&lt;b&gt;A&amp;B&lt;/b&gt;"));
        assertTrue(ExportUtils.toText(l).contains("Active Prescriptions (1)"));
    }

    @Test public void datesAreChecked() {
        assertTrue(ExportUtils.isValidIsoDate("2024-02-29"));
        assertFalse(ExportUtils.isValidIsoDate("2025-02-29"));
        assertFalse(ExportUtils.isValidIsoDate("2025-2-9"));
        assertFalse(ExportUtils.isValidIsoDate(null));
    }
}
