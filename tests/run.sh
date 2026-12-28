#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
J=app/src/main/java/com/nexo/life
mkdir -p build/testclasses
java -jar "$ECJ_JAR" -source 1.8 -target 1.8 -proc:none -d build/testclasses "$J"/{Once,Gesture,QuickRule,SmoothPolicy,Conditions,AlertPolicy,WatchPolicy,Timing,Planner,RuleLogic,VaultCrypto}.java tests/*.java
for name in CoreTests PrivacyTests TimingTests WatchTests AlertTests ConditionTests SmoothTests ReleaseTests OnceTests; do
 java -cp build/testclasses com.nexo.life.$name
done
