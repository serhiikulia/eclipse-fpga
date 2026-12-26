#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
base="${ECLIPSE_HOME:?}"
T=$(mktemp -d "$PWD/build/ui.XXXXXX")
echo "$T"
list=org.eclipse.equinox.simpleconfigurator/bundles.info
mkdir -p "$T/cfg/$(dirname "$list")" "$T/ws/.metadata/.plugins/org.eclipse.core.runtime/.settings"
cp "$base/configuration/config.ini" "$T/cfg/"
grep -v '^ua.fpga,' "$base/configuration/$list" > "$T/cfg/$list"
javac -proc:none -cp "$(awk -F, '/,file:/{printf "%s:",substr($3,6)}' "$T/cfg/$list")" -d "$T" tests/ui/Check.java
jar cfm "$T/verify.jar" tests/ui/manifest -C "$T" verify -C tests/ui plugin.xml
unzip -q build/fpga-tools-1.4.0.zip -d "$T/site"
echo "ua.fpga,1.4.0,file:$T/site/plugins/ua.fpga_1.4.0.jar,4,false" >> "$T/cfg/$list"
echo "verify.fpga,1.0.0,file:$T/verify.jar,4,false" >> "$T/cfg/$list"
prefs="$T/ws/.metadata/.plugins/org.eclipse.core.runtime/.settings"
printf 'eclipse.preferences.version=1\nroot=%s/projects\nscript=\n' "$T" > "$prefs/ua.fpga.prefs"
printf 'eclipse.preferences.version=1\nshowIntro=false\n' > "$prefs/org.eclipse.ui.prefs"
"$base/eclipse" -configuration "$T/cfg" -data "$T/ws" -nosplash -vmargs -Doomph.setup.skip=true -Dfpga.check=true "-Dfpga.terminalTest=${FPGA_TERMINAL_TEST:-false}" "-Dfpga.project=$T/projects/test_FPGA-9" -Xmx1800m >"$T/probe.log" 2>&1
grep FPGA_UI_PASS "$T/probe.log"
test -s "$T/projects/test_FPGA-9/.project"
