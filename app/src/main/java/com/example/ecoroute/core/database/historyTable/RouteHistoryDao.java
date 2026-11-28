
package com.example.ecoroute.core.database.historyTable;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.ecoroute.core.constants.DataBaseConstant;

import java.util.List;

@Dao
public interface RouteHistoryDao {

    @Insert
    long insertRoute(RouteHistoryEntity route);

    @Update
    void updateRoute(RouteHistoryEntity route);

    @Query("SELECT * FROM " + DataBaseConstant.TABLE_ROUTE_HISTORY + " ORDER BY " + DataBaseConstant.COLUMN_ROUTE_TIMESTAMP + " DESC")
    List<RouteHistoryEntity> getAllRoutes();

    @Query("SELECT * FROM " + DataBaseConstant.TABLE_ROUTE_HISTORY + " WHERE " + DataBaseConstant.COLUMN_ID + " = :routeId LIMIT 1")
    RouteHistoryEntity getRouteById(int routeId);

    @Query("DELETE FROM " + DataBaseConstant.TABLE_ROUTE_HISTORY + " WHERE " + DataBaseConstant.COLUMN_ID + " = :routeId")
    void deleteRouteById(int routeId);

    @Query("DELETE FROM " + DataBaseConstant.TABLE_ROUTE_HISTORY)
    void deleteAllRoutes();

    @Query("UPDATE " + DataBaseConstant.TABLE_ROUTE_HISTORY + " SET " + DataBaseConstant.COLUMN_IS_FAVOURITE + " = 1 WHERE " + DataBaseConstant.COLUMN_ID + " = :routeId")
    void addToFavourite(int routeId);

    @Query("UPDATE " + DataBaseConstant.TABLE_ROUTE_HISTORY + " SET " + DataBaseConstant.COLUMN_IS_FAVOURITE + " = 0 WHERE " + DataBaseConstant.COLUMN_ID + " = :routeId")
    void removeFromFavourite(int routeId);

    @Query("UPDATE " + DataBaseConstant.TABLE_ROUTE_HISTORY + " SET " + DataBaseConstant.COLUMN_STATUS + " = :status WHERE " + DataBaseConstant.COLUMN_ID + " = :routeId")
    void updateRouteStatus(int routeId, String status);

    @Query("SELECT * FROM " + DataBaseConstant.TABLE_ROUTE_HISTORY + " WHERE " + DataBaseConstant.COLUMN_IS_FAVOURITE + " = 1 ORDER BY " + DataBaseConstant.COLUMN_ROUTE_TIMESTAMP + " DESC")
    List<RouteHistoryEntity> getFavouriteRoutes();

    @Query("SELECT * FROM " + DataBaseConstant.TABLE_ROUTE_HISTORY + " WHERE " + DataBaseConstant.COLUMN_STATUS + " = :status ORDER BY " + DataBaseConstant.COLUMN_ROUTE_TIMESTAMP + " DESC")
    List<RouteHistoryEntity> getRoutesByStatus(String status);
}