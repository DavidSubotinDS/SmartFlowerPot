@echo off
cd /d "%~dp0"
echo Starting Plant Monitor Application...
echo.

REM Check if Java is available
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java is not installed or not in PATH
    echo Please install Java 17 or later
    pause
    exit /b 1
)

REM Compile the application (simple classpath approach)
echo Compiling Java files...
if not exist "target\classes" mkdir "target\classes"

REM Download dependencies (you'll need to do this manually or use Maven)
echo.
echo NOTE: You need to download the following JAR files to the lib\ directory:
echo - javafx-controls-17.0.2.jar
echo - javafx-fxml-17.0.2.jar  
echo - jackson-databind-2.16.0.jar
echo - jackson-core-2.16.0.jar
echo - jackson-annotations-2.16.0.jar
echo - jSerialComm-2.10.4.jar
echo.
echo For now, let's try to run with system Maven if available...

REM Try to use system Maven
where mvn >nul 2>&1
if %errorlevel% equ 0 (
    echo Found Maven, building project...
    call mvn clean javafx:run
) else (
    echo Maven not found. Please install Maven or download dependencies manually.
    echo.
    echo You can download Maven from: https://maven.apache.org/download.cgi
    echo Or use the VS Code Java Extension Pack which includes Maven support.
)

pause