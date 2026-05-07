package com.tiandiyuntu.mapserver;

import java.util.*;

import com.bedatadriven.jackson.datatype.jts.JtsModule;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.graphhopper.GHRequest;
import com.graphhopper.json.Statement;
import com.graphhopper.util.*;
import com.tiandiyuntu.mapserver.dto.RouteRequest;
import org.apache.commons.lang3.StringUtils;
import org.locationtech.jts.geom.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.shapes.GHPoint;
import com.tiandiyuntu.mapserver.service.GraphHopperService;


@Controller
public class RoutingController {

	@Autowired
	private GraphHopperService graphHopperService;

	private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JtsModule());

	@ResponseBody
	@PostMapping("/route")
	public Map<String, Object> rout(@RequestBody RouteRequest routeRequest) {
		String locale = routeRequest.getLocale();
		String[] pointsStrings = routeRequest.getPoints().split(",");
		List<GHPoint> listPoints = new ArrayList<GHPoint>();
		for (int i = 0; i < pointsStrings.length; i += 2) {
			double lon = Double.parseDouble(pointsStrings[i]);
			double lat = Double.parseDouble(pointsStrings[i + 1]);
			GHPoint point = new GHPoint(lat, lon);
			listPoints.add(point);
		}

		GHRequest req = new GHRequest();
		GraphHopper hopper = this.graphHopperService.getHopper();

		req.setPoints(listPoints);
		req.setProfile(routeRequest.getVehicleType());
		req.setLocale(routeRequest.getLocale());
		req.setAlgorithm(routeRequest.getAlgorithm());

		if(routeRequest.getAvoidPolygon()!=null) {
            try {
				String str = routeRequest.getAvoidPolygon().toString();
                CustomModel customModel = createCustomModel(str);
				req.setCustomModel(customModel);
				req.getHints().putObject(Parameters.CH.DISABLE,true);
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
		}
		req.getHints().putObject("way_point_max_distance",20);
		GHResponse response = hopper.route(req);

		List<ResponsePath> list = response.getAll();

		Map<String, Object> geojson = new HashMap<>();
		geojson.put("type","FeatureCollection");
		List<Map<String, Object>> features = new ArrayList<>();

		Translation translation = hopper.getTranslationMap().getWithFallBack(Helper.getLocale(locale));

		for(ResponsePath path : list) {
			// 转换为 GeoJSON
			PointList pointsList = path.getPoints();
			double[][] coordinates = new double[pointsList.size()][2];
			for (int i = 0; i < pointsList.size(); i++) {
				coordinates[i][0] = pointsList.getLon(i);
				coordinates[i][1] = pointsList.getLat(i);
			}

			InstructionList instructions = path.getInstructions();

			List<Map<String, Object>> instructionList = new ArrayList<>();
			for (Instruction instruction : instructions) {
				Map<String, Object> instr = new HashMap<>();
				instr.put("distance",distanceTransformation(instruction.getDistance(),locale));
				instr.put("time",timeTransformation(instruction.getTime(),locale));
				instr.put("text",instruction.getTurnDescription(translation));
				instr.put("points",instruction.getPoints().toLineString(false).toText());
				instructionList.add(instr);
			}

			Map<String, Object> feature = new HashMap<>();
			feature.put("type", "Feature");
			Map<String, Object> geometry = new HashMap<>();
			geometry.put("type", "LineString");
			geometry.put("coordinates", coordinates);
			feature.put("geometry", geometry);

			Map<String, Object> properties = new HashMap<>();
			properties.put("distance", distanceTransformation(path.getDistance(),locale));
			properties.put("time", timeTransformation(path.getTime(),locale)); // 转换为秒
			feature.put("properties", properties);
			properties.put("instructions", instructionList);

			features.add(feature);
		}

		geojson.put("features", features);
		return geojson;
	}

	private CustomModel createCustomModel(String polygons) throws JsonProcessingException {
		CustomModel customModel = new CustomModel();
		JsonFeatureCollection featureCollection = objectMapper.readValue(polygons,JsonFeatureCollection.class);
		List<JsonFeature> list = featureCollection.getFeatures();
		for(JsonFeature feature : list) {
			String id= feature.getId();
			if(id ==null || id.isEmpty()){
				id="avoid_polygon_"+Math.random();
			}
			customModel.addToSpeed(Statement.If("in_"+id, Statement.Op.MULTIPLY,"0"));
		}
		customModel.setAreas(featureCollection);
		return customModel;
	}

	/**
	 * 把 米转换为千米
	 * @param distance
	 * @return
	 */
	private String distanceTransformation(double distance,String locale){
		String distanceString = "";

		if(locale.equalsIgnoreCase("zh") || locale.equalsIgnoreCase("cn")){
			if(distance > 500){
				distanceString = String.format("%.2f千米", distance / 1000.0);
			}else{
				distanceString = String.format("%.0f米", distance);
			}
		}else{
			if(distance > 500){
				distanceString = String.format("%.2fkm", distance / 1000.0);
			}else{
				distanceString = String.format("%.0fm", distance);
			}
		}
		return distanceString;
	}


	/**
	 * 把时间转换成 时分秒
	 * @param time
	 * @return
	 */
	private String timeTransformation(double time,String locale){

		int seconds = Integer.parseInt(String.format("%.0f",time / 1000.0));

		int h = (int) (seconds/3600);
		int m= (int) (seconds%3600 / 60);
		int s = (int) (seconds%3600) % 60;

		if(locale.equalsIgnoreCase("zh") || locale.equalsIgnoreCase("cn")){
			if(h>0){
				return String.format("%02d小时%02d分%02d秒",h,m,s);
			}else if(m>0){
				return String.format("%02d分%02d秒",m,s);
			}else{
				return String.format("%02d秒",s);
			}
		}else{
			if(h>0){
				return String.format("%02d h %02d min %02d s",h,m,s);
			}else if(m>0){
				return String.format("%02d min %02d s",m,s);
			}else{
				return String.format("%02d s",s);
			}
		}

	}

}
