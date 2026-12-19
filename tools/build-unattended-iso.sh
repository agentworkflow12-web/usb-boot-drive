#!/usr/bin/env bash
# Windows ISO ko unattended banata hai: autounattend.xml ISO ki root par daal deta hai.
# Istemal: ./build-unattended-iso.sh windows.iso out.iso
set -e

SRC="${1:?usage: build-unattended-iso.sh <windows.iso> <out.iso>}"
OUT="${2:?usage: build-unattended-iso.sh <windows.iso> <out.iso>}"
HERE="$(cd "$(dirname "$0")" && pwd)"
WORK="$(mktemp -d)"

for tool in xorriso 7z; do
  command -v "$tool" >/dev/null || { echo "missing: $tool (apt install xorriso p7zip-full)"; exit 1; }
done

echo "extracting $SRC"
7z x -y -o"$WORK/iso" "$SRC" >/dev/null
cp "$HERE/autounattend.xml" "$WORK/iso/autounattend.xml"

echo "rebuilding $OUT"
xorriso -as mkisofs \
  -iso-level 3 \
  -volid "WIN_UNATTEND" \
  -J -joliet-long \
  -b boot/etfsboot.com -no-emul-boot -boot-load-size 8 -boot-info-table \
  -eltorito-alt-boot -e efi/microsoft/boot/efisys.bin -no-emul-boot \
  -o "$OUT" "$WORK/iso"

rm -r "$WORK"
echo "done: $OUT"
