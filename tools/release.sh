#!/bin/bash
# Build the files of a release into a folder: four APKs (English/Spanish/French and All languages, each with
# and without auto-updating), SHA256SUMS.txt, and update.json, from which the auto-updating versions learn that
# there is a newer version. Everything is built from what is committed on main and all-languages.
#
# usage: tools/release.sh <folder>
#
# Needs a JDK 17 or later (JAVA_HOME), the Android SDK (ANDROID_HOME, or ~/android-sdk) and the debug
# keystore that the releases are signed with (~/.android/debug.keystore).
set -euo pipefail

OUT=${1:?usage: tools/release.sh <folder>}
ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
SDK=${ANDROID_HOME:-$HOME/android-sdk}
TOOLS=$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1)
# The certificate of every release so far. Android only installs an update that is signed the same way.
CERT=09bf62a348afda14c46c26098e2cc1c3c13c6774ee688432565277a36704f6f8

WORK=$(mktemp -d)
cleanup() {
	for set in standard all; do
		git -C "$ROOT" worktree remove --force "$WORK/$set" 2>/dev/null || true
	done
	rm -rf "$WORK"
}
trap cleanup EXIT

declare -A BRANCH=([standard]=main [all]=all-languages)
declare -A NAME=([standard]=Minimal-Keyboard-Proper [all]=Minimal-Keyboard-Proper-All-Languages)
declare -A CODE VERSION

mkdir -p "$OUT"
for set in standard all; do
	echo "Building ${BRANCH[$set]}..."
	git -C "$ROOT" worktree add -q --detach "$WORK/$set" "${BRANCH[$set]}"
	echo "sdk.dir=$SDK" > "$WORK/$set/local.properties"
	(cd "$WORK/$set" && ./gradlew --console=plain -q \
		testManualDebugUnitTest testAutoDebugUnitTest assembleManualRelease assembleAutoRelease)

	for kind in manual auto; do
		suffix=$([ $kind = auto ] && echo -AutoUpdate || true)
		apk=$OUT/${NAME[$set]}$suffix.apk
		cp "$WORK/$set/app/build/outputs/apk/$kind/release/app-$kind-release.apk" "$apk"
		"$TOOLS/apksigner" verify --print-certs "$apk" 2>/dev/null | grep -qi "SHA-256 digest: $CERT" ||
			{ echo "$apk is not signed with the release key" >&2; exit 1; }
	done

	badging=$("$TOOLS/aapt2" dump badging "$OUT/${NAME[$set]}-AutoUpdate.apk")
	CODE[$set]=$(sed -n "s/^package:.* versionCode='\([0-9]*\)'.*/\1/p" <<<"$badging")
	VERSION[$set]=$(sed -n "s/^package:.* versionName='\([^']*\)'.*/\1/p" <<<"$badging")
done

if [ "${CODE[all]}" != "${CODE[standard]}" ] || [ "${VERSION[all]}" != "${VERSION[standard]}-all" ]; then
	echo "main is ${VERSION[standard]} (${CODE[standard]}) but all-languages is ${VERSION[all]} (${CODE[all]})" >&2
	exit 1
fi
TAG=v${VERSION[standard]}

entry() {
	local file=${NAME[$1]}-AutoUpdate.apk
	printf '{"versionCode": %s, "versionName": "%s", "file": "%s", "sha256": "%s"}' \
		"${CODE[$1]}" "${VERSION[$1]}" "$file" "$(sha256sum "$OUT/$file" | cut -d' ' -f1)"
}
printf '{\n  "tag": "%s",\n  "standard": %s,\n  "all": %s\n}\n' "$TAG" "$(entry standard)" "$(entry all)" > "$OUT/update.json"
(cd "$OUT" && sha256sum ./*.apk | sed 's|  \./|  |' > SHA256SUMS.txt)

echo
echo "$TAG (version code ${CODE[standard]}) is in $OUT"
echo "Attach all six files to the GitHub release tagged $TAG and make it the latest release."
echo "The auto-updating versions read update.json from the latest release, so it must never be left out."
