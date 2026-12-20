#!/bin/bash
set -u

name=$1
log=$2
failed=0

expect() {
  local count
  count=$(grep -Ec "$1" "$log")
  if (( count < ${2:-1} )); then
    printf '%s: expected %s response(s) matching %s, got %s\n' "$name" "${2:-1}" "$1" "$count" >&2
    failed=1
  fi
}

if [[ $name == velocity-* ]]; then
  expect 'Network: [0-9]+ servers?' 2
else
  expect 'Server Tick Information' 2
  expect 'TPS: [0-9]+' 2
  expect 'Reload complete\.'
  expect 'Memory Usage'
  expect 'Console must provide a player'
  expect 'No players found.*TabTPSMissing'
  expect 'Average ping: [0-9]+ms'
  if [[ $name == folia-* || $name == canvas-* ]]; then
    expect 'Region TPS Overview' 2
  fi
fi

exit "$failed"
