@echo off
rem Runs the bundled Apache Ant 1.10.15 (tools\ant\lib) with the current JDK.
pushd "%~dp0.."
java -cp "tools\ant\lib\ant-1.10.15.jar;tools\ant\lib\ant-launcher-1.10.15.jar;tools\ant\lib\ant-junit-1.10.15.jar" org.apache.tools.ant.Main %*
set RC=%ERRORLEVEL%
popd
exit /b %RC%
