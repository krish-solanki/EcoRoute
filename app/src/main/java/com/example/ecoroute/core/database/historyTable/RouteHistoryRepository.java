package com.example.ecoroute.core.database.historyTable;

import android.content.Context;

import com.example.ecoroute.core.constants.DataBaseConstant;
import com.example.ecoroute.core.database.EcoRouteDatabase;
import com.example.ecoroute.model.map.LocationSuggestion;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RouteHistoryRepository {

    private final RouteHistoryDao routeHistoryDao;

    public RouteHistoryRepository(Context context) {
        routeHistoryDao = EcoRouteDatabase.getInstance(context).routeHistoryDao();
    }

    public long saveRoute(LocationSuggestion start, LocationSuggestion destination, double distanceMeters, double durationSeconds) {

        long timestamp = System.currentTimeMillis();
        Date routeDate = new Date(timestamp);

        SimpleDateFormat dateFormat = new SimpleDateFormat(DataBaseConstant.DATE_FORMAT, Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat(DataBaseConstant.TIME_FORMAT, Locale.getDefault());

        RouteHistoryEntity entity = new RouteHistoryEntity();

        entity.startName = start.getName();
        entity.startLatitude = start.getLatitude();
        entity.startLongitude = start.getLongitude();

        entity.endName = destination.getName();
        entity.endLatitude = destination.getLatitude();
        entity.endLongitude = destination.getLongitude();

        entity.routeDate = dateFormat.format(routeDate);
        entity.routeTime = timeFormat.format(routeDate);
        entity.routeTimestamp = timestamp;

        entity.distanceMeters = distanceMeters;
        entity.durationSeconds = durationSeconds;

        entity.status = "Searched";
        entity.isFavourite = false;

        return routeHistoryDao.insertRoute(entity);
    }

    public List<RouteHistoryEntity> getAllRoutes() {
        return routeHistoryDao.getAllRoutes();
    }

    public RouteHistoryEntity getRouteById(int routeId) {
        return routeHistoryDao.getRouteById(routeId);
    }

    public void deleteRoute(int routeId) {
        routeHistoryDao.deleteRouteById(routeId);
    }

    public void addToFavourite(int routeId) {
        routeHistoryDao.addToFavourite(routeId);
    }

    public void removeFromFavourite(int routeId) {
        routeHistoryDao.removeFromFavourite(routeId);
    }

    public void updateRouteStatus(int routeId, String status) {
        routeHistoryDao.updateRouteStatus(routeId, status);
    }

    public List<RouteHistoryEntity> getFavouriteRoutes() {
        return routeHistoryDao.getFavouriteRoutes();
    }

    public List<RouteHistoryEntity> getRoutesByStatus(String status) {
        return routeHistoryDao.getRoutesByStatus(status);
    }


    public RouteHistoryDao getDao() {
        return routeHistoryDao;
    }
}