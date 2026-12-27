#!/bin/sh
# Builds VoxelCraft's land generator (native/voxelgen, Rust) to WebAssembly and writes it into voxel.js (the line "var VX_GEN=").
# Needs: rustup target add wasm32-unknown-unknown. After it: python3 -I scripts/voxelpack.py
set -e
cd "$(dirname "$0")/.."
(cd native/voxelgen && cargo build --release --target wasm32-unknown-unknown)
python3 -I - <<'P'
import base64, re
w = base64.b64encode(open('native/voxelgen/target/wasm32-unknown-unknown/release/voxelgen.wasm', 'rb').read()).decode()
p = 'extras/src/voxelcraft/voxel.js'
s = open(p, encoding='utf8').read()
s, n = re.subn(r'(?m)^var VX_GEN="[^"]*"', lambda m: 'var VX_GEN="' + w + '"', s)
assert n == 1
open(p, 'w', encoding='utf8').write(s)
print('voxelgen', len(w))
P
