"""Restore explicit batch-one dimensions removed by the LiteRT converter."""

import argparse
import copy
from pathlib import Path

import flatbuffers
import numpy as np
from ai_edge_litert import schema_py_generated as schema
from ai_edge_litert.interpreter import Interpreter


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("source")
    parser.add_argument("destination")
    args = parser.parse_args()
    data = Path(args.source).read_bytes()
    model = schema.ModelT.InitFromObj(schema.Model.GetRootAsModel(data, 0))
    reshape_code = next(i for i, code in enumerate(model.operatorCodes)
                        if code.builtinCode == schema.BuiltinOperator.RESHAPE)
    changes = 0
    for graph in model.subgraphs:
        operators = []
        for operator in graph.operators:
            if model.operatorCodes[operator.opcodeIndex].builtinCode == schema.BuiltinOperator.BATCH_MATMUL:
                operator.inputs = operator.inputs.copy()
                for position, index in enumerate(operator.inputs):
                    tensor = graph.tensors[index]
                    if len(tensor.shape) != 2:
                        continue
                    # A dynamic rank-two operand is interpreted as batch=N by older GPU delegates.
                    # Inserting a reshape preserves every value and the matrix multiplication.
                    expanded = copy.deepcopy(tensor)
                    expanded.name = tensor.name + b"_batch_one"
                    expanded.shape = np.array([1, *tensor.shape], dtype=np.int32)
                    expanded.shapeSignature = expanded.shape.copy()
                    expanded.buffer = 0
                    graph.tensors.append(expanded)
                    reshape = schema.OperatorT()
                    reshape.opcodeIndex = reshape_code
                    reshape.inputs = np.array([index], dtype=np.int32)
                    reshape.outputs = np.array([len(graph.tensors) - 1], dtype=np.int32)
                    reshape.builtinOptionsType = schema.BuiltinOptions.ReshapeOptions
                    reshape.builtinOptions = schema.ReshapeOptionsT()
                    reshape.builtinOptions.newShape = expanded.shape.copy()
                    operators.append(reshape)
                    operator.inputs[position] = len(graph.tensors) - 1
                    changes += 1
            operators.append(operator)
        graph.operators = operators
    builder = flatbuffers.Builder(0)
    builder.Finish(model.Pack(builder), file_identifier=b"TFL3")
    Path(args.destination).write_bytes(builder.Output())
    original = Interpreter(model_path=args.source, num_threads=4)
    revised = Interpreter(model_path=args.destination, num_threads=4)
    original.allocate_tensors()
    revised.allocate_tensors()
    sample = np.random.default_rng(0).random(original.get_input_details()[0]["shape"], dtype=np.float32)
    results = []
    for interpreter in (original, revised):
        interpreter.set_tensor(interpreter.get_input_details()[0]["index"], sample)
        interpreter.invoke()
        results.append(interpreter.get_tensor(interpreter.get_output_details()[0]["index"]))
    np.testing.assert_allclose(results[0], results[1], rtol=1e-5, atol=1e-4)
    print(f"Inserted {changes} batch-one reshapes; max output delta {np.max(np.abs(results[0] - results[1]))}")


if __name__ == "__main__":
    main()
