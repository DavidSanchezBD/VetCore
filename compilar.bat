@echo off
REM Recompila tudo: interface web (React) + os 3 modulos Java, roda os testes JUnit
REM e gera dist\VetCore-Servidor.jar e dist\VetCore-Cliente.jar.
REM Precisa de: Node.js (npm), JDK 17+ e Maven (o do NetBeans serve).
cd /d "%~dp0"

echo [1/2] Interface web...
pushd frontend
if not exist node_modules call npm install
call npm run build || goto erro
popd

echo [2/2] Java (Maven)...
where mvn >nul 2>nul
if %errorlevel%==0 (
    call mvn -B package || goto erro
) else (
    call "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" -B package || goto erro
)
echo.
echo Pronto! Jars em dist\
goto fim

:erro
echo.
echo Falhou. Veja a mensagem acima.
:fim
pause
