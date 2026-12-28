#!/bin/bash
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p build
g++ -O3 -std=c++17 artwork/modules.cpp -o build/modules
for i in 1 2 3 4;do
 for mode in ink chalk;do
 arg=""; if [ "$mode" = chalk ];then arg=white;fi
 build/modules "$i" $arg | convert -size 600x600 -depth 8 graya:- -resize 288x288 -strip app/src/main/res/drawable-nodpi/module_${i}_$mode.png
 done
done
