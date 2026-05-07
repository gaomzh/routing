package com.tiandiyuntu.mapserver.service;

import java.io.File;
import java.util.List;

import javax.annotation.PostConstruct;

import com.graphhopper.GraphHopperConfig;
import com.graphhopper.json.Statement;
import com.graphhopper.util.CustomModel;
import com.graphhopper.util.GHUtility;
import com.graphhopper.util.TurnCostsConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.config.CHProfile;
import com.graphhopper.config.Profile;
import com.graphhopper.util.Parameters;
import com.graphhopper.util.shapes.GHPoint;

/**
 * GraphHopper服务，提供路由功能
 */
@Service
public class GraphHopperService {

	@Value("${graphhopper.graph-cache-location}")
	private String graphCacheLocation;

	@Value("${graphhopper.datareader.file}")
	private String osmFile;

	@Value("${graphhopper.shp-file:}")
	private String shpFile;

	@Value("${graphhopper.use-shp:false}")
	private boolean useShp;

	private GraphHopper hopper;

	/**
	 * 初始化GraphHopper - 在Spring容器启动后自动调用
	 */
	@PostConstruct
	public void init() {
		try {
			System.out.println("=== 开始初始化GraphHopper ===");
			//System.out.println("使用SHP文件: " + useShp);
			//System.out.println("SHP文件路径: " + shpFile);
			System.out.println("OSM文件路径: " + osmFile);
			System.out.println("缓存位置: " + graphCacheLocation);
			
			if (useShp) {
				initWithShp();
			} else {
				initWithOsm();
			}
			
			System.out.println("=== GraphHopper初始化完成 ===");
		} catch (Exception e) {
			System.err.println("=== GraphHopper初始化失败 ===");
			System.err.println("错误信息: " + e.getMessage());
			e.printStackTrace();
			throw new RuntimeException("Failed to initialize GraphHopper", e);
		}
	}

	/**
	 * 使用OSM文件初始化GraphHopper
	 */
	private void initWithOsm() {
		// 检查OSM文件是否存在
		File osmFileObj = new File(osmFile);
		if (!osmFileObj.exists()) {
			throw new RuntimeException("OSM file not found: " + osmFile);
		}

		// 创建GraphHopper实例
		hopper = new GraphHopper();
		hopper.setGraphHopperLocation(graphCacheLocation);
		hopper.setOSMFile(osmFile);


		hopper.setEncodedValuesString("car_access, car_average_speed, road_access, road_environment, max_speed, ferry_speed");
		hopper.setProfiles(new Profile("car").setCustomModel(GHUtility.loadCustomModelFromJar("car.json")));

        // this enables speed mode for the profile we called car
        hopper.getCHPreparationHandler().setCHProfiles(new CHProfile("car"));

		// 导入或加载数据
		hopper.importOrLoad();
	}

	/**
	 * 使用SHP文件初始化GraphHopper
	 */
	private void initWithShp() {
		// 检查SHP文件是否存在
		File shpFileObj = new File(shpFile);
		if (!shpFileObj.exists()) {
			throw new RuntimeException("SHP file not found: " + shpFile);
		}

		// 创建自定义GraphHopper实例
		CustomGraphHopper customHopper = new CustomGraphHopper();
		customHopper.setGraphHopperLocation(graphCacheLocation);
		customHopper.setSHPFile(shpFile);

		// 设置配置文件
		hopper.setProfiles(new Profile("car").setCustomModel(GHUtility.loadCustomModelFromJar("car.json")));
		customHopper.getCHPreparationHandler().setCHProfiles(new CHProfile("car"));

		// 设置SHP文件导入器
		ShapeFileImporter importer = new ShapeFileImporter();
		customHopper.setShapeFileImporter(importer);

		// 导入或加载数据
		customHopper.importOrLoad();

		hopper = customHopper;
	}

	/**
	 * 根据起点和终点坐标查询路由
	 * 
	 * @param startLat 起点纬度
	 * @param startLng 起点经度
	 * @param endLat   终点纬度
	 * @param endLng   终点经度
	 * @return 路由响应
	 */
	public GHResponse route(double startLat, double startLng, double endLat, double endLng) {
		// 确保GraphHopper已经初始化
		if (hopper == null) {
			throw new IllegalStateException("GraphHopper not initialized. Call init() first.");
		}
		
		// 创建请求
		GHRequest req = new GHRequest(startLat, startLng, endLat, endLng);
		req.setProfile("car");
		req.setAlgorithm(Parameters.Algorithms.DIJKSTRA_BI);

		// 执行路由查询
		return hopper.route(req);
	}

	/**
	 * 根据GHPoint列表查询路由
	 * 
	 * @param points GHPoint列表
	 * @return 路由响应
	 */
	public GHResponse route(List<GHPoint> points, String profile) {
		// 确保GraphHopper已经初始化
		if (hopper == null) {
			throw new IllegalStateException("GraphHopper not initialized. Call init() first.");
		}
		
		// 创建请求
		GHRequest req = new GHRequest(points);
		req.setProfile(profile);
		req.setAlgorithm(Parameters.Algorithms.DIJKSTRA_BI);

		// 执行路由查询
		return hopper.route(req);
	}

	/**
	 * 获取GraphHopper实例
	 * @return GraphHopper实例
	 */
	public GraphHopper getHopper() {
		return hopper;
	}
}
