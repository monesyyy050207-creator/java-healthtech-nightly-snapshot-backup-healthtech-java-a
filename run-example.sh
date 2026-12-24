#!/usr/bin/env bash
set -euo pipefail
mkdir -p build/classes
javac -d build/classes $(find src -name '*.java')
java -cp build/classes com.example.healthtech.AppointmentSnapshotPolicyTest
java -cp build/classes com.example.healthtech.SnapshotApplication
