#!/bin/bash
# Syrette 빌드: ./build.sh <jar 폴더>  (jar 폴더 = 컴파일용 jar 모음, 빌드 방법은 README)
set -e
L=${1:-/home/claude/lib}
cd "$(dirname "$0")"
CP="$L/neoforge-21.1.265-client.jar:$(ls $L/*.jar | grep -v srg.jar | grep -v neoforge-21.1.265-client | tr '\n' ':')$L/client-1.21.1-20240808.144430-srg.jar"
rm -rf out jar
javac --release 21 -nowarn -encoding UTF-8 -proc:none -cp "$CP" -d out $(find src -name "*.java")
mkdir jar && cp -r res/* jar/ && cp -r out/syrette jar/
VER=$(grep -m1 '^version' res/META-INF/neoforge.mods.toml | cut -d'"' -f2)
rm -f syrette.jar syrette-*.jar
(cd jar && zip -qr -X ../syrette.jar .)
echo "syrette.jar ($VER)"
