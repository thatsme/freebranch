#!/bin/sh
# Builds FreeBranch on macOS: FreeBranch.app (with its own Java runtime)
# and a disk image in bin/package. Needs JDK 21 or later, for example
#   brew install --cask temurin@21
# Extra arguments are passed to Ant.
set -e
cd "$(dirname "$0")/.."

if [ "$(uname -s)" != "Darwin" ]; then
	echo "build-macos.sh runs on macOS only. On Windows use tools/ant.cmd msi." >&2
	exit 1
fi

if [ -z "$JAVA_HOME" ]; then
	JAVA_HOME=$(/usr/libexec/java_home -v 21+ 2>/dev/null) || {
		echo "No JDK 21 or later found. Install one, e.g.: brew install --cask temurin@21" >&2
		exit 1
	}
fi
export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"
export PATH

echo "Building with $(java -version 2>&1 | head -n 1) on $(uname -m)"
exec sh tools/ant.sh package_macos "$@"
