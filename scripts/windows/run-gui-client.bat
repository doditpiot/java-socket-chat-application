@echo off
setlocal

REM Start the Swing graphical chat client.
if not exist out\classes call scripts\windows\build.bat
java -cp out\classes com.hamaili.chat.SwingChatClient
endlocal
