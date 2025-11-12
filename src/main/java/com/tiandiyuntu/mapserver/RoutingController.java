package com.tiandiyuntu.mapserver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.Instruction;
import com.graphhopper.util.InstructionList;
import com.graphhopper.util.PointList;
import com.graphhopper.util.Translation;
import com.graphhopper.util.shapes.GHPoint;
import com.tiandiyuntu.mapserver.service.GraphHopperService;

@Controller
public class RoutingController {

	@Autowired
	private GraphHopperService graphHopperService;

	@Autowired
	private ObjectMapper objectMapper;

	@ResponseBody
	@RequestMapping("/route")
	public Map<String, Object> rout(@RequestParam String points, @RequestParam(defaultValue = "car") String profile) {

		String[] pointsStrings = points.split(",");
		List<GHPoint> listPoints = new ArrayList<GHPoint>();
		for (int i = 0; i < pointsStrings.length; i += 2) {
			Double lon = Double.valueOf(pointsStrings[i]);
			Double lat = Double.valueOf(pointsStrings[i + 1]);
			GHPoint point = new GHPoint(lat, lon);
			listPoints.add(point);
		}

		GHResponse response = graphHopperService.route(listPoints, profile);

		ResponsePath path = response.getBest();

		// 转换为 GeoJSON
		PointList pointsList = path.getPoints();
		double[][] coordinates = new double[pointsList.size()][2];
		for (int i = 0; i < pointsList.size(); i++) {
			coordinates[i][0] = pointsList.getLon(i);
			coordinates[i][1] = pointsList.getLat(i);
		}
		GraphHopper hopper = new GraphHopper();
		Translation translation = hopper.getTranslationMap().getWithFallBack(Locale.CHINA);
		InstructionList instructions = path.getInstructions();

		StringBuilder instructionsText = new StringBuilder();
		for (Instruction instruction : instructions) {
			instructionsText.append(instruction.getTurnDescription(translation)).append(" (")
					.append(Math.round(instruction.getDistance())).append(" 米)\n");
		}

		List<Map<String, Object>> instructionList = new ArrayList<>();
		for (Instruction instruction : instructions) {
			Map<String, Object> instr = new HashMap<>();
			instr.put("text", instruction.getName());
			instr.put("distance", Math.round(instruction.getDistance()));
			instr.put("time", Math.round(instruction.getTime() / 1000.0)); // 转换为秒
			instr.put("sign", instruction.getSign()); // 转向指令代码
			instructionList.add(instr);
		}

		Map<String, Object> geoJson = new HashMap<>();
		geoJson.put("type", "Feature");
		Map<String, Object> geometry = new HashMap<>();
		geometry.put("type", "LineString");
		geometry.put("coordinates", coordinates);
		geoJson.put("geometry", geometry);

		Map<String, Object> properties = new HashMap<>();
		properties.put("distance", Math.round(path.getDistance()));
		properties.put("time", Math.round(path.getTime() / 1000.0)); // 转换为秒
		geoJson.put("properties", properties);
		properties.put("instructions", instructionList);

		return geoJson;
	}

}
