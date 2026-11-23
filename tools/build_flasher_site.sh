#!/usr/bin/env bash
# Assemble the browser flasher site (web/) with firmware binaries and ESP Web Tools manifests.
#
#   tools/build_flasher_site.sh <version> <out_dir>
#
# Expects the firmware envs below to be built already (pio run -e ...). Used by the release
# workflow; also works locally:
#   (cd firmware && pio run -e nodemcuv2 -e nodemcuv2_sh1106 -e nodemcuv2_128x32 -e nodemcuv2_ssd1327 -e paneldiag)
#   tools/build_flasher_site.sh dev _site && python3 -m http.server -d _site 8000
set -euo pipefail

VERSION="${1:?version required}"
OUT="${2:?output dir required}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ENVS=(nodemcuv2 nodemcuv2_sh1106 nodemcuv2_128x32 nodemcuv2_ssd1327 paneldiag)

rm -rf "$OUT"
mkdir -p "$OUT/firmware"
cp -R "$ROOT/web/." "$OUT/"

for env in "${ENVS[@]}"; do
  bin="$ROOT/firmware/.pio/build/$env/firmware.bin"
  [[ -f "$bin" ]] || { echo "Missing $bin (build it with: pio run -e $env)" >&2; exit 1; }
  cp "$bin" "$OUT/firmware/wayglance-$env.bin"

  name="Wayglance"
  [[ "$env" == "paneldiag" ]] && name="Wayglance panel test"

  # The NodeMCU's flash image starts at offset 0. new_install_prompt_erase offers a full erase,
  # which also clears the saved WiFi and pairing code.
  cat > "$OUT/firmware/manifest-$env.json" <<EOF
{
  "name": "$name ($env)",
  "version": "$VERSION",
  "new_install_prompt_erase": true,
  "builds": [
    {
      "chipFamily": "ESP8266",
      "parts": [{ "path": "wayglance-$env.bin", "offset": 0 }]
    }
  ]
}
EOF
done

echo "Flasher site for $VERSION written to $OUT"
