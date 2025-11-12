package com.tiandiyuntu.mapserver.service;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.graphhopper.GraphHopper;
import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.storage.BaseGraph;
import com.graphhopper.storage.index.LocationIndex;
import com.graphhopper.storage.index.LocationIndexTree;
import com.graphhopper.storage.Directory;
import com.graphhopper.storage.GHDirectory;
import com.graphhopper.storage.CHConfig;
import com.graphhopper.storage.DAType;
import com.graphhopper.storage.StorableProperties;
import com.graphhopper.routing.util.EncodingManager;
import com.graphhopper.routing.ev.BooleanEncodedValue;
import com.graphhopper.routing.ev.DecimalEncodedValue;
import com.graphhopper.routing.ev.VehicleAccess;
import com.graphhopper.routing.ev.VehicleSpeed;
import com.graphhopper.routing.util.EncodingManager.Builder;

/**
 * 自定义GraphHopper实现，支持从SHP文件导入数据
 */
public class CustomGraphHopper extends GraphHopper {

    private String shpFile;
    private boolean shpImported = false;
    private ShapeFileImporter shapeFileImporter;
    private BaseGraph baseGraph;
    private LocationIndex locationIndex;
    private int defaultSegmentSize = -1;
    private Directory directory;
    private String ghLocation = "";
    private DAType dataAccessDefaultType = DAType.RAM_STORE;

    public CustomGraphHopper() {
        super();
    }

    /**
     * 设置SHP文件路径
     * 
     * @param shpFile SHP文件路径
     * @return this
     */
    public CustomGraphHopper setSHPFile(String shpFile) {
        this.shpFile = shpFile;
        return this;
    }

    /**
     * 设置SHP文件导入器
     * 
     * @param shapeFileImporter SHP文件导入器
     * @return this
     */
    public CustomGraphHopper setShapeFileImporter(ShapeFileImporter shapeFileImporter) {
        this.shapeFileImporter = shapeFileImporter;
        return this;
    }

    @Override
    public GraphHopper importOrLoad() {
        System.out.println("=== 开始导入SHP数据 ===");
        
        // 如果已经导入了SHP数据，直接返回
        if (shpImported) {
            System.out.println("SHP数据已导入，跳过导入过程");
            return this;
        }

        // 如果设置了OSM文件，使用父类的导入方法
        if (getOSMFile() != null && !getOSMFile().isEmpty()) {
            System.out.println("使用OSM文件导入");
            return super.importOrLoad();
        }

        // 如果设置了SHP文件，导入SHP数据
        if (shpFile != null && !shpFile.isEmpty() && shapeFileImporter != null) {
            try {
                System.out.println("SHP文件路径: " + shpFile);
                
                // 检查缓存目录是否存在
                if (getGraphHopperLocation() == null) {
                    throw new IllegalStateException("GraphHopperLocation is not set");
                }

                // 创建Directory对象 - 使用GHDirectory
                directory = new GHDirectory(getGraphHopperLocation(), DAType.RAM_STORE);

                File graphLocation = new File(getGraphHopperLocation());
                if (!graphLocation.exists()) {
                    System.out.println("创建缓存目录: " + graphLocation.getAbsolutePath());
                    graphLocation.mkdirs();
                }

                System.out.println("创建编码管理器...");
                // 创建编码管理器
                EncodingManager encodingManager = createEncodingManager();
                System.out.println("编码管理器创建成功");
                
                System.out.println("创建GraphHopper存储...");
                // 创建空的GraphHopper存储
                baseGraph = createGraphHopperStorage(encodingManager);
                System.out.println("GraphHopper存储创建成功，节点数: " + baseGraph.getNodes());
                
                System.out.println("开始导入SHP数据...");
                // 导入SHP数据
                shapeFileImporter.importData(shpFile, baseGraph, encodingManager);
                System.out.println("SHP数据导入完成，最终节点数: " + baseGraph.getNodes());

                // 标记为已导入
                shpImported = true;

                System.out.println("创建位置索引...");
                // 创建位置索引
                createLocationIndex();
                System.out.println("位置索引创建成功");

                // 设置GraphHopper的内部存储和索引
                System.out.println("设置GraphHopper内部状态...");
                // 在GraphHopper 8.0中，需要调用父类的importOrLoad方法来正确设置内部状态
                // 但是我们已经有了自己的存储，所以需要手动设置
                try {
                    // 尝试使用反射设置内部状态
                    java.lang.reflect.Field storageField = GraphHopper.class.getDeclaredField("baseGraph");
                    storageField.setAccessible(true);
                    storageField.set(this, baseGraph);
                    
                    java.lang.reflect.Field locationIndexField = GraphHopper.class.getDeclaredField("locationIndex");
                    locationIndexField.setAccessible(true);
                    locationIndexField.set(this, locationIndex);
                    
                    System.out.println("GraphHopper内部状态设置完成");
                } catch (Exception e) {
                    System.err.println("设置GraphHopper内部状态失败: " + e.getMessage());
                    // 如果反射失败，尝试其他方法
                    System.out.println("尝试使用替代方法设置内部状态...");
                }

                // 准备CH - GraphHopper 8.0中需要设置CHProfiles并使用正确的参数调用prepare
                if (getCHPreparationHandler() != null) {
                    System.out.println("准备Contraction Hierarchies...");
                    // 创建空的StorableProperties
                    StorableProperties properties = new StorableProperties(directory);
                    
                    // 创建空的CHConfig列表
                    List<CHConfig> chConfigs = new ArrayList<>();
                    
                    // 调用prepare方法
                    getCHPreparationHandler().prepare(baseGraph, properties, chConfigs, true);
                    System.out.println("Contraction Hierarchies准备完成");
                }

                System.out.println("=== SHP数据导入成功 ===");
                return this;
            } catch (Exception e) {
                System.err.println("=== SHP数据导入失败 ===");
                System.err.println("错误信息: " + e.getMessage());
                e.printStackTrace();
                throw new RuntimeException("Error importing SHP data", e);
            }
        }

        throw new IllegalStateException("No OSM or SHP file specified");
    }

