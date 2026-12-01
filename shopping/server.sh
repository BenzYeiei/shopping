#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PID_FILE="$SCRIPT_DIR/logs/app.pid"
LOG_FILE="$SCRIPT_DIR/logs/app.log"
MVN_LOG="$SCRIPT_DIR/logs/mvn.log"

start_server() {
    if [ -f "$PID_FILE" ]; then
        existing_pid=$(cat "$PID_FILE")
        if kill -0 "$existing_pid" 2>/dev/null; then
            echo "Server is already running (PID $existing_pid)"
            return
        fi
    fi

    mkdir -p "$SCRIPT_DIR/logs"

    nohup "$SCRIPT_DIR/mvnw" spring-boot:run \
        > "$MVN_LOG" 2>&1 &

    echo $! > "$PID_FILE"
    echo "Server started (PID $!)"
    echo "Log: $LOG_FILE"
    echo "Run './server.sh log' to tail the log"
}

stop_server() {
    # Kill Java process listening on port 8080
    java_pid=$(lsof -ti:8080 2>/dev/null || true)
    if [ -n "$java_pid" ]; then
        kill -9 "$java_pid" 2>/dev/null || true
        echo "Java process stopped (PID $java_pid)"
    fi

    # Kill Maven wrapper from PID file
    if [ -f "$PID_FILE" ]; then
        target_pid=$(cat "$PID_FILE")
        if kill -0 "$target_pid" 2>/dev/null; then
            kill "$target_pid" 2>/dev/null || true
            echo "Server stopped (PID $target_pid)"
        else
            echo "Process $target_pid not found. Cleaning up PID file."
        fi
        rm -f "$PID_FILE"
    fi

    if [ -z "${java_pid:-}" ] && [ ! -f "$PID_FILE" ]; then
        echo "No running server found."
    fi
}

show_status() {
    if [ ! -f "$PID_FILE" ]; then
        echo "Status: STOPPED"
        return
    fi

    target_pid=$(cat "$PID_FILE")
    if kill -0 "$target_pid" 2>/dev/null; then
        echo "Status: RUNNING (PID $target_pid)"
    else
        echo "Status: STOPPED (stale PID file)"
        rm -f "$PID_FILE"
    fi
}

tail_log() {
    if [ ! -f "$LOG_FILE" ]; then
        echo "Log file not found: $LOG_FILE"
        echo "Run './server.sh start' first"
        return
    fi
    echo "Tailing $LOG_FILE (Ctrl+C to stop)"
    tail -f -n 50 "$LOG_FILE"
}

build_cc() {
    echo "Running clean compile..."
    "$SCRIPT_DIR/mvnw" clean compile
}

build_ci() {
    echo "Running clean install..."
    "$SCRIPT_DIR/mvnw" clean install
}

case "${1:-log}" in
    start)    start_server ;;
    stop)     stop_server ;;
    status)   show_status ;;
    log)      tail_log ;;
    build-cc) build_cc ;;
    build-ci) build_ci ;;
    *)
        echo "Usage: $0 {start|stop|status|log|build-cc|build-ci}"
        exit 1
        ;;
esac
