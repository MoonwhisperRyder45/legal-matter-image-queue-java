#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build
javac -d build src/main/java/example/legal/LegalImageWorkflow.java src/test/java/example/legal/LegalImageWorkflowTest.java
if [ "${1:-example}" = "test" ]; then
  java -cp build example.legal.LegalImageWorkflowTest
else
  java -cp build example.legal.LegalImageWorkflow
fi
