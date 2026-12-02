#!/usr/bin/env sh
# Compila y ejecuta el sistema (requiere JDK 17 o superior). Usa la base SQLite de lib/.
set -e
cd "$(dirname "$0")"
rm -rf out/terminal
mkdir -p out/terminal
javac -encoding UTF-8 -cp "lib/*" -d out/terminal -sourcepath src src/principal/Main.java
java --enable-native-access=ALL-UNNAMED -cp "out/terminal:lib/*" principal.Main