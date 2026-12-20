#!/bin/sh
# Removes Testcontainers containers left on the agent by earlier builds (Ryuk is disabled, and a
# killed test JVM never stops its containers). The agent runs one build at a time.
ids=$(docker ps -aq --filter label=org.testcontainers=true)
echo "leftover Testcontainers containers: $(echo "$ids" | grep -c .)"
docker ps -a --filter label=org.testcontainers=true --format '  {{.Image}} | {{.RunningFor}} | {{.Status}}'
[ -z "$ids" ] || docker rm -f $ids >/dev/null
