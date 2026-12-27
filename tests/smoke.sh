#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
T=$(mktemp -d "$PWD/build/smoke.XXXXXX")
list="$ECLIPSE_HOME/configuration/org.eclipse.equinox.simpleconfigurator/bundles.info"
gson=$(awk -F, '/^com[.]google[.]gson,/{sub(/^file:/,"",$3);print $3;exit}' "$list")
test -n "$gson" || { echo "Missing Gson in $list" >&2; exit 1; }
[[ "$gson" = /* ]] || gson="$ECLIPSE_HOME/$gson"
cp="$PWD/build/current/site/plugins/ua.fpga_1.4.0.jar:$gson"
javac -proc:none -d "$T" -cp "$cp" tests/Smoke.java
java -cp "$T:$cp" ua.fpga.Smoke "$T"
cd "$T/demo"
make lint sim all > "$T/make.log" 2>&1 || { tail -30 "$T/make.log"; exit 1; }
for f in build/top.fs build/report.json build/wave.vcd; do test -s "$f"; done
ls -lh build/{top.fs,report.json,wave.vcd}
