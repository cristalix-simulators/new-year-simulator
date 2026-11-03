#!/bin/bash
set -euo pipefail

dir="$1"
profile="$2"
min_port=30000
max_port=50000

cd "$dir/$profile"

randomPort() {
    python3 - "$min_port" "$max_port" <<'PY'
import random
import socket
import sys

low, high = map(int, sys.argv[1:])
ports = list(range(low, high + 1))
random.shuffle(ports)

for port in ports:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        try:
            sock.bind(("0.0.0.0", port))
            print(port)
            sys.exit(0)
        except OSError:
            continue

sys.exit("No available ports found")
PY
}

mapfile -t port_vars < <(
    grep -hEo 'PORT_[0-9]+' \
        docker-compose.yml "docker-compose.$profile.yml" |
        sort -Vu
)

declare -A used_ports

for var in "${port_vars[@]}"; do
    port=$(randomPort)

    while [[ -n "${used_ports[$port]+x}" ]]; do
        port=$(randomPort)
    done

    used_ports["$port"]=1
    export "$var=$port"

    echo "$var=$port"
done

compose=(
    docker compose
    -f docker-compose.yml
    -f "docker-compose.$profile.yml"
)

"${compose[@]}" down

"${compose[@]}" up --pull always