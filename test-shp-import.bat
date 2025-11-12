@echo off
echo ========================================
echo GraphHopper 8.0 SHP文件导入测试
echo ========================================
echo.
echo 选择测试模式:
echo 1. 简单测试 (simple-test)
echo 2. SHP导入测试 (shp-test)
echo.
set /p choice="请输入选择 (1 或 2): "

echo.
echo 正在编译项目...
call mvn clean compile

if %ERRORLEVEL% NEQ 0 (
    echo 编译失败，请检查错误信息
    pause
    exit /b 1
)

echo.
echo 编译成功，正在启动测试...
echo.

if "%choice%"=="1" (
    echo 启动简单测试...
    call mvn spring-boot:run -Dspring.profiles.active=simple-test
) else (
    echo 启动SHP导入测试...
    call mvn spring-boot:run -Dspring.profiles.active=shp-test
)

echo.
echo 测试完成
pause 