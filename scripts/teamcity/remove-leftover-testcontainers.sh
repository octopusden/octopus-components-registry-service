#!/bin/sh
# Removes Testcontainers containers (and their volumes) left on the agent by earlier builds: Ryuk is
# disabled, and a killed test JVM never stops its containers. The agent runs one build at a time, and
# Gradle runs this before any dbTest. A Docker call that hangs gives up after 60 s and removes nothing.
ids=$(timeout 60 docker ps -aq --filter label=org.testcontainers=true)
echo "leftover Testcontainers containers: $(echo "$ids" | grep -c .)"
timeout 60 docker ps -a --filter label=org.testcontainers=true --format '  {{.Image}} | {{.RunningFor}} | {{.Status}}'
[ -z "$ids" ] || timeout 120 docker rm -fv $ids >/dev/null
