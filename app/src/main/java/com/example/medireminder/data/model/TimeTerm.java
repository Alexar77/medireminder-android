package com.example.medireminder.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity
public class TimeTerm {
    @PrimaryKey public int id;
    @ColumnInfo(name = "label") public String label;
    @ColumnInfo(name = "sortOrder") public int sortOrder;
}
