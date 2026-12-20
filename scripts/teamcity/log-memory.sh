#!/bin/sh
# Logs agent memory and RSS per process group (MB) every 10 s while process $1 is alive.
# Linux only. Process arguments are matched but never printed: they can contain tokens.
# postgres is an upper bound: RSS counts shared buffers once per backend.
# pg-servers / pg-clients: postmaster and client-backend process counts.
# containers / containers-mb: running Docker containers and their memory (cgroup, MB); a Docker call
# that hangs gives up after 5 s.
# Usage: log-memory.sh <pid> <output-file>
{
    echo "containers at start (image, age, status):"
    timeout 5 docker ps -a --format '  {{.Image}} | {{.RunningFor}} | {{.Status}}' 2>&1
    while kill -0 "$1" 2>/dev/null; do
        awk -v now="$(date +%T)" '
            /^MemTotal:/ { total = $2 } /^MemAvailable:/ { avail = $2 }
            /^SwapTotal:/ { swap = $2 } /^SwapFree:/ { swap -= $2 }
            END { printf "%s used=%d available=%d swap=%d", now, (total - avail) / 1024, avail / 1024, swap / 1024 }
        ' /proc/meminfo
        ps -eo rss=,args= | awk '
            /Gradle Test Executor/ { rss["test-jvm"] += $1; next }
            /KotlinCompileDaemon/ { rss["kotlin-daemon"] += $1; next }
            /GradleDaemon|gradle-daemon-main|GradleWrapperMain|GradleWorkerMain/ { rss["gradle"] += $1; next }
            /postgres/ {
                rss["postgres"] += $1
                if ($2 == "postgres") servers++; else if ($2 == "postgres:" && $0 ~ /\(/) clients++
                next
            }
            { rss["other"] += $1 }
            END {
                n = split("test-jvm gradle kotlin-daemon postgres other", names, " ")
                for (i = 1; i <= n; i++) printf " %s=%d", names[i], rss[names[i]] / 1024
                printf " pg-servers=%d pg-clients=%d", servers, clients
            }'
        timeout 5 docker stats --no-stream --format '{{.MemUsage}}' 2>/dev/null | awk '
            { v = $1; u = v; sub(/[0-9.]+/, "", u); sub(/[A-Za-z]+$/, "", v)
              mb += v * (u ~ /^G/ ? 1024 : u ~ /^[kK]/ ? 1 / 1024 : u == "B" ? 1 / 1048576 : 1); n++ }
            END { printf " containers=%d containers-mb=%d\n", n, mb }'
        sleep 10
    done
} >"$2"
