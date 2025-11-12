# GraphHopper 8.0 SHP文件导入指南

## 概述

本项目已修复GraphHopper 8.0中SHP文件导入的问题，支持从Shapefile格式的道路数据创建路由图。

## 主要修复内容

### 1. GraphHopper 8.0 API适配
- 更新了`BaseGraph`的创建和使用方式
- 修复了编码管理器（EncodingManager）的API调用
- 更新了Contraction Hierarchies（CH）的准备方式
- 修复了位置索引的初始化（使用Directory参数）

### 2. 核心类修复
- `CustomGraphHopper.java`: 完全重写以适配GraphHopper 8.0
- `GraphHopperService.java`: 添加了`@PostConstruct`注解，自动初始化
- `ShapeFileImporter.java`: 修复了编码值的获取方式
- `ShapeFileReader.java`: 保持不变，GeoTools API兼容

## 配置说明

### 1. 主配置文件 (application.yml)
```yaml
graphhopper:
  graph-cache-location: routing-graph-cache
  datareader:
    file: china
  shp-file: E:/项目/数据处理/北京项目/道路/道路.shp
  use-shp: false  # 设置为true使用SHP文件
```

### 2. SHP测试配置文件 (application-shp-test.yml)
```yaml
graphhopper:
  graph-cache-location: routing-graph-cache-shp
  shp-file: E:/项目/数据处理/北京项目/道路/道路.shp
  use-shp: true
```

## 使用方法

### 1. 使用SHP文件进行路由
1. 修改`application.yml`中的配置：
   ```yaml
   graphhopper:
     shp-file: 你的SHP文件路径
     use-shp: true
   ```

2. 启动应用程序：
   ```bash
   mvn spring-boot:run
   ```

### 2. 测试SHP文件导入
1. 使用SHP测试配置启动：
   ```bash
   mvn spring-boot:run -Dspring.profiles.active=shp-test
   ```

2. 或者直接运行测试类：
   ```bash
   mvn exec:java -Dexec.mainClass="com.tiandiyuntu.mapserver.ShpImportTest" -Dspring.profiles.active=shp-test
   ```

## SHP文件要求

### 1. 文件格式
- 必须是有效的Shapefile格式（.shp, .shx, .dbf等文件）
- 几何类型应为LineString或MultiLineString
- 坐标系建议使用WGS84（EPSG:4326）

### 2. 属性字段
SHP文件应包含以下属性字段（可选）：
- `name` 或 `roadname`: 道路名称
- `type` 或 `roadtype`: 道路类型
- `oneway`: 单向标识（1/true表示单向）
- `speed` 或 `maxspeed`: 最大速度（km/h）

### 3. 道路类型映射
系统会根据道路类型自动设置默认速度：
- highway/motorway: 120 km/h
- trunk: 100 km/h
- primary: 80 km/h
- secondary: 60 km/h
- tertiary: 50 km/h
- residential: 30 km/h
- 其他: 50 km/h

## API使用示例

### 1. 基本路由查询
```java
@Autowired
private GraphHopperService graphHopperService;

// 查询路由
GHResponse response = graphHopperService.route(39.9042, 116.4074, 39.9087, 116.3975);

if (!response.hasErrors()) {
    double distance = response.getBest().getDistance(); // 距离（米）
    long time = response.getBest().getTime(); // 时间（毫秒）
    PointList points = response.getBest().getPoints(); // 路径点
}
```

### 2. 多点路由查询
```java
List<GHPoint> points = Arrays.asList(
    new GHPoint(39.9042, 116.4074),
    new GHPoint(39.9087, 116.3975),
    new GHPoint(39.9123, 116.3901)
);

GHResponse response = graphHopperService.route(points, "car");
```

## 故障排除

### 1. 常见错误
- **SHP file not found**: 检查文件路径是否正确
- **Error importing SHP data**: 检查SHP文件格式和属性字段
- **GraphHopperLocation is not set**: 检查缓存目录配置

### 2. 调试方法
1. 启用详细日志：
   ```yaml
   logging:
     level:
       com.tiandiyuntu.mapserver: DEBUG
       com.graphhopper: INFO
   ```

2. 检查SHP文件：
   - 使用QGIS或ArcGIS验证文件格式
   - 确认几何类型为LineString
   - 检查坐标系是否正确

### 3. 性能优化
- 对于大型SHP文件，建议先进行数据预处理
- 可以设置合适的缓存目录位置
- 考虑使用Contraction Hierarchies提高查询性能

## 依赖说明

项目依赖以下主要库：
- GraphHopper 8.0: 路由引擎
- GeoTools 27.1: SHP文件读取
- Spring Boot 2.7.18: 应用框架

## 注意事项

1. **内存使用**: 大型SHP文件可能需要较多内存
2. **初始化时间**: 首次导入SHP文件可能需要较长时间
3. **缓存**: 导入后的数据会缓存在指定目录，后续启动会更快
4. **坐标系**: 确保SHP文件的坐标系与GraphHopper兼容 