#!/bin/sh
# Removes Testcontainers containers (and their volumes) from the agent: Ryuk is disabled, so a test JVM,
# finished or killed, leaves its containers running. The agent runs one build at a time, and Gradle runs
# this before the first dbTest and after the last. A Docker call that hangs gives up after 60 s.
ids=$(timeout 60 docker ps -aq --filter label=org.testcontainers=true)
echo "leftover Testcontainers containers: $(echo "$ids" | grep -c .)"
timeout 60 docker ps -a --filter label=org.testcontainers=true --format '  {{.Image}} | {{.RunningFor}} | {{.Status}}'
[ -z "$ids" ] || timeout 120 docker rm -fv $ids >/dev/null
