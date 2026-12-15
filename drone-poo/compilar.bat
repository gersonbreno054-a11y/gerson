@echo off
if exist out rmdir /s /q out
javac -encoding UTF-8 -d out src\drone\*.java teste\drone\*.java
if errorlevel 1 (echo Erro de compilacao.) else (echo Compilado em out\)
