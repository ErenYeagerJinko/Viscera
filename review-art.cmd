@echo off
setlocal
pushd "%~dp0" || exit /b 1
set "fxver=21.0.2"
set "fxroot=%USERPROFILE%\.m2\repository\org\openjfx"
set "fx=%fxroot%\javafx-base\%fxver%\javafx-base-%fxver%-win.jar;%fxroot%\javafx-graphics\%fxver%\javafx-graphics-%fxver%-win.jar;%fxroot%\javafx-controls\%fxver%\javafx-controls-%fxver%-win.jar"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist "target\art-preview" mkdir "target\art-preview"
set "viewer=AssetPreview"
if /i "%~1"=="floor" set "viewer=FloorPreview"
if /i "%~1"=="benchmark" set "viewer=FloorBenchmark"
set "entry=com.viscera.client.ui.render.%viewer%"
set "source=src\test\java\com\viscera\client\ui\render\%viewer%.java"
if /i "%~1"=="game" (
    set "entry=com.viscera.client.Launcher"
    set "source=src\main\java\com\viscera\client\Launcher.java"
)
javac -encoding UTF-8 --release 21 -cp "%fx%" -sourcepath "src\main\java;src\test\java" -d "target\art-preview" "%source%"
if errorlevel 1 goto failed
java --module-path "%fx%" --add-modules javafx.controls -cp "target\art-preview;src\main\resources" %entry%
if /i "%viewer%"=="FloorBenchmark" (
    popd
    exit /b %errorlevel%
)
if errorlevel 1 goto failed
popd
exit /b 0

:failed
echo The preview requires JDK 21 and the project's JavaFX dependencies in your Maven repository.
pause
popd
exit /b 1
