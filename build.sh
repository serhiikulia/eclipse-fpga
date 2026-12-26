#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ECLIPSE_HOME:?Set ECLIPSE_HOME to the directory containing the eclipse executable}"
mkdir -p build
cp=$(/usr/bin/python3 - <<'PY'
from pathlib import Path
import os,urllib.parse
base=Path(os.environ['ECLIPSE_HOME'])
files=[]
for line in (base/'configuration/org.eclipse.equinox.simpleconfigurator/bundles.info').read_text().splitlines():
    if line.startswith('#') or not line or line.startswith('ua.fpga,'):continue
    ref=urllib.parse.unquote(urllib.parse.urlparse(line.split(',')[2]).path)
    files.append(str(base/ref))
print(os.pathsep.join(files))
PY
)
out=$(mktemp -d "$PWD/build/stage.XXXXXX")
mkdir -p "$out"/{classes,source/plugins,source/features,site}
javac -encoding UTF-8 --release 21 -proc:none -cp "$cp" -d "$out/classes" src/ua/fpga/*.java
jar cfm "$out/source/plugins/ua.fpga_1.4.0.jar" META-INF/MANIFEST.MF -C "$out/classes" . plugin.xml fpga.svg syntax.json templates LICENSE
jar cf "$out/source/features/ua.fpga.feature_1.4.0.jar" feature.xml LICENSE
"$ECLIPSE_HOME/eclipse" -nosplash -consolelog -data "$out/workspace" -application org.eclipse.equinox.p2.publisher.FeaturesAndBundlesPublisher \
 -metadataRepository "file:$out/site" -artifactRepository "file:$out/site" -source "$out/source" -compress -publishArtifacts
"$ECLIPSE_HOME/eclipse" -nosplash -consolelog -data "$out/workspace" -application org.eclipse.equinox.p2.publisher.CategoryPublisher \
 -metadataRepository "file:$out/site" -categoryDefinition "file:$PWD/category.xml" -categoryQualifier fpga -compress
test -s "$out/site/content.jar"
test -s "$out/site/artifacts.jar"
/usr/bin/python3 -c 'import shutil,sys;shutil.make_archive("build/fpga-tools-1.4.0","zip",sys.argv[1])' "$out/site"
ln -sfn "${out##*/}" build/current
