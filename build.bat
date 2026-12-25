@echo off
setlocal
where java >nul 2>nul || (echo Java 25+ is required. & exit /b 1)
where gradle >nul 2>nul || (echo Gradle 9.9.4+ is required. Install Gradle or open this folder in IntelliJ IDEA. & exit /b 1)
java -version
echo Building Kaktus RunView for Minecraft 26.3...
gradle clean build
if errorlevel 1 exit /b %errorlevel%
echo.
echo Build complete. Check build\libs\ for the JAR.
