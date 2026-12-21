#!/bin/sh
set -eu
umask 077
# Resolve the app and its data relative to this script, even when launched from another folder.
CDPATH='' cd -P "$(dirname "$0")"
if [ ! -f preptoplaced.jar ]; then
  printf '%s\n' 'Cannot find preptoplaced.jar. Extract the complete ZIP first.' \
    'For the source-only ZIP, follow Build from source in README.md.' >&2
  exit 1
fi
if ! command -v java >/dev/null 2>&1 || ! java --version 2>/dev/null |
    awk 'NR==1 { ok=($2+0 >= 21) } END { exit !ok }'; then
  printf '%s\n' 'PrepToPlaced needs Java 21. Open START-HERE.html for installation steps.' \
    'Open a new terminal and check java -version before trying again.' >&2
  exit 1
fi
port=${SERVER_PORT:-8090}
for option in "$@"; do
  case "$option" in --server.port=*) port=${option#*=} ;; esac
done
printf '%s\n' 'PrepToPlaced | Keep this terminal open. Press Ctrl+C to stop.' \
  "After Started PrepToPlacedApplication appears, visit http://127.0.0.1:$port/" \
  'For help, open START-HERE.html in the extracted folder.'
exec java -jar preptoplaced.jar "$@"
