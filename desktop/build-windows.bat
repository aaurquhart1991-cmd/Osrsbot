@echo off
cd /d "%~dp0"
if not exist build mkdir build
javac -d build src\Osrsbot.java || exit /b 1
jar --create --file build\Osrsbot.jar --main-class Osrsbot -C build Osrsbot.class || exit /b 1
jpackage --type app-image --name Osrsbot --input build --main-jar Osrsbot.jar --dest dist || exit /b 1
echo Launch dist\Osrsbot\Osrsbot.exe
