#!/bin/bash
# Compile HACKLAB (JDK 11+). Letakkan mysql-connector-j-*.jar di folder lib/
mkdir -p out && javac -encoding UTF-8 -d out $(find src -name '*.java') && echo "Build berhasil. Jalankan ./run.sh"
