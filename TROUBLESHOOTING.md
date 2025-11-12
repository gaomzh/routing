# GraphHopper 8.0 故障排除指南

## 错误："Do a successful call to load or importOrLoad before routing"

### 问题描述
这个错误表明GraphHopper没有正确初始化，在尝试进行路由查询之前没有成功调用`load()`或`importOrLoad()`方法。

### 原因分析
1. **GraphHopper内部状态未正确设置**: 自定义的`CustomGraphHopper`类没有正确设置GraphHopper的内部存储和索引
2. **反射设置失败**: 使用反射设置内部状态可能失败
3. **初始化顺序问题**: 在GraphHopper完全初始化之前就尝试进行路由查询

### 解决方案

#### 1. 增强错误检查
在路由方法中添加了初始化检查：
```java
public GHResponse route(double startLat, double startLng, double endLat, double endLng) {
    // 确保GraphHopper已经初始化
    if (hopper == null) {
        throw new IllegalStateException("GraphHopper not initialized. Call init() first.");
    }
    
    // 创建请求并执行路由
    GHRequest req = new GHRequest(startLat, startLng, endLat, endLng);
    req.setProfile("car");
    return hopper.route(req);
}
```

#### 2. 改进初始化过程
在`CustomGraphHopper`中添加了详细的初始化日志：
```java
@Override
public GraphHopper importOrLoad() {
    System.out.println("=== 开始导入SHP数据 ===");
    
    // 详细的初始化步骤...
    
    // 设置GraphHopper内部状态
    try {
        java.lang.reflect.Field storageField = GraphHopper.class.getDeclaredField("baseGraph");
        storageField.setAccessible(true);
        storageField.set(this, baseGraph);
        
        java.lang.reflect.Field locationIndexField = GraphHopper.class.getDeclaredField("locationIndex");
        locationIndexField.setAccessible(true);
        locationIndexField.set(this, locationIndex);
    } catch (Exception e) {
        System.err.println("设置GraphHopper内部状态失败: " + e.getMessage());
    }
    
    return this;
}
```

#### 3. 添加路由方法重写
在`CustomGraphHopper`中重写了`route`方法：
```java
@Override
public GHResponse route(GHRequest request) {
    // 确保GraphHopper已经正确初始化
    if (baseGraph == null || locationIndex == null) {
        throw new IllegalStateException("GraphHopper not properly initialized. Call importOrLoad() first.");
    }
    
    // 使用我们自己的存储和索引进行路由
    return super.route(request);
}
```

### 测试方法

#### 1. 使用简单测试
```bash
# 运行简单测试
mvn spring-boot:run -Dspring.profiles.active=simple-test
```

#### 2. 使用SHP导入测试
```bash
# 运行SHP导入测试
mvn spring-boot:run -Dspring.profiles.active=shp-test
```

#### 3. 使用测试脚本
```bash
# 运行测试脚本，选择测试模式
test-shp-import.bat
```

### 调试步骤

#### 1. 检查初始化日志
查看控制台输出，确认以下步骤是否成功：
- "=== 开始初始化GraphHopper ==="
- "创建编码管理器..."
- "创建GraphHopper存储..."
- "开始导入SHP数据..."
- "创建位置索引..."
- "设置GraphHopper内部状态..."
- "=== GraphHopper初始化完成 ==="

#### 2. 检查错误信息
如果出现错误，查看具体的错误信息：
- SHP文件路径是否正确
- 文件是否存在
- 编码管理器创建是否成功
- 存储创建是否成功

#### 3. 验证配置
检查`application.yml`或`application-shp-test.yml`中的配置：
```yaml
graphhopper:
  graph-cache-location: routing-graph-cache-shp
  shp-file: E:/项目/数据处理/北京项目/道路/道路.shp
  use-shp: true
```

### 常见问题

#### 1. SHP文件不存在
**错误**: `SHP file not found`
**解决**: 检查SHP文件路径是否正确，文件是否存在

#### 2. 编码管理器创建失败
**错误**: `Error creating encoding manager`
**解决**: 检查GraphHopper 8.0的编码管理器API使用是否正确

#### 3. 存储创建失败
**错误**: `Error creating storage`
**解决**: 检查Directory和BaseGraph的创建是否正确

#### 4. 位置索引创建失败
**错误**: `Failed to create location index`
**解决**: 检查LocationIndexTree的构造函数参数是否正确

### 预防措施

1. **添加详细日志**: 在关键步骤添加日志输出
2. **错误检查**: 在每个重要操作后检查是否成功
3. **配置验证**: 在初始化前验证配置参数
4. **状态检查**: 在路由前检查GraphHopper状态

### 联系支持

如果问题仍然存在，请提供：
1. 完整的错误日志
2. 配置文件内容
3. SHP文件信息（格式、大小等）
4. 系统环境信息 