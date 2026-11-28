package com.example.ecoroute.core.constants;

public final class DataBaseConstant {

    private DataBaseConstant() {}

    // Database
    public static final String DATABASE_NAME = "Eco_Route";
    public static final int DATABASE_VERSION = 2;

    // Current GPS position (SharedPreferences)
    public static final String CURRENT_POSITION_LATITUDE = "latitude";
    public static final String CURRENT_POSITION_LONGITUDE = "longitude";

    // Table Database Name
    public static final String TABLE_DATABASE_NAME = "Eco_Route_Table";

    // Route history table
    public static final String TABLE_ROUTE_HISTORY = "route_history";

    // Common
    public static final String COLUMN_ID = "id";

    // Starting location
    public static final String COLUMN_START_NAME = "start_name";
    public static final String COLUMN_START_LATITUDE = "start_latitude";
    public static final String COLUMN_START_LONGITUDE = "start_longitude";

    // Destination
    public static final String COLUMN_END_NAME = "end_name";
    public static final String COLUMN_END_LATITUDE = "end_latitude";
    public static final String COLUMN_END_LONGITUDE = "end_longitude";

    // Route details
    public static final String COLUMN_ROUTE_DATE = "route_date";
    public static final String COLUMN_ROUTE_TIME = "route_time";
    public static final String COLUMN_ROUTE_TIMESTAMP = "route_timestamp";
    public static final String COLUMN_DISTANCE_METERS = "distance_meters";
    public static final String COLUMN_DURATION_SECONDS = "duration_seconds";

    // Route status and favourite
    public static final String COLUMN_STATUS = "status";
    public static final String COLUMN_IS_FAVOURITE = "is_favourite";

    // Date / time formats
    public static final String DATE_FORMAT = "dd-MM-yyyy";
    public static final String TIME_FORMAT = "hh:mm a";

    // Date labels
    public static final String DATE_LABEL_TODAY = "Today";
    public static final String DATE_LABEL_YESTERDAY = "Yesterday";
    public static final String DATE_LABEL_OLDER = "Older";
}
