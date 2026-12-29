#!/usr/bin/env bash
set -euo pipefail
# Static + actual Linux JNI verification, not a substitute for Forge/performance acceptance.
[[ $# -ge 1 && $# -le 2 ]] || { echo 'Usage: verify-protected-release.sh ARCHIVE [--allow-probe]' >&2; exit 2; }
root="$(cd "$(dirname "$0")/../.." && pwd)"
archive="$(realpath "$1")"
allow_probe=false
for option in "${@:2}"; do
    case "$option" in
        --allow-probe) allow_probe=true ;;
        *) echo "Unknown option: $option" >&2; exit 2 ;;
    esac
done
args=(compileProtectionRuntimeProbe verifyProtectedArchive verifyProtectedTamperMatrix "-PprotectedArchive=$archive" --console=plain)
if $allow_probe; then args+=(-PprotectionAllowProbe=true); fi
cd "$root"
bash ./gradlew "${args[@]}"
mkdir -p build/reports/protection/acceptance
for major in 17 21; do
    variable="GENESIS_JAVA${major}_HOME"
    jdk="${!variable:?Set Java 17 and Java 21 x86-64 JDK homes}"
    settings="$("$jdk/bin/java" -XshowSettings:properties -version 2>&1)"
    [[ "$settings" =~ java.specification.version[[:space:]]*=[[:space:]]*$major([[:space:]]|$) ]] || { echo "Wrong JDK $major" >&2; exit 2; }
    [[ "$settings" =~ os.arch[[:space:]]*=[[:space:]]*(amd64|x86_64) ]] || { echo 'x86-64 required' >&2; exit 2; }
    "$jdk/bin/java" -Djava.io.tmpdir=/tmp/genius-genesis -Xverify:all -cp build/protection/runtime-probe-classes ProtectedArtifactNativeProbe "$archive" \
        "build/reports/protection/acceptance/native-linux-java$major.properties"
done
echo 'Static and Linux JNI checks passed. Forge/performance acceptance remains separate.'
