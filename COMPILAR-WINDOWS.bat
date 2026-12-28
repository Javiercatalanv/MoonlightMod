@echo off
setlocal
cd /d "%~dp0"
echo MoonLight Palacio - requiere JDK 21 e Internet para descargar Gradle y NeoForge
java -classpath "gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain --console=plain build runPrueba
if errorlevel 1 (
 echo No se pudo completar la compilacion o las pruebas. Revisa el mensaje anterior.
 pause
 exit /b 1
)
echo Compilacion y pruebas correctas. Busca el JAR en build\libs
start "" "build\libs"
pause
