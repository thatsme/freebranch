#!/bin/sh
# Runs the bundled Apache Ant 1.10.15 (tools/ant/lib) with the current JDK.
cd "$(dirname "$0")/.." || exit 1
CP="tools/ant/lib/ant-1.10.15.jar:tools/ant/lib/ant-launcher-1.10.15.jar:tools/ant/lib/ant-junit-1.10.15.jar"
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) CP=$(echo "$CP" | tr ':' ';');; esac
exec java -cp "$CP" org.apache.tools.ant.Main "$@"
