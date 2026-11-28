#!/bin/sh
# Compile and run TAMS (needs JDK 8+).
mkdir -p out
find src -name "*.java" > sources.txt
javac -d out @sources.txt && rm sources.txt && java -cp out com.auca.main.Main