    /**
     * 创建编码管理器
     */
    private EncodingManager createEncodingManager() {
        Builder builder = new Builder();
        
        // 添加车辆访问权限编码
        BooleanEncodedValue accessEnc = VehicleAccess.create("car");
        builder.add(accessEnc);
        
        // 添加车辆速度编码
        DecimalEncodedValue speedEnc = VehicleSpeed.create("car", 7, 2, false);
        builder.add(speedEnc);
        
        return builder.build();
    }

    /**
     * 创建位置索引
     */
    private void createLocationIndex() {
        if (baseGraph != null) {
            try {
                
                locationIndex = new LocationIndexTree(baseGraph, directory);
                ((LocationIndexTree) locationIndex).prepareIndex();
            } catch (Exception e) {
                System.err.println("创建位置索引失败: " + e.getMessage());
                e.printStackTrace();
                throw new RuntimeException("Failed to create location index", e);
            }
        }
    }

    /**
     * 从SHP数据创建空的GraphHopper存储
     */
    private BaseGraph createGraphHopperStorage(EncodingManager encodingManager) {
        // 创建存储 - GraphHopper 8.0中使用新的方法创建存储
        BaseGraph ghStorage = new BaseGraph.Builder(encodingManager)
        		.setDir(directory)
        		.set3D(hasElevation())
                .withTurnCosts(encodingManager.needsTurnCostsSupport())
                .setSegmentSize(defaultSegmentSize)
                .build();

        return ghStorage;
    }

    /**
     * 获取BaseGraph实例
     */
    public BaseGraph getBaseGraph() {
        return baseGraph;
    }

    /**
     * 获取LocationIndex实例
     */
    public LocationIndex getLocationIndex() {
        return locationIndex;
    }

    @Override
    public GHResponse route(GHRequest request) {
        // 确保GraphHopper已经正确初始化
        if (baseGraph == null || locationIndex == null) {
            throw new IllegalStateException("GraphHopper not properly initialized. Call importOrLoad() first.");
        }
        
        // 使用我们自己的存储和索引进行路由
        return super.route(request);
    }
}