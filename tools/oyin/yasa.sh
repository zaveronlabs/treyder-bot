#!/bin/bash
# O'yindagi ismlarni o'qiydigan model: PP-OCRv3 rec (PaddleOCR, Apache-2.0), rapidocr-onnxruntime paketidan olinadi va tekshiriladi.
# Ishlatish: tools/oyin/yasa.sh app/oyin_oqi.onnx
set -e
T=$(mktemp -d)
for i in 1 2 3 4; do python3 -m pip download -q --no-deps --only-binary=:all: -d "$T" rapidocr-onnxruntime==1.2.3 && break; sleep 10; done
unzip -q -o "$T"/rapidocr_onnxruntime-1.2.3-*.whl 'rapidocr_onnxruntime/models/ch_PP-OCRv3_rec_infer.onnx' -d "$T"
echo "897a3ededb38fee0dae2c1ccee38241f37df202c9509e3abca02e9217c5ee615  $T/rapidocr_onnxruntime/models/ch_PP-OCRv3_rec_infer.onnx" | sha256sum -c -
cp "$T/rapidocr_onnxruntime/models/ch_PP-OCRv3_rec_infer.onnx" "$1"
rm -rf "$T"; ls -la "$1"
