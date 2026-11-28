package com.example.ecoroute.core.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.ecoroute.core.constants.DataBaseConstant;
import com.example.ecoroute.core.database.historyTable.RouteHistoryDao;
import com.example.ecoroute.core.database.historyTable.RouteHistoryEntity;

@Database(
        entities = {RouteHistoryEntity.class},
        version = DataBaseConstant.DATABASE_VERSION,
        exportSchema = false
)
public abstract class EcoRouteDatabase extends RoomDatabase {

    private static volatile EcoRouteDatabase INSTANCE;

    public abstract RouteHistoryDao routeHistoryDao();

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {

            database.execSQL(
                    "ALTER TABLE " + DataBaseConstant.TABLE_ROUTE_HISTORY +
                            " ADD COLUMN " + DataBaseConstant.COLUMN_STATUS +
                            " TEXT NOT NULL DEFAULT 'Searched'"
            );

            database.execSQL(
                    "ALTER TABLE " + DataBaseConstant.TABLE_ROUTE_HISTORY +
                            " ADD COLUMN " + DataBaseConstant.COLUMN_IS_FAVOURITE +
                            " INTEGER NOT NULL DEFAULT 0"
            );
        }
    };

    public static EcoRouteDatabase getInstance(Context context) {

        if (INSTANCE == null) {
            synchronized (EcoRouteDatabase.class) {

                if (INSTANCE == null) {

                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    EcoRouteDatabase.class,
                                    DataBaseConstant.TABLE_DATABASE_NAME
                            )
                            .addMigrations(MIGRATION_1_2)
                            .build();
                }
            }
        }

        return INSTANCE;
    }
}