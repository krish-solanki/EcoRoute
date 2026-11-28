package com.example.ecoroute.core.database.historyTable;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.example.ecoroute.core.constants.DataBaseConstant;

@Entity(tableName = DataBaseConstant.TABLE_ROUTE_HISTORY)
public class RouteHistoryEntity {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = DataBaseConstant.COLUMN_ID)
    public int id;

    @NonNull
    @ColumnInfo(name = DataBaseConstant.COLUMN_START_NAME)
    public String startName = "";

    @ColumnInfo(name = DataBaseConstant.COLUMN_START_LATITUDE)
    public double startLatitude;

    @ColumnInfo(name = DataBaseConstant.COLUMN_START_LONGITUDE)
    public double startLongitude;

    @NonNull
    @ColumnInfo(name = DataBaseConstant.COLUMN_END_NAME)
    public String endName = "";

    @ColumnInfo(name = DataBaseConstant.COLUMN_END_LATITUDE)
    public double endLatitude;

    @ColumnInfo(name = DataBaseConstant.COLUMN_END_LONGITUDE)
    public double endLongitude;

    @NonNull
    @ColumnInfo(name = DataBaseConstant.COLUMN_ROUTE_DATE)
    public String routeDate = "";

    @NonNull
    @ColumnInfo(name = DataBaseConstant.COLUMN_ROUTE_TIME)
    public String routeTime = "";

    @ColumnInfo(name = DataBaseConstant.COLUMN_ROUTE_TIMESTAMP)
    public long routeTimestamp;

    @ColumnInfo(name = DataBaseConstant.COLUMN_DISTANCE_METERS)
    public double distanceMeters;

    @ColumnInfo(name = DataBaseConstant.COLUMN_DURATION_SECONDS)
    public double durationSeconds;

    @NonNull
    @ColumnInfo(name = DataBaseConstant.COLUMN_STATUS, defaultValue = "'Searched'")
    public String status = "Searched";

    @ColumnInfo(name = DataBaseConstant.COLUMN_IS_FAVOURITE, defaultValue = "0")
    public boolean isFavourite = false;
}
