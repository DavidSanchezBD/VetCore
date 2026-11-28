@echo off
REM Abre o painel do servidor VetCore (Swing). Na primeira vez ele pede os dados do MySQL.
REM Configuracao e logs ficam na pasta dist\config e dist\logs.
cd /d "%~dp0dist"
start "" javaw -jar VetCore-Servidor.jar
