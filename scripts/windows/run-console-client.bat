@echo off
setlocal

REM Start the console chat client. Arguments: host port username.
set HOST=%1
set PORT=%2
set USERNAME=%3

if "%HOST%"=="" set HOST=127.0.0.1
if "%PORT%"=="" set PORT=9806
if "%USERNAME%"=="" set USERNAME=guest

if not exist out\classes call scripts\windows\build.bat
java -cp out\classes com.hamaili.chat.ConsoleChatClient %HOST% %PORT% %USERNAME%
endlocal
