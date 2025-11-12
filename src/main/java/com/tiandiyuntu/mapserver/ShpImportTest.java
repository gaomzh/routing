package com.tiandiyuntu.mapserver;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

import com.tiandiyuntu.mapserver.service.GraphHopperService;
import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.util.shapes.GHPoint;

/**
 * SHP数据导入测试类
 * 使用方法：
 * 1. 在application.yml中设置shp.file和use.shp=true
 * 2. 运行时添加命令行参数：--spring.profiles.active=shp-test
 */
@SpringBootApplication
public class ShpImportTest {

    public static void main(String[] args) {
        SpringApplication.run(ShpImportTest.class, args);
    }
    
    /**
     * 仅在shp-test配置文件激活时运行
     */
    @Bean
    @Profile("shp-test")
    public CommandLineRunner testShpImport(@Autowired GraphHopperService graphHopperService) {
        return args -> {
            System.out.println("=== 开始测试SHP数据导入 ===");
            
            try {
                // 等待GraphHopperService初始化完成
                Thread.sleep(2000);
                
                // 检查GraphHopper实例是否成功创建
                if (graphHopperService.getHopper() != null) {
                    System.out.println("✓ GraphHopper实例创建成功");
                    
                    // 测试简单的路由查询
                    System.out.println("=== 测试路由查询 ===");
                    
                    // 使用北京的大致坐标进行测试
                    double startLat = 39.9042;
                    double startLng = 116.4074;
                    double endLat = 39.9087;
                    double endLng = 116.3975;
                    
                    GHRequest request = new GHRequest(startLat, startLng, endLat, endLng);
                    request.setProfile("car");
                    
                    GHResponse response = graphHopperService.getHopper().route(request);
                    
                    if (response.hasErrors()) {
                        System.out.println("⚠ 路由查询有错误: " + response.getErrors());
                    } else {
                        System.out.println("✓ 路由查询成功");
                        System.out.println("  距离: " + response.getBest().getDistance() + " 米");
                        System.out.println("  时间: " + response.getBest().getTime() + " 毫秒");
                        System.out.println("  路径点数: " + response.getBest().getPoints().size());
                    }
                    
                } else {
                    System.out.println("✗ GraphHopper实例创建失败");
                }
                
            } catch (Exception e) {
                System.out.println("✗ SHP数据导入测试失败: " + e.getMessage());
                e.printStackTrace();
            }
            
            System.out.println("=== SHP数据导入测试完成 ===");
        };
    }
}