@echo off
REM Abre o cliente VetCore 2.0 (100% Java Swing).
REM Informe o IP/porta do servidor, conecte e faca login.
cd /d "%~dp0dist"
start "" javaw -jar VetCore-Cliente.jar
