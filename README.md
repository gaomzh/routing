# GraphHopper 路由服务

这是一个基于GraphHopper的路由规划服务，支持使用OSM数据或自定义SHP数据作为数据源。

## 功能特性

- 支持使用OSM数据进行路由规划
- 支持使用自定义SHP数据进行路由规划
- 提供RESTful API接口
- 返回GeoJSON格式的路由结果

## 配置说明

在`application.yml`中配置：

```yaml
# 数据配置
data: china  # OSM数据文件路径

# SHP文件配置
shp:
  file: e:/data/roads.shp  # SHP文件路径
use:
  shp: false  # 设置为true时使用SHP文件，false时使用OSM文件
```

## SHP文件要求

SHP文件应包含道路网络数据，至少需要包含以下字段：

- 几何字段：LineString或MultiLineString类型，表示道路的几何形状
- 名称字段：name或roadname，表示道路名称
- 类型字段：type或roadtype，表示道路类型
- 单行道字段：oneway，表示是否为单行道（可选）
- 速度字段：speed或maxspeed，表示最大速度（可选）

如果SHP文件中没有速度字段，系统会根据道路类型自动分配默认速度。

## 使用方法

### 使用OSM数据

1. 在`application.yml`中设置`data`为OSM文件路径
2. 确保`use.shp`设置为`false`
3. 启动应用

### 使用SHP数据

1. 在`application.yml`中设置`shp.file`为SHP文件路径
2. 将`use.shp`设置为`true`
3. 启动应用

### 测试SHP数据导入

可以使用以下命令测试SHP数据导入功能：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=shp-test
```

## API接口

### 路由规划

```
GET /route?points={lon1},{lat1},{lon2},{lat2}&profile=car
```

参数说明：
- `points`: 路由点的经纬度坐标，格式为`{lon1},{lat1},{lon2},{lat2},...`
- `profile`: 路由配置文件，默认为`car`

返回GeoJSON格式的路由结果，包含路径几何、距离、时间和导航指令。

## 示例

```
GET /route?points=116.3,39.9,116.4,39.95&profile=car
```

## 开发说明

### 添加新的数据源

如果需要支持其他类型的数据源，可以参考`ShapeFileImporter`的实现方式，创建新的数据导入器。

### 自定义路由配置

可以在`GraphHopperService`中添加新的路由配置文件，例如步行、自行车等。


# 2026年4月29日最新修改
## 1、只支持post请求，请求参数放在body中，如：
```
{
    "points":"31.170772126334057,30.058281048469283,31.3511006020392,30.02234720505484", //起始点和途径点都放在一起。
    "avoidPolygon":{  //避让区域，需要将点或者线转换成面，这是一个geojson
        "type": "FeatureCollection",
        "features": [{
            "type": "Feature",
            "id": "custom1",
            "geometry": {
                "type": "Polygon",
                "coordinates": [
                    [
                        [31.242693, 30.051457],
                        [31.246276, 30.051494],
                        [31.245933, 30.048977],
                        [31.242972, 30.048643],
                        [31.242693, 30.051457]
                    ]
                ]
            }
        }]
    },
    "locale":"cn",  //设置返回语言
    "vehicleType":"car",  //设定类型car,foot,bike
    "algorithm":"alternative_route" //设定算法 alternative_route，astarbi，astar，dijkstra_one_to_many，dijkstrabi，dijkstra
}
```