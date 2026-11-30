@echo off
REM Compila os 3 modulos Java (100% Java + Swing), roda os testes JUnit 5
REM e gera dist\VetCore-Servidor.jar e dist\VetCore-Cliente.jar.
REM Precisa apenas de: JDK 17+ e Maven (o do NetBeans tambem serve).
cd /d "%~dp0"

echo Compilando VetCore 2.0 (Java 17 + Maven)...
where mvn >nul 2>nul
if %errorlevel%==0 (
    call mvn -B clean package || goto erro
) else (
    call "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" -B clean package || goto erro
)
echo.
echo Pronto! Jars gerados em dist\VetCore-Servidor.jar e dist\VetCore-Cliente.jar
goto fim

:erro
echo.
echo Falhou. Veja a mensagem acima.
:fim
pause
