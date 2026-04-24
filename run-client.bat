@echo off
echo ========================================
echo  JavaFX Chat - 클라이언트 실행
echo ========================================
echo.

cd /d "%~dp0"

set CLIENT_JAR=client\target\client-1.0-SNAPSHOT-jar-with-dependencies.jar

if not exist "%CLIENT_JAR%" (
    echo [오류] 클라이언트 JAR 파일이 없습니다. 먼저 build.bat 을 실행하세요.
    pause
    exit /b 1
)

echo 클라이언트를 시작합니다...
echo.
java -jar "%CLIENT_JAR%"
pause
