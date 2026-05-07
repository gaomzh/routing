package com.tiandiyuntu.mapserver.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.graphhopper.util.JsonFeatureCollection;
import lombok.Data;

import java.util.List;

public class RouteRequest {
    // lon, lat
    private String points;
    //避让点、线、面，需要转换成多边形才行。
    private JsonNode avoidPolygon;
    // 车辆类型 (car, foot, bike)
    private String vehicleType = "car";
    //路线优化策略,如最快fastest、最短shortest等
    private String algorithm = "";
    private String locale = "cn";

    public String getPoints() {
        return points;
    }

    public void setPoints(String points) {
        this.points = points;
    }

    public JsonNode getAvoidPolygon() {
        return avoidPolygon;
    }

    public void setAvoidPolygon(JsonNode avoidPolygon) {
        this.avoidPolygon = avoidPolygon;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }
}
