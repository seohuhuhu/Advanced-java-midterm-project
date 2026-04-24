@echo off
echo ========================================
echo  JavaFX Chat - 서버 실행
echo ========================================
echo.

cd /d "%~dp0"

set SERVER_JAR=server\target\server-1.0-SNAPSHOT-jar-with-dependencies.jar

if not exist "%SERVER_JAR%" (
    echo [오류] 서버 JAR 파일이 없습니다. 먼저 build.bat 을 실행하세요.
    pause
    exit /b 1
)

echo 서버를 시작합니다... (포트 5001)
echo 서버를 종료하려면 이 창을 닫거나 Ctrl+C 를 누르세요.
echo.
java -jar "%SERVER_JAR%"
pause
