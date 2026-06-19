@echo off
setlocal

REM Start the chat server. Optional first argument: port.
set PORT=%1
if "%PORT%"=="" set PORT=9806

if not exist out\classes call scripts\windows\build.bat
java -cp out\classes com.hamaili.chat.ChatServer %PORT%
endlocal
