#!/bin/bash
# Ovoz egasini taniydigan model: rasmiy fayl olinadi, tekshiriladi va old qism (fbank) bilan bitta faylga yig'iladi.
# Model: WeSpeaker CAM++ (VoxCeleb), CC BY 4.0. Ishlatish: tools/ovozim/yasa.sh app/ovozim.onnx
set -e
D=$(cd "$(dirname "$0")" && pwd); T=$(mktemp -d)
curl -sSfL --retry 5 --retry-all-errors -o "$T/a.onnx" "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/wespeaker_en_voxceleb_CAM%2B%2B.onnx"
echo "00eddc01af58afef93d870df1138e41711619b4b7c1c505b48106ee003daa833  $T/a.onnx" | sha256sum -c -
python3 -c "import onnx" 2>/dev/null || pip install -q onnx
python3 "$D/yig.py" "$D/old.onnx" "$T/a.onnx" "$1"
ls -la "$1"
