@echo off
rem Compila y ejecuta el sistema (requiere JDK 17 o superior). Usa la base SQLite de lib\.
cd /d "%~dp0"
if exist out\terminal rmdir /s /q out\terminal
mkdir out\terminal
javac -encoding UTF-8 -cp "lib\*" -d out\terminal -sourcepath src src\principal\Main.java
if errorlevel 1 goto error
java --enable-native-access=ALL-UNNAMED -cp "out\terminal;lib\*" principal.Main
if errorlevel 1 goto error
exit /b 0
:error
echo.
echo No se pudo compilar o ejecutar. Verifique que el JDK este instalado y en el PATH.
pause
exit /b 1