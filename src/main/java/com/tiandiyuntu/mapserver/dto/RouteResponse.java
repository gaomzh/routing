package com.tiandiyuntu.mapserver.dto;

import lombok.Data;

import java.util.List;

@Data
public class RouteResponse {
    private double distance; // 米
    private long time; // 毫秒
    private List<NavigationInstruction> instructions;
    private String errorMessage;


    @Data
    public static class NavigationInstruction {
        private String text; // 导航文本，如 "左转进入 XX 路"
        private double distance;
        private long time;
        private int sign; // 转向标识
        private double[] point; // 坐标
    }
}
