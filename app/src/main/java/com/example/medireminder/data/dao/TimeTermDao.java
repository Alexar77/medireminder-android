package com.example.medireminder.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import android.database.Cursor;
import com.example.medireminder.data.model.TimeTerm;
import java.util.List;

@Dao
public interface TimeTermDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) void insertAll(List<TimeTerm> terms);
    @Query("SELECT * FROM TimeTerm ORDER BY sortOrder ASC") List<TimeTerm> getAllSync();
    @Query("SELECT id AS _id, * FROM TimeTerm") Cursor getAllAsCursor();
    @Query("SELECT id AS _id, * FROM TimeTerm WHERE id = :id") Cursor getByIdAsCursor(int id);
}
