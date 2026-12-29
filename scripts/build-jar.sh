#!/usr/bin/env bash
# Builds octoclient-26.2-built.jar from this repository.
#
# How it works: the released OctoClient jar is downloaded once and used as the base.
# The Java sources listed in scripts/sources.txt are compiled against Minecraft,
# the base jar, the bundled mod jars and the Gradle cache, then written into a copy
# of the base jar (together with the patched Astolfo mixins and the resources).
#
# Requirements: JDK 25 (javac, jar, java), unzip, curl, python3, and a Gradle cache
# populated with the Minecraft 26.2 / Fabric API dependencies (run ./gradlew once to
# download them). Set BASE_JAR=/path/to/jar to skip the download.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BASE_JAR="${BASE_JAR:-$ROOT/base/octoclient-26.2.jar}"
OUTPUT_JAR="${OUTPUT_JAR:-$ROOT/build/octoclient-26.2-built.jar}"

if [[ ! -f "$BASE_JAR" ]]; then
  echo "Downloading the released OctoClient base jar..."
  mkdir -p "$(dirname "$BASE_JAR")"
  URL="$(curl -sf "https://octoclient-api.octoclient.workers.dev/v1/updates/mod/latest?t=$(date +%s)" \
    | python3 -c 'import sys, json; print(json.load(sys.stdin)["url"])')"
  curl -fL "$URL" -o "$BASE_JAR"
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
OUT="$WORK/out"
LIBS="$WORK/libs"
PATCH_OUT="$WORK/patchout"
mkdir -p "$OUT" "$LIBS" "$PATCH_OUT"

# Bundled mod jars (OneConfig, Fabric API modules, ...) live inside the base jar.
unzip -j -q "$BASE_JAR" 'META-INF/jars/*.jar' -d "$LIBS" || true
# Some bundled jars (PolyCompose, OneConfig) nest more jars; pull those out too.
for j in "$LIBS"/*.jar; do
  if unzip -l "$j" 2>/dev/null | grep -q 'META-INF/jars/.*\.jar'; then
    unzip -j -q -o "$j" 'META-INF/jars/*.jar' -d "$LIBS" || true
  fi
done

CP="$BASE_JAR"

MC_JAR=""
for candidate in \
  "$HOME/.gradle/caches/fabric-loom/26.2/minecraft-merged.jar" \
  $(find "$HOME/.gradle/caches/fabric-loom" -path '*26.2*' -name 'minecraft-merged*.jar' -type f 2>/dev/null | sort -V | tail -n 1); do
  if [[ -f "$candidate" ]]; then MC_JAR="$candidate"; break; fi
done
if [[ -n "$MC_JAR" ]]; then
  CP="$CP:$MC_JAR"
else
  echo "Minecraft jar not found in ~/.gradle/caches/fabric-loom. Run ./gradlew once to download it." >&2
fi

# Fabric API and the other mods remapped to Mojang names, as prepared by Fabric Loader.
PM=""
for dir in "$HOME/.local/share/OctoClient/instances"/*/.fabric/processedMods; do
  if [[ -d "$dir" ]] && compgen -G "$dir/*.jar" > /dev/null; then PM="$dir"; break; fi
done
if [[ -n "$PM" ]]; then
  for j in "$PM"/*.jar; do CP="$CP:$j"; done
else
  echo "No Fabric processedMods found under ~/.local/share/OctoClient/instances. Start the client once to create them." >&2
fi

CACHE="$HOME/.gradle/caches/modules-2/files-2.1"
if [[ -d "$CACHE" ]]; then
  while IFS= read -r j; do
    CP="$CP:$j"
  done < <(find "$CACHE" -name '*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' \
    ! -path '*/net.fabricmc/sponge-mixin/*' ! -path '*/net.fabricmc.fabric-api/*' | sort)
  SPONGE="$(find "$CACHE/net.fabricmc/sponge-mixin" -name '*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' 2>/dev/null | sort -V | tail -n 1 || true)"
  [[ -n "$SPONGE" ]] && CP="$CP:$SPONGE"
fi

for j in "$ROOT"/libs/*.jar "$LIBS"/*.jar; do
  [[ -f "$j" ]] && CP="$CP:$j"
done

SRC=()
while IFS= read -r f; do
  [[ -f "$ROOT/$f" ]] && SRC+=("$ROOT/$f")
done < "$ROOT/scripts/sources.txt"
echo "Compiling ${#SRC[@]} source files..."
# The classpath is long, so pass it to javac through an argument file.
{
  printf '%s\n' -nowarn -proc:none -encoding UTF-8 -d "\"$OUT\"" -cp "\"$CP\""
  for f in "${SRC[@]}"; do printf '"%s"\n' "$f"; done
} > "$WORK/javac.args"
javac @"$WORK/javac.args"

javac -nowarn -proc:none -encoding UTF-8 -d "$PATCH_OUT" -cp "$CP" "$ROOT/scripts/PatchAstolfoMixins.java"
java -cp "$CP:$PATCH_OUT" PatchAstolfoMixins "$BASE_JAR" "$OUT"

mkdir -p "$(dirname "$OUTPUT_JAR")"
cp "$BASE_JAR" "$OUTPUT_JAR"
while IFS= read -r package; do
  jar uf "$OUTPUT_JAR" -C "$OUT" "$package"
done < <(find "$OUT" -mindepth 1 -maxdepth 1 -type d -printf '%f\n' | sort)

RES="$ROOT/src/main/resources"
jar uf "$OUTPUT_JAR" -C "$ROOT" fabric.mod.json
(cd "$RES" && jar uf "$OUTPUT_JAR" \
  octoclient.mixins.json \
  assets/octoclient/lang/en_us.json assets/octoclient/lang/de_de.json \
  assets/sober \
  assets/octoclient/shaders/core/color_saturation_post.vsh \
  assets/octoclient/shaders/core/color_saturation_post.fsh \
  assets/octoclient/mobile \
  assets/octoclient/textures/setup \
  assets/octoclient/cosmetics/animated-capes.txt \
  assets/octoclient/cosmetics/animated-catalog.txt \
  assets/octoclient/textures/cosmetic/catalog_anim)

echo "Built jar: $OUTPUT_JAR"
