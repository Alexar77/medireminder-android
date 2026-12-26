package com.example.medireminder.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.medireminder.data.dao.PrescriptionDrugDao;
import com.example.medireminder.data.dao.TimeTermDao;
import com.example.medireminder.data.db.AppDatabase;
import com.example.medireminder.data.model.PrescriptionDrug;
import com.example.medireminder.export.ExportUtils;

public class PrescriptionProvider extends ContentProvider {
    public static final String AUTH = "com.example.medireminder.provider";
    private static final int PRESCRIPTIONS = 1;
    private static final int PRESCRIPTION_ID = 2;
    private static final int TIMETERMS = 3;
    private static final int TIMETERM_ID = 4;
    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        MATCHER.addURI(AUTH, "prescriptions", PRESCRIPTIONS);
        MATCHER.addURI(AUTH, "prescriptions/#", PRESCRIPTION_ID);
        MATCHER.addURI(AUTH, "time_terms", TIMETERMS);
        MATCHER.addURI(AUTH, "time_terms/#", TIMETERM_ID);
    }
    private AppDatabase db;
    @Override public boolean onCreate() { db = AppDatabase.getInstance(getContext()); return true; }

    @Nullable @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        int code = MATCHER.match(uri);
        PrescriptionDrugDao pDao = db.prescriptionDrugDao();
        TimeTermDao tDao = db.timeTermDao();
        Cursor c;
        switch (code) {
            case PRESCRIPTIONS: c = pDao.getAllAsCursor(); break;
            case PRESCRIPTION_ID: c = pDao.getByIdAsCursor(idOf(uri)); break;
            case TIMETERMS: c = tDao.getAllAsCursor(); break;
            case TIMETERM_ID: c = tDao.getByIdAsCursor(idOf(uri)); break;
            default: throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (c != null) c.setNotificationUri(getContext().getContentResolver(), uri);
        return c;
    }

    @Nullable @Override public String getType(@NonNull Uri uri) {
        int code = MATCHER.match(uri);
        switch (code) {
            case PRESCRIPTIONS: return "vnd.android.cursor.dir/vnd." + AUTH + ".prescription";
            case PRESCRIPTION_ID: return "vnd.android.cursor.item/vnd." + AUTH + ".prescription";
            case TIMETERMS: return "vnd.android.cursor.dir/vnd." + AUTH + ".timeterm";
            case TIMETERM_ID: return "vnd.android.cursor.item/vnd." + AUTH + ".timeterm";
            default: throw new IllegalArgumentException("Unknown URI: " + uri);
        }
    }

    @Nullable @Override public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        if (values == null) throw new IllegalArgumentException("No values given");
        int match = MATCHER.match(uri);
        Uri base = Uri.parse("content://" + AUTH);
        if (match == PRESCRIPTIONS) {
            PrescriptionDrug d = fromValues(values);
            checkDrug(d);
            long id = db.prescriptionDrugDao().insert(d);
            Uri out = ContentUris.withAppendedId(Uri.withAppendedPath(base, "prescriptions"), id);
            getContext().getContentResolver().notifyChange(out, null);
            return out;
        } else if (match == TIMETERMS) {
            // Not typically inserted via provider, but support minimal insert if provided
            // Expect keys: id(optional), label, sortOrder
            com.example.medireminder.data.model.TimeTerm t = new com.example.medireminder.data.model.TimeTerm();
            if (values.containsKey("id")) t.id = values.getAsInteger("id");
            t.label = values.getAsString("label");
            Integer so = values.getAsInteger("sortOrder");
            t.sortOrder = so == null ? 0 : so;
            java.util.List<com.example.medireminder.data.model.TimeTerm> list = new java.util.ArrayList<>();
            list.add(t);
            db.timeTermDao().insertAll(list);
            getContext().getContentResolver().notifyChange(Uri.withAppendedPath(base, "time_terms"), null);
            return ContentUris.withAppendedId(Uri.withAppendedPath(base, "time_terms"), t.id);
        }
        throw new UnsupportedOperationException("Insert only on /prescriptions or /time_terms");
    }

    @Override public int delete(@NonNull Uri uri, @Nullable String where, @Nullable String[] whereArgs) {
        int match = MATCHER.match(uri);
        int rows = 0;
        if (match == PRESCRIPTION_ID) {
            int id = idOf(uri);
            rows = db.prescriptionDrugDao().deleteById(id);
        } else if (match == PRESCRIPTIONS) {
            if (where == null) throw new UnsupportedOperationException("Refuse full-table delete without selection");
            if ("uid = ?".equalsIgnoreCase(where) && whereArgs != null && whereArgs.length == 1) {
                try { rows = db.prescriptionDrugDao().deleteById(Integer.parseInt(whereArgs[0])); } catch (NumberFormatException ignored) {}
            } else if (where.toLowerCase().startsWith("uid in") && whereArgs != null) {
                java.util.List<Integer> ids = new java.util.ArrayList<>();
                for (String arg : whereArgs) {
                    try { ids.add(Integer.parseInt(arg)); } catch (NumberFormatException ignored) {}
                }
                if (!ids.isEmpty()) rows = db.prescriptionDrugDao().deleteByIds(ids);
            } else {
                throw new UnsupportedOperationException("Unsupported where: " + where);
            }
        } else {
            throw new UnsupportedOperationException("Delete only on /prescriptions or /prescriptions/#");
        }
        if (rows > 0) getContext().getContentResolver().notifyChange(uri, null);
        return rows;
    }

    @Override public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String where, @Nullable String[] whereArgs) {
        int match = MATCHER.match(uri);
        int rows = 0;
        if (match == PRESCRIPTION_ID) {
            if (values == null) throw new IllegalArgumentException("No values given");
            int id = idOf(uri);
            PrescriptionDrug existing = db.prescriptionDrugDao().getByIdSync(id);
            if (existing == null) return 0;
            applyValues(existing, values);
            checkDrug(existing);
            rows = db.prescriptionDrugDao().update(existing);
        } else if (match == PRESCRIPTIONS) {
            if (where == null || values == null) throw new UnsupportedOperationException("Need selection and values");
            if ("uid = ?".equalsIgnoreCase(where) && whereArgs != null && whereArgs.length == 1) {
                try {
                    int id = Integer.parseInt(whereArgs[0]);
                    PrescriptionDrug existing = db.prescriptionDrugDao().getByIdSync(id);
                    if (existing != null) {
                        applyValues(existing, values);
                        checkDrug(existing);
                        rows = db.prescriptionDrugDao().update(existing);
                    }
                } catch (NumberFormatException ignored) {}
            } else if (where.toLowerCase().startsWith("uid in") && whereArgs != null) {
                java.util.List<Integer> ids = new java.util.ArrayList<>();
                for (String arg : whereArgs) { try { ids.add(Integer.parseInt(arg)); } catch (NumberFormatException ignored) {} }
                if (!ids.isEmpty()) {
                    for (Integer id : ids) {
                        PrescriptionDrug existing = db.prescriptionDrugDao().getByIdSync(id);
                        if (existing != null) {
                            applyValues(existing, values);
                            checkDrug(existing);
                            rows += db.prescriptionDrugDao().update(existing);
                        }
                    }
                }
            } else {
                throw new UnsupportedOperationException("Unsupported where for bulk update: " + where);
            }
        } else {
            throw new UnsupportedOperationException("Update only on /prescriptions or /prescriptions/#");
        }
        if (rows > 0) getContext().getContentResolver().notifyChange(uri, null);
        return rows;
    }

    private PrescriptionDrug fromValues(ContentValues v) {
        PrescriptionDrug d = new PrescriptionDrug();
        if (v.containsKey("uid")) d.uid = v.getAsInteger("uid");
    d.shortName = safe(v.getAsString("shortName"), "Unnamed");
    d.description = safe(v.getAsString("description"), "");
    d.startDate = safe(v.getAsString("startDate"), ExportUtils.todayIso());
    d.endDate = safe(v.getAsString("endDate"), ExportUtils.shiftDaysIso(7));
        Integer tt = v.getAsInteger("timeTermId");
        d.timeTermId = tt == null ? 1 : tt;
        d.doctorName = v.getAsString("doctorName");
        d.doctorLocation = v.getAsString("doctorLocation");
    // New records should default to inactive per spec
    d.isActive = toBool(v.get("isActive"), false);
        d.lastDateReceived = v.getAsString("lastDateReceived");
        d.hasReceivedToday = toBool(v.get("hasReceivedToday"), false);
        return d;
    }

    private void applyValues(PrescriptionDrug d, ContentValues v) {
        if (v.containsKey("shortName")) d.shortName = v.getAsString("shortName");
        if (v.containsKey("description")) d.description = v.getAsString("description");
        if (v.containsKey("startDate")) d.startDate = v.getAsString("startDate");
        if (v.containsKey("endDate")) d.endDate = v.getAsString("endDate");
        if (v.containsKey("timeTermId")) {
            Integer tt = v.getAsInteger("timeTermId");
            if (tt == null) throw new IllegalArgumentException("timeTermId must be a number");
            d.timeTermId = tt;
        }
        if (v.containsKey("doctorName")) d.doctorName = v.getAsString("doctorName");
        if (v.containsKey("doctorLocation")) d.doctorLocation = v.getAsString("doctorLocation");
        if (v.containsKey("isActive")) d.isActive = toBool(v.get("isActive"), d.isActive);
        if (v.containsKey("lastDateReceived")) d.lastDateReceived = v.getAsString("lastDateReceived");
        if (v.containsKey("hasReceivedToday")) d.hasReceivedToday = toBool(v.get("hasReceivedToday"), d.hasReceivedToday);
    }

    /** The id in the URI, or -1 (matches no row) when it does not fit an int. */
    private static int idOf(Uri uri) {
        try { return Integer.parseInt(uri.getLastPathSegment()); }
        catch (NumberFormatException e) { return -1; }
    }

    /** Same rules as the Add screen, so other callers cannot store rows the app cannot show. */
    private void checkDrug(PrescriptionDrug d) {
        if (d.shortName == null || d.shortName.trim().isEmpty()) throw new IllegalArgumentException("shortName is required");
        if (!ExportUtils.isValidIsoDate(d.startDate) || !ExportUtils.isValidIsoDate(d.endDate))
            throw new IllegalArgumentException("Dates must be yyyy-MM-dd");
        if (d.startDate.compareTo(d.endDate) > 0) throw new IllegalArgumentException("endDate is before startDate");
        try (Cursor c = db.timeTermDao().getByIdAsCursor(d.timeTermId)) {
            if (!c.moveToFirst()) throw new IllegalArgumentException("Unknown timeTermId: " + d.timeTermId);
        }
    }

    private boolean toBool(Object o, boolean def) {
        if (o == null) return def;
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).intValue() != 0;
        if (o instanceof String) return "1".equals(o) || "true".equalsIgnoreCase((String) o);
        return def;
    }

    private String safe(String v, String def) { return v == null ? def : v; }
}
