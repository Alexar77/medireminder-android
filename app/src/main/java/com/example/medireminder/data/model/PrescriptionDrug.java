package com.example.medireminder.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity
public class PrescriptionDrug {
    @PrimaryKey(autoGenerate = true) public int uid;
    @ColumnInfo(name = "shortName") public String shortName;
    @ColumnInfo(name = "description") public String description;
    @ColumnInfo(name = "startDate") public String startDate;
    @ColumnInfo(name = "endDate") public String endDate;
    @ColumnInfo(name = "timeTermId") public int timeTermId;
    @ColumnInfo(name = "doctorName") public String doctorName;
    @ColumnInfo(name = "doctorLocation") public String doctorLocation;
    @ColumnInfo(name = "isActive") public boolean isActive;
    @ColumnInfo(name = "lastDateReceived") public String lastDateReceived;
    @ColumnInfo(name = "hasReceivedToday") public boolean hasReceivedToday;
}
