#!/bin/sh
# Build, test and package Calculation Solitaire (JDK 17 or newer).
# Usage: ./build.sh          compile + run tests + create CalculationSolitaire.jar
#        ./build.sh run      build and start the game
set -e
cd "$(dirname "$0")"
rm -rf build
mkdir -p build/classes build/test-classes
CP_TEST="lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar"

echo "== Compiling application"
javac --release 17 -encoding UTF-8 -d build/classes $(find src/main/java -name "*.java")

echo "== Compiling tests"
javac --release 17 -encoding UTF-8 -cp "build/classes:$CP_TEST" -d build/test-classes $(find src/test/java -name "*.java")

echo "== Running tests"
java -cp "build/classes:build/test-classes:$CP_TEST" org.junit.runner.JUnitCore calcsol.AllTests

echo "== Creating CalculationSolitaire.jar"
printf "Main-Class: calcsol.CalculationSolitaireApp\n" > build/manifest.txt
jar cfm CalculationSolitaire.jar build/manifest.txt -C build/classes .
echo "Done. Start with: java -jar CalculationSolitaire.jar"

if [ "$1" = "run" ]; then
  java -jar CalculationSolitaire.jar
fi
