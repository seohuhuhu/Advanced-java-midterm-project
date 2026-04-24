@echo off
echo ========================================
echo  JavaFX Chat - 빌드
echo ========================================
echo.

where mvn >nul 2>&1
if %errorlevel% neq 0 (
    echo [오류] Maven이 설치되어 있지 않거나 PATH에 없습니다.
    echo Maven을 설치하세요: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

where java >nul 2>&1
if %errorlevel% neq 0 (
    echo [오류] Java가 설치되어 있지 않거나 PATH에 없습니다.
    echo Java 8을 설치하세요: https://www.java.com/download/
    pause
    exit /b 1
)

echo [1/2] Java 및 Maven 버전 확인...
java -version
mvn -version
echo.

echo [2/2] 프로젝트 빌드 중... (처음에는 시간이 걸릴 수 있습니다)
cd /d "%~dp0"
mvn clean package -q

if %errorlevel% neq 0 (
    echo.
    echo [오류] 빌드에 실패했습니다. 위 오류 메시지를 확인하세요.
    pause
    exit /b 1
)

echo.
echo ========================================
echo  빌드 성공!
echo  run-server.bat 으로 서버를 실행하세요.
echo  run-client.bat 으로 클라이언트를 실행하세요.
echo ========================================
pause
