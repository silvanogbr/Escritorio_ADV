@echo off
setlocal
set "BACKEND_DIR=%~dp0"
set "OUT_DIR=%BACKEND_DIR%out"
set "SOURCE=%BACKEND_DIR%src\br\com\icarosimao\api\LocalApiServer.java"

where javac >nul 2>nul
if errorlevel 1 (
  echo JDK nao encontrado. Instale um JDK 8 ou superior para compilar a API.
  pause
  exit /b 1
)

if not exist "%OUT_DIR%" mkdir "%OUT_DIR%"
javac -encoding UTF-8 -source 1.8 -target 1.8 -d "%OUT_DIR%" "%SOURCE%"
if errorlevel 1 (
  echo Falha ao compilar a API.
  pause
  exit /b 1
)

java -cp "%OUT_DIR%" br.com.icarosimao.api.LocalApiServer
endlocal
