#!/bin/bash
# اختبارات الحسابات الصافية: بتشتغل على الكمبيوتر من غير أندرويد خالص.
set -e
cd "$(dirname "$0")/.."
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
OUT=build/tests
rm -rf "$OUT"; mkdir -p "$OUT"
"$JAVAC" -encoding UTF-8 -source 8 -target 8 -nowarn -d "$OUT" \
  src/com/abdullah/mudirinst/Pure.java tests/PureTest.java
"$JAVA" -cp "$OUT" com.abdullah.mudirinst.PureTest
