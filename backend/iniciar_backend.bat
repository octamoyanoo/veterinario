@echo off
setlocal
cd /d "%~dp0"
echo ==========================================
echo Iniciando SIRA Backend (Node.js + Express)
echo ==========================================
call npm start
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Ocurrio un error al iniciar el backend.
    pause
)
endlocal
