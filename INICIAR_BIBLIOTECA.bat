@echo off
setlocal
cd /d "%~dp0"
echo ==============================================
echo       SISTEMA DE BIBLIOTECA UTS - LOCAL
echo ==============================================
where java >nul 2>nul || (echo ERROR: Instale Java 17 o superior. & pause & exit /b 1)
where docker >nul 2>nul || (echo ERROR: Instale e inicie Docker Desktop. & pause & exit /b 1)
echo Iniciando MongoDB y su replica set automaticamente...
docker compose up -d --wait
if errorlevel 1 (echo ERROR: No fue posible iniciar MongoDB. Revise Docker Desktop. & pause & exit /b 1)
echo Iniciando la aplicacion web...
call mvnw.cmd spring-boot:run
pause
