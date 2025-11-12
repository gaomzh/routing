package com.tiandiyuntu.mapserver.service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.geotools.data.DataStore;
import org.geotools.data.DataStoreFinder;
import org.geotools.data.FeatureSource;
import org.geotools.feature.FeatureCollection;
import org.geotools.feature.FeatureIterator;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.MultiLineString;
import org.opengis.feature.Property;
import org.opengis.feature.simple.SimpleFeature;
import org.opengis.feature.simple.SimpleFeatureType;
import org.opengis.filter.Filter;
import org.springframework.stereotype.Component;

/**
 * SHP文件读取器，用于读取SHP文件中的道路数据
 */
@Component
public class ShapeFileReader {

	/**
	 * 读取SHP文件中的道路数据
	 * 
	 * @param shpFilePath SHP文件路径
	 * @return 道路数据列表
	 * @throws IOException
	 */
	public List<RoadSegment> readRoads(String shpFilePath) throws IOException {
		List<RoadSegment> roads = new ArrayList<>();

		// 打开SHP文件
		File file = new File(shpFilePath);
		java.util.Map<String, Object> map = new java.util.HashMap<>();
		map.put("url", file.toURI().toURL());

		DataStore dataStore = DataStoreFinder.getDataStore(map);
		String typeName = dataStore.getTypeNames()[0];

		FeatureSource<SimpleFeatureType, SimpleFeature> source = dataStore.getFeatureSource(typeName);
		Filter filter = Filter.INCLUDE;

		FeatureCollection<SimpleFeatureType, SimpleFeature> collection = source.getFeatures(filter);
		try (FeatureIterator<SimpleFeature> features = collection.features()) {
			while (features.hasNext()) {
				SimpleFeature feature = features.next();

				// 获取几何对象
				Geometry geometry = (Geometry) feature.getDefaultGeometry();

				// 处理线几何对象
				if (geometry instanceof LineString) {
					roads.add(processLineString((LineString) geometry, feature));
				} else if (geometry instanceof MultiLineString) {
					MultiLineString multiLine = (MultiLineString) geometry;
					for (int i = 0; i < multiLine.getNumGeometries(); i++) {
						LineString line = (LineString) multiLine.getGeometryN(i);
						roads.add(processLineString(line, feature));
					}
				}
			}
		} finally {
			dataStore.dispose();
		}

		return roads;
	}

	/**
	 * 处理LineString几何对象，提取道路信息
	 * 
	 * @param line    LineString几何对象
	 * @param feature 要素对象
	 * @return 道路段对象
	 */
	private RoadSegment processLineString(LineString line, SimpleFeature feature) {
		RoadSegment road = new RoadSegment();

		// 设置几何信息
		Coordinate[] coordinates = line.getCoordinates();
		List<double[]> points = new ArrayList<>();
		for (Coordinate coord : coordinates) {
			points.add(new double[] { coord.x, coord.y });
		}
		road.setPoints(points);

		// 设置属性信息
		for (Property property : feature.getProperties()) {
			String name = property.getName().getLocalPart();
			Object value = property.getValue();

			// 根据SHP文件的属性结构设置道路信息
			if ("name".equalsIgnoreCase(name) || "pathname".equalsIgnoreCase(name)) {
				road.setName(value != null ? value.toString() : "");
			} else if ("type".equalsIgnoreCase(name) || "roadtype".equalsIgnoreCase(name)) {
				road.setRoadType(value != null ? value.toString() : "");
			} else if ("oneway".equalsIgnoreCase(name)|| "direction".equalsIgnoreCase(name)) {
				road.setOneWay("1".equals(value) || "true".equalsIgnoreCase(value.toString()));
			} else if ("speed".equalsIgnoreCase(name)) {
				try {
					if (value != null) {
						road.setMaxSpeed(Double.parseDouble(value.toString()));
					}
				} catch (NumberFormatException e) {
					// 忽略解析错误
				}
			}else if("speedclass".equalsIgnoreCase(name)) {
				road.setMaxSpeed(getDefaultSpeed(value.toString(),"sw"));
			}
		}

		// 如果没有设置最大速度，根据道路类型设置默认值
		if (road.getMaxSpeed() <= 0) {
			road.setMaxSpeed(getDefaultSpeed(road.getRoadType(),""));
		}

		return road;
	}

	/**
	 * 根据道路类型获取默认速度
	 * 
	 * @param roadType 道路类型
	 * @return 默认速度（km/h）
	 */
	private double getDefaultSpeed(String roadType,String type) {
		if (roadType == null) {
			return 50.0; // 默认城市道路速度
		}

		roadType = roadType.toLowerCase();

		if("sw".equals(roadType)) {
			// 根据道路类型返回合理的默认速度
			if (roadType.contains("1")) {
				return 130.0;
			} else if (roadType.contains("2")) {
				return 120.0;
			} else if (roadType.contains("3")) {
				return 100.0;
			} else if (roadType.contains("4")) {
				return 90.0;
			} else if (roadType.contains("5")) {
				return 70.0;
			} else if (roadType.contains("6")) {
				return 50.0;
			} else if (roadType.contains("7")) {
				return 30.0;
			} else if (roadType.contains("8")) {
				return 10.0;
			} else {
				return 40.0; // 其他道路类型
			}
		}else {
			// 根据道路类型返回合理的默认速度
			if (roadType.contains("highway") || roadType.contains("motorway")) {
				return 120.0;
			} else if (roadType.contains("trunk")) {
				return 80.0;
			} else if (roadType.contains("primary")) {
				return 60.0;
			} else if (roadType.contains("secondary")) {
				return 50.0;
			} else if (roadType.contains("residential") || roadType.contains("living")) {
				return 30.0;
			} else {
				return 40.0; // 其他道路类型
			}
		}
	}

	/**
	 * 道路段数据类
	 */
	public static class RoadSegment {
		private String id;
		private String name;
		private String roadType;
		private boolean oneWay;
		private double maxSpeed;
		private List<double[]> points;

		public String getId() {
			return id;
		}

		public void setId(String id) {
			this.id = id;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getRoadType() {
			return roadType;
		}

		public void setRoadType(String roadType) {
			this.roadType = roadType;
		}

		public boolean isOneWay() {
			return oneWay;
		}

		public void setOneWay(boolean oneWay) {
			this.oneWay = oneWay;
		}

		public double getMaxSpeed() {
			return maxSpeed;
		}

		public void setMaxSpeed(double maxSpeed) {
			this.maxSpeed = maxSpeed;
		}

		public List<double[]> getPoints() {
			return points;
		}

		public void setPoints(List<double[]> points) {
			this.points = points;
		}

	}
}