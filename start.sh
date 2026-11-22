#!/usr/bin/env bash
set -e

mkdir -p src/models lib out

if [ ! -f "lib/sqlite-jdbc-3.54.1.0.jar" ]; then
  curl -fsSL "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.54.1.0/sqlite-jdbc-3.54.1.0.jar" -o "lib/sqlite-jdbc-3.54.1.0.jar"
fi

if [ ! -f "src/face-api.min.js" ]; then
  curl -fsSL "https://cdn.jsdelivr.net/npm/@vladmandic/face-api@1.7.15/dist/face-api.js" -o "src/face-api.min.js"
fi

MODELS_BASE="https://cdn.jsdelivr.net/gh/cgarciagl/face-api.js@0.22.2/weights"
for f in \
  tiny_face_detector_model-weights_manifest.json \
  tiny_face_detector_model-shard1 \
  face_landmark_68_model-weights_manifest.json \
  face_landmark_68_model-shard1 \
  face_recognition_model-weights_manifest.json \
  face_recognition_model-shard1 \
  face_recognition_model-shard2
do
  if [ ! -f "src/models/$f" ]; then
    curl -fsSL "$MODELS_BASE/$f" -o "src/models/$f"
  fi
done

SEP=":"
if [[ "$(uname -s)" == MINGW* || "$(uname -s)" == MSYS* || "$(uname -s)" == CYGWIN* ]]; then
  SEP=";"
fi

javac -cp "lib/*" -d out src/*.java
echo "Running on: http://localhost:8080"
java -cp "out${SEP}lib/*" MfaAuthenticator