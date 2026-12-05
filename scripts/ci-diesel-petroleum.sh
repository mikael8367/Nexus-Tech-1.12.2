#!/usr/bin/env bash
# Run both checks even if Gradle fails; preserve full logs for CI artifacts.
set -u
mkdir -p build/ci-results

# The repository tracks gradlew without the executable bit; restore it on the runner.
chmod +x ./gradlew
./gradlew check build > build/ci-results/gradle.log 2>&1
gradle_status=$?
cat build/ci-results/gradle.log

python -m unittest discover -s src/test/python -p '*_test.py' -v > build/ci-results/python-unittest.log 2>&1
python_status=$?
cat build/ci-results/python-unittest.log

printf '
Gradle exit: %s
Python unittest exit: %s
' "$gradle_status" "$python_status"
if [ "$gradle_status" -ne 0 ] || [ "$python_status" -ne 0 ]; then
  exit 1
fi
