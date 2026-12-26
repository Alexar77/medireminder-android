package com.example.medireminder.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import android.database.Cursor;
import com.example.medireminder.data.model.PrescriptionDrug;
import java.util.List;

@Dao
public interface PrescriptionDrugDao {
    @Insert long insert(PrescriptionDrug drug);
    @Update int update(PrescriptionDrug drug);
    /** Recomputes the two flags that depend on the date, in one statement so no other change is overwritten. */
    @Query("UPDATE PrescriptionDrug SET " +
           "isActive = COALESCE(startDate <= :today AND endDate >= :today, 0), " +
           "hasReceivedToday = COALESCE(lastDateReceived = :today, 0)")
    int refreshDailyFlags(String today);
    @Delete int delete(PrescriptionDrug drug);
    @Query("DELETE FROM PrescriptionDrug WHERE uid = :id") int deleteById(int id);
    @Query("DELETE FROM PrescriptionDrug WHERE uid IN (:ids)") int deleteByIds(java.util.List<Integer> ids);
    @Query("SELECT * FROM PrescriptionDrug WHERE uid IN (:ids)") java.util.List<PrescriptionDrug> getByIds(java.util.List<Integer> ids);
    @Query("SELECT * FROM PrescriptionDrug WHERE uid = :id LIMIT 1") PrescriptionDrug getByIdSync(int id);
    @Query("SELECT * FROM PrescriptionDrug") List<PrescriptionDrug> getAllSync();
    @Query("SELECT uid AS _id, * FROM PrescriptionDrug") Cursor getAllAsCursor();
    @Query("SELECT uid AS _id, * FROM PrescriptionDrug WHERE uid = :id") Cursor getByIdAsCursor(int id);
    @Query("SELECT p.*, t.label AS termLabel, t.sortOrder AS sortOrder FROM PrescriptionDrug p " +
           "JOIN TimeTerm t ON p.timeTermId = t.id WHERE p.isActive = 1 ORDER BY t.sortOrder ASC, p.uid ASC")
    LiveData<List<PrescriptionWithTerm>> getActiveOrdered();

    @Query("SELECT p.*, t.label AS termLabel, t.sortOrder AS sortOrder FROM PrescriptionDrug p JOIN TimeTerm t ON p.timeTermId = t.id WHERE p.isActive = 1 ORDER BY t.sortOrder ASC, p.uid ASC")
    List<PrescriptionWithTerm> getActiveOrderedSync();
    class PrescriptionWithTerm {
        public int uid; public String shortName; public String description;
        public String startDate; public String endDate; public int timeTermId;
        public String doctorName; public String doctorLocation;
        public boolean isActive; public String lastDateReceived; public boolean hasReceivedToday;
        public String termLabel; public int sortOrder;
    }
}
