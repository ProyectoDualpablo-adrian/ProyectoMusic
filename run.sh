#!/usr/bin/env bash
# GesturePlayer · run.sh  (Linux / macOS)
set -e

ROOT="$(cd "$(dirname "$0")" && pwd)"
SRC="$ROOT/src/main/java"
STATIC="$ROOT/src/main/resources/static"
OUT="$ROOT/out"

echo ""
echo " ╔══════════════════════════════════════════╗"
echo " ║   GesturePlayer · NUI  --  Compilador   ║"
echo " ╚══════════════════════════════════════════╝"
echo ""

mkdir -p "$OUT"

echo "[1/2] Compilando Main.java ..."
javac -d "$OUT" "$SRC/com/gestureplayer/Main.java"
echo "      OK."

echo "[2/2] Iniciando servidor en http://localhost:8080 ..."
echo "      (Ctrl+C para detener)"
echo ""
java -cp "$OUT" com.gestureplayer.Main "$STATIC"
