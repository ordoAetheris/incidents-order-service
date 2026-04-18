#!/bin/bash
# Flame Graph profiling для order-service
# Использует async-profiler внутри контейнера
#
# Требует: async-profiler в Docker image (или mount)
# Альтернатива: jcmd JFR + JDK Mission Control
#
# Использование:
#   ./profile.sh cpu 30      — CPU flame graph, 30 секунд
#   ./profile.sh alloc 30    — Allocation flame graph
#   ./profile.sh lock 30     — Lock contention flame graph
#   ./profile.sh wall 30     — Wall-clock (I/O-bound apps)
#   ./profile.sh jfr 30      — JFR recording (открыть в JMC)

set -euo pipefail

EVENT=${1:-cpu}
DURATION=${2:-30}
CONTAINER=$(docker compose ps -q app 2>/dev/null | head -1)
OUTPUT_DIR="./profiles"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)

if [ -z "$CONTAINER" ]; then
    echo "Error: app container not running. Do: docker compose up -d"
    exit 1
fi

mkdir -p "$OUTPUT_DIR"

case "$EVENT" in
    cpu|alloc|lock|wall)
        echo "=== async-profiler: $EVENT profiling for ${DURATION}s ==="
        echo "Downloading async-profiler if needed..."

        # Check if async-profiler is available in container
        docker exec "$CONTAINER" sh -c 'which asprof 2>/dev/null || which /opt/async-profiler/bin/asprof 2>/dev/null' > /dev/null 2>&1
        HAS_ASPROF=$?

        if [ $HAS_ASPROF -ne 0 ]; then
            echo "async-profiler not in container. Using JFR instead."
            echo "For async-profiler: add to Dockerfile or mount volume"
            echo ""
            echo "Falling back to JFR..."
            EVENT="jfr"
        else
            PROFILER=$(docker exec "$CONTAINER" sh -c 'which asprof 2>/dev/null || echo /opt/async-profiler/bin/asprof')
            docker exec "$CONTAINER" $PROFILER -d "$DURATION" -e "$EVENT" -f "/tmp/flamegraph_${EVENT}.html" -o flamegraph 1
            docker cp "$CONTAINER:/tmp/flamegraph_${EVENT}.html" "$OUTPUT_DIR/flamegraph_${EVENT}_${TIMESTAMP}.html"
            echo "Flame graph saved: $OUTPUT_DIR/flamegraph_${EVENT}_${TIMESTAMP}.html"
            echo "Open in browser: file://$(pwd)/$OUTPUT_DIR/flamegraph_${EVENT}_${TIMESTAMP}.html"
            exit 0
        fi
        ;;&

    jfr)
        echo "=== JFR recording for ${DURATION}s ==="
        FILENAME="recording_${TIMESTAMP}.jfr"
        docker exec "$CONTAINER" jcmd 1 JFR.start name=profile duration="${DURATION}s" filename="/tmp/${FILENAME}" settings=profile 2>&1
        echo "Recording... (${DURATION}s)"
        sleep "$((DURATION + 2))"
        docker cp "$CONTAINER:/tmp/${FILENAME}" "$OUTPUT_DIR/${FILENAME}"
        echo "JFR saved: $OUTPUT_DIR/${FILENAME}"
        echo "Open in JDK Mission Control: jmc $OUTPUT_DIR/${FILENAME}"
        ;;

    thread-dump)
        echo "=== Thread Dump ==="
        docker exec "$CONTAINER" jcmd 1 Thread.print > "$OUTPUT_DIR/thread_dump_${TIMESTAMP}.txt"
        echo "Saved: $OUTPUT_DIR/thread_dump_${TIMESTAMP}.txt"
        ;;

    heap-dump)
        echo "=== Heap Dump ==="
        docker exec "$CONTAINER" jcmd 1 GC.heap_dump "/tmp/heap_${TIMESTAMP}.hprof"
        docker cp "$CONTAINER:/tmp/heap_${TIMESTAMP}.hprof" "$OUTPUT_DIR/heap_${TIMESTAMP}.hprof"
        echo "Saved: $OUTPUT_DIR/heap_${TIMESTAMP}.hprof"
        echo "Open in Eclipse MAT: mat $OUTPUT_DIR/heap_${TIMESTAMP}.hprof"
        ;;

    gc-log)
        echo "=== GC Log ==="
        docker cp "$CONTAINER:/tmp/gc.log" "$OUTPUT_DIR/gc_${TIMESTAMP}.log" 2>/dev/null || echo "No GC log (check JVM flags)"
        echo "Saved: $OUTPUT_DIR/gc_${TIMESTAMP}.log"
        ;;

    *)
        echo "Usage: $0 {cpu|alloc|lock|wall|jfr|thread-dump|heap-dump|gc-log} [duration_seconds]"
        echo ""
        echo "Profiling:"
        echo "  cpu        — CPU flame graph (async-profiler or JFR)"
        echo "  alloc      — Allocation flame graph"
        echo "  lock       — Lock contention flame graph"
        echo "  wall       — Wall-clock (I/O-bound apps)"
        echo "  jfr        — JFR recording (open in JDK Mission Control)"
        echo ""
        echo "Diagnostics:"
        echo "  thread-dump — Thread dump (jstack equivalent)"
        echo "  heap-dump   — Heap dump (.hprof for Eclipse MAT)"
        echo "  gc-log      — Copy GC log from container"
        exit 1
        ;;
esac
