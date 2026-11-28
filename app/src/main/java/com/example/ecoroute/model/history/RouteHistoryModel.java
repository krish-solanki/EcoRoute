
package com.example.ecoroute.model.history;

public class RouteHistoryModel {

    private final int id;
    private final String startLocation;
    private final String destination;
    private final String status;
    private final String date;
    private final String distance;
    private final boolean isFavourite;

    public RouteHistoryModel(int id, String startLocation, String destination, String status, String date, String distance, boolean isFavourite) {
        this.id = id;
        this.startLocation = startLocation;
        this.destination = destination;
        this.status = status;
        this.date = date;
        this.distance = distance;
        this.isFavourite = isFavourite;
    }

    public int getId() {
        return id;
    }

    public String getStartLocation() {
        return startLocation;
    }

    public String getDestination() {
        return destination;
    }

    public String getStatus() {
        return status;
    }

    public String getDate() {
        return date;
    }

    public String getDistance() {
        return distance;
    }

    public boolean isFavourite() {
        return isFavourite;
    }
}
