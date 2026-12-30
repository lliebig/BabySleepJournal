#!/bin/sh
# Builds the shared Kotlin module with Swift Export for the current Xcode build (called from the
# "Build Kotlin framework" phase of the app and widget targets).
#
# Xcode doesn't load your shell profile, so JAVA_HOME from ~/.zshrc isn't visible
# here. Find a JDK ourselves: JAVA_HOME if it is valid, then the system's default
# JDK, then the one bundled with Android Studio.
set -e

is_jdk() { [ -n "$1" ] && [ -x "$1/bin/java" ]; }

if ! is_jdk "$JAVA_HOME"; then
    JAVA_HOME=""
    if candidate=$(/usr/libexec/java_home 2>/dev/null) && is_jdk "$candidate"; then
        JAVA_HOME="$candidate"
    else
        for candidate in \
            "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
            "$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
            "/Applications/Android Studio Preview.app/Contents/jbr/Contents/Home"; do
            if is_jdk "$candidate"; then
                JAVA_HOME="$candidate"
                break
            fi
        done
    fi
fi

if [ -z "$JAVA_HOME" ]; then
    echo "error: No Java runtime found. Install a JDK 17 or newer, or Android Studio, or set JAVA_HOME in this script's environment." >&2
    exit 1
fi

export JAVA_HOME
echo "Using JDK at $JAVA_HOME"

cd "$SRCROOT/../android"
./gradlew :kmp:embedSwiftExportForXcode
