#!/usr/bin/env sh
# Compila y ejecuta el sistema (requiere JDK 17 o superior).
set -e
cd "$(dirname "$0")"
rm -rf out/terminal
mkdir -p out/terminal
javac -encoding UTF-8 -d out/terminal -sourcepath src src/principal/Main.java
java -cp out/terminal principal.Main
