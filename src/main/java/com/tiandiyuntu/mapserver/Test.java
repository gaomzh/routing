package com.tiandiyuntu.mapserver;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.config.CHProfile;
import com.graphhopper.config.Profile;
import com.graphhopper.util.Instruction;
import com.graphhopper.util.InstructionList;
import com.graphhopper.util.PointList;
import com.graphhopper.util.Translation;

public class Test {

	public static void main(String[] args) {
		String filePath = "D:\\apache-tomcat-9.0.107\\webapps\\mapserver\\data\\OSM\\beijing.osm.pbf";

		GraphHopper hopper = new GraphHopper();

		hopper.setOSMFile(filePath);
		hopper.setGraphHopperLocation("target/routing-graph-cache");

		hopper.setProfiles(new Profile("car").setVehicle("car").setTurnCosts(false));

		hopper.getCHPreparationHandler().setCHProfiles(new CHProfile("car"));

		hopper.importOrLoad();

		GHRequest req = new GHRequest(39.89553, 116.24696, 39.93877, 116.34952).setProfile("car").setLocale("zh");
		GHResponse rsp = hopper.route(req);

		ResponsePath path = rsp.getBest();

		PointList pointList = path.getPoints();
		double distance = path.getDistance();
		long timeInMs = path.getTime();

		Translation translation = hopper.getTranslationMap().getWithFallBack(Locale.CHINA);
		InstructionList instructions = path.getInstructions();
		// iterate over all turn instructions

		// 生成导航指令
		// TranslationMap translationMap = new TranslationMap().doImport();

		StringBuilder instructionsText = new StringBuilder();
		for (Instruction instruction : instructions) {
			instructionsText.append(instruction.getTurnDescription(translation)).append(" (")
					.append(Math.round(instruction.getDistance())).append(" 米)\n");
		}

		System.out.println(instructionsText.toString());

		// 转换为 GeoJSON
		double[][] coordinates = new double[pointList.size()][2];
		for (int i = 0; i < pointList.size(); i++) {
			coordinates[i][0] = pointList.getLon(i);
			coordinates[i][1] = pointList.getLat(i);
		}

		Map<String, Object> geoJson = new HashMap<>();
		geoJson.put("type", "Feature");
		Map<String, Object> geometry = new HashMap<>();
		geometry.put("type", "LineString");
		geometry.put("coordinates", coordinates);
		geoJson.put("geometry", geometry);

		Map<String, Object> properties = new HashMap<>();
		properties.put("distance", distance);
		properties.put("time", timeInMs / 1000.0); // 转换为秒
		geoJson.put("properties", properties);
		ObjectMapper oMapper = new ObjectMapper();

		try {
			System.out.println(oMapper.writeValueAsString(geoJson));
		} catch (JsonProcessingException e) {
			// TODO 自动生成的 catch 块
			e.printStackTrace();
		}

	}
}
