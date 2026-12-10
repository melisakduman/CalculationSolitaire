@echo off
rem Build, test and package Calculation Solitaire on Windows (JDK 17 or newer).
rem Usage: build.bat        compile + run tests + create CalculationSolitaire.jar
rem        build.bat run    build and start the game
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes
mkdir build\test-classes
set CP_TEST=lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar

dir /s /b src\main\java\*.java > build\sources.txt
dir /s /b src\test\java\*.java > build\tests.txt

echo == Compiling application
javac --release 17 -encoding UTF-8 -d build\classes @build\sources.txt || goto :error
echo == Compiling tests
javac --release 17 -encoding UTF-8 -cp "build\classes;%CP_TEST%" -d build\test-classes @build\tests.txt || goto :error
echo == Running tests
java -cp "build\classes;build\test-classes;%CP_TEST%" org.junit.runner.JUnitCore calcsol.AllTests || goto :error
echo == Creating CalculationSolitaire.jar
echo Main-Class: calcsol.CalculationSolitaireApp> build\manifest.txt
jar cfm CalculationSolitaire.jar build\manifest.txt -C build\classes . || goto :error
echo Done. Start with: java -jar CalculationSolitaire.jar
if "%1"=="run" java -jar CalculationSolitaire.jar
goto :eof
:error
echo BUILD FAILED
exit /b 1
