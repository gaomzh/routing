package com.tiandiyuntu.mapserver.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.graphhopper.routing.util.EncodingManager;
import com.graphhopper.storage.BaseGraph;
import com.graphhopper.routing.ev.BooleanEncodedValue;
import com.graphhopper.routing.ev.DecimalEncodedValue;
import com.graphhopper.routing.ev.VehicleAccess;
import com.graphhopper.routing.ev.VehicleSpeed;
import com.graphhopper.util.DistancePlaneProjection;
import com.graphhopper.util.EdgeIteratorState;
import com.tiandiyuntu.mapserver.service.ShapeFileReader.RoadSegment;

/**
 * SHP文件导入器，用于将SHP文件中的道路数据导入到GraphHopper中 适配GraphHopper 8.0，不再实现DataReader接口
 */
@Component
public class ShapeFileImporter {

	private ShapeFileReader shapeFileReader = new ShapeFileReader();

	/**
	 * 导入SHP文件数据到GraphHopper存储中
	 * 
	 * @param shpFilePath     SHP文件路径
	 * @param storage         GraphHopper存储对象
	 * @param encodingManager 编码管理器
	 */
	public void importData(String shpFilePath, BaseGraph storage, EncodingManager encodingManager) {
		try {
			List<RoadSegment> roadSegments = shapeFileReader.readRoads(shpFilePath);
			processRoadSegments(roadSegments, storage, encodingManager);
		} catch (Exception e) {
			throw new RuntimeException("导入SHP文件失败: " + e.getMessage(), e);
		}
	}

	/**
	 * 处理道路段数据
	 */
	private void processRoadSegments(List<RoadSegment> roadSegments, BaseGraph storage,
			EncodingManager encodingManager) {
		// 从编码管理器中获取编码值
		BooleanEncodedValue accessEnc = encodingManager.getBooleanEncodedValue(VehicleAccess.key("car"));
		DecimalEncodedValue speedEnc = encodingManager.getDecimalEncodedValue(VehicleSpeed.key("car"));

		for (RoadSegment segment : roadSegments) {
			List<double[]> points = segment.getPoints();
			if (points == null || points.size() < 2) {
				continue; // 跳过无效的道路段
			}

			// 为每个坐标点创建节点
			int[] nodeIds = new int[points.size()];
			for (int i = 0; i < points.size(); i++) {
				double[] point = points.get(i);
				int nodeId = storage.getNodes();
				storage.getNodeAccess().setNode(nodeId, point[1], point[0]); // latitude, longitude
				nodeIds[i] = nodeId;
			}

			// 创建边连接相邻的节点
			for (int i = 0; i < nodeIds.length - 1; i++) {
				int fromNode = nodeIds[i];
				int toNode = nodeIds[i + 1];

				double[] fromPoint = points.get(i);
				double[] toPoint = points.get(i + 1);

				// 计算距离
				double distance = DistancePlaneProjection.DIST_PLANE.calcDist(fromPoint[1], fromPoint[0], // lat, lon
						toPoint[1], toPoint[0] // lat, lon
				);

				// 创建边
				EdgeIteratorState edge = storage.edge(fromNode, toNode);
				edge.setDistance(distance);

				// 设置速度和访问权限
				double speed = segment.getMaxSpeed() > 0 ? segment.getMaxSpeed()
						: getDefaultSpeed(segment.getRoadType());
				edge.set(speedEnc, speed);
				edge.set(accessEnc, true);

				// 如果不是单向道路，创建反向边
				if (!segment.isOneWay()) {
					EdgeIteratorState reverseEdge = storage.edge(toNode, fromNode);
					reverseEdge.setDistance(distance);
					reverseEdge.set(speedEnc, speed);
					reverseEdge.set(accessEnc, true);
				}
			}
		}
	}

	/**
	 * 根据道路类型获取默认速度
	 */
	private double getDefaultSpeed(String roadType) {
		if (roadType == null)
			return 50.0;

		// 根据道路类型返回合理的默认速度
		switch (roadType) {
		case "1":
			return 130.0;
		case "2":
			return 120.0;
		case "3":
			return 100.0;
		case "4":
			return 90.0;
		case "5":
			return 70.0;
		case "6":
			return 50.0;
		case "7":
			return 30.0;
		case "8":
			return 10.0;
		}

		switch (roadType.toLowerCase()) {
		case "highway":
		case "motorway":
			return 120.0;
		case "trunk":
			return 100.0;
		case "primary":
			return 80.0;
		case "secondary":
			return 60.0;
		case "tertiary":
			return 50.0;
		case "residential":
			return 30.0;
		default:
			return 50.0;
		}

	}
}