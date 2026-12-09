#!/usr/bin/env bash
mkdir -p out
javac -cp "lib/*" -d out src/backend/*.java
echo "Running on: http://localhost:8080"
if [[ "$(uname -s)" == MINGW* || "$(uname -s)" == MSYS* || "$(uname -s)" == CYGWIN* ]]; then
  java -cp "out;lib/*" backend.MfaAuthenticator
else
  java -cp "out:lib/*" backend.MfaAuthenticator
fi