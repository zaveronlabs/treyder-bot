# old.onnx + model -> bitta fayl; python yig.py old.onnx model.onnx chiq.onnx [int8]
import sys,onnx
from onnx import compose,version_converter
a=onnx.load(sys.argv[1]); b=onnx.load(sys.argv[2])
print({p.key:p.value[:80] for p in b.metadata_props}, [(i.name,[d.dim_param or d.dim_value for d in i.type.tensor_type.shape.dim]) for i in b.graph.input],[o.name for o in b.graph.output],b.opset_import[0].version)
if len(sys.argv)>4:
    from onnxruntime.quantization import quantize_dynamic,QuantType
    quantize_dynamic(sys.argv[2],'/tmp/q.onnx',weight_type=QuantType.QUInt8); b=onnx.load('/tmp/q.onnx')
v=max(x.version for x in b.opset_import if x.domain in('','ai.onnx'))
if v<13: b=version_converter.convert_version(b,17); v=17
assert v<18
for x in a.opset_import: x.version=v       # old qismdagi amallar 13..17 da bir xil
b.ir_version=a.ir_version=9
ini={i.name for i in b.graph.initializer}; inp=[i.name for i in b.graph.input if i.name not in ini][0]
m=compose.merge_models(compose.add_prefix(a,'o_'),b,io_map=[('o_f',inp)])
g=[i for i in m.graph.input][0]; assert g.name=='o_x',[i.name for i in m.graph.input]
for n in m.graph.node:
    for k,x in enumerate(n.input):
        if x=='o_x': n.input[k]='x'
g.name='x'; onnx.save(m,sys.argv[3]); print('ok',sys.argv[3])
