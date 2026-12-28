#!/bin/bash
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p build
g++ -O3 -std=c++17 artwork/orbit.cpp -o build/orbit
for mode in ink chalk;do
 arg=""; if [ "$mode" = chalk ];then arg=white;fi
 build/orbit $arg | convert -size 2160x960 -depth 8 graya:- -resize 1080x480 -strip app/src/main/res/drawable-nodpi/orbit_$mode.png
done
