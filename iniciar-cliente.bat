@echo off
REM Abre o cliente VetCore (janela Swing). Informe o IP do servidor e clique em "Conectar e abrir".
REM Para outro computador da rede: troque localhost pelo IP da maquina do servidor.
cd /d "%~dp0dist"
start "" javaw -jar VetCore-Cliente.jar
