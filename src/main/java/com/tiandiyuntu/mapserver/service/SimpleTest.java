package com.tiandiyuntu.mapserver.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.util.shapes.GHPoint;

/**
 * 简单测试类，用于验证GraphHopper基本功能
 */
@SpringBootApplication
public class SimpleTest {

    public static void main(String[] args) {
        SpringApplication.run(SimpleTest.class, args);
    }
    
    @Bean
    @Profile("simple-test")
    public CommandLineRunner testGraphHopper(@Autowired GraphHopperService graphHopperService) {
        return args -> {
            System.out.println("=== 开始简单测试 ===");
            
            try {
                // 等待初始化完成
                Thread.sleep(3000);
                
                // 检查GraphHopper实例
                if (graphHopperService.getHopper() != null) {
                    System.out.println("✓ GraphHopper实例存在");
                    
                    // 尝试简单的路由查询
                    System.out.println("尝试路由查询...");
                    GHRequest request = new GHRequest(39.9042, 116.4074, 39.9087, 116.3975);
                    request.setProfile("car");
                    
                    GHResponse response = graphHopperService.getHopper().route(request);
                    
                    if (response.hasErrors()) {
                        System.out.println("⚠ 路由查询有错误: " + response.getErrors());
                    } else {
                        System.out.println("✓ 路由查询成功");
                        System.out.println("  距离: " + response.getBest().getDistance() + " 米");
                        System.out.println("  时间: " + response.getBest().getTime() + " 毫秒");
                    }
                } else {
                    System.out.println("✗ GraphHopper实例不存在");
                }
                
            } catch (Exception e) {
                System.out.println("✗ 测试失败: " + e.getMessage());
                e.printStackTrace();
            }
            
            System.out.println("=== 简单测试完成 ===");
        };
    }
} 