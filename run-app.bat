@echo off
setlocal enabledelayedexpansion

:: Use the exact Java installation you configured
set "JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot"

echo Starting application using your local Maven installation...
echo.

:: Run the exact path to your manually downloaded Maven!
call "C:\Users\muham\Downloads\apache-maven-3.9.15-bin\apache-maven-3.9.15\bin\mvn.cmd" clean javafx:run

pause
