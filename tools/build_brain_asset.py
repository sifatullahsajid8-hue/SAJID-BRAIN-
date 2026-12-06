#!/usr/bin/env python3
"""Pack selected BodyParts3D brain meshes into a compact static GLB."""

import argparse
import csv
import json
import math
import struct
import zipfile
from pathlib import Path


REGIONS = (
    ("frontal", "surface", "partof", ("FMA72969", "FMA72970")),
    ("parietal", "surface", "partof", ("FMA72973", "FMA72974")),
    ("temporal", "surface", "partof", ("FMA72971", "FMA72972")),
    ("occipital", "surface", "partof", ("FMA72975", "FMA72976")),
    ("insula", "internal", "partof", ("FMA72977", "FMA72978")),
    ("cerebellum", "surface", "isa", ("FMA67944",)),
    ("midbrain", "internal", "isa", ("FMA61993",)),
    ("pons", "internal", "isa", ("FMA67943",)),
    ("medulla", "internal", "isa", ("FMA62004",)),
    ("thalamus", "internal", "isa", ("FMA62007",)),
    ("hypothalamus", "internal", "isa", ("FMA62008",)),
    ("hippocampus", "internal", "isa", ("FMA62493",)),
    ("amygdala", "internal", "isa", ("FMA61841",)),
    ("corpus-callosum", "internal", "isa", ("FMA86464",)),
    ("basal-ganglia", "internal", "isa", ("FMA61833", "FMA61834", "FMA61835")),
)


def load_element_ids(table_path, concept_ids):
    with table_path.open(newline="", encoding="utf-8") as source:
        rows = csv.DictReader(source, delimiter="\t")
        selected = sorted({
            row["element file id"]
            for row in rows
            if row["concept id"] in concept_ids
        })
    if not selected:
        raise ValueError(f"No source meshes found for {', '.join(concept_ids)} in {table_path}")
    return selected


def parse_obj(data, source_name):
    positions = []
    normals = []
    faces = []
    for raw_line in data.decode("utf-8").splitlines():
        fields = raw_line.split()
        if not fields:
            continue
        if fields[0] == "v":
            positions.append(tuple(map(float, fields[1:4])))
        elif fields[0] == "vn":
            normals.append(tuple(map(float, fields[1:4])))
        elif fields[0] == "f":
            face = []
            for field in fields[1:]:
                values = field.split("/")
                vertex_index = int(values[0])
                normal_index = int(values[2]) if len(values) > 2 and values[2] else 0
                if vertex_index < 0:
                    vertex_index = len(positions) + vertex_index + 1
                if normal_index < 0:
                    normal_index = len(normals) + normal_index + 1
                if not 1 <= vertex_index <= len(positions):
                    raise ValueError(f"Invalid vertex index in {source_name}")
                if normal_index and not 1 <= normal_index <= len(normals):
                    raise ValueError(f"Invalid normal index in {source_name}")
                face.append((vertex_index - 1, normal_index - 1 if normal_index else -1))
            if len(face) < 3:
                raise ValueError(f"Invalid face in {source_name}")
            faces.append(face)
    if not positions or not faces:
        raise ValueError(f"Empty mesh in {source_name}")

    vertices = []
    indices = []
    lookup = {}

    def transformed_position(index):
        x, y, z = positions[index]
        return (x, z, -y)

    def transformed_normal(index):
        x, y, z = normals[index]
        return normalize((x, z, -y))

    for face in faces:
        for offset in range(1, len(face) - 1):
            triangle = [face[0], face[offset], face[offset + 1]]
            fallback_normal = None
            if any(normal_index < 0 for _, normal_index in triangle):
                p0, p1, p2 = (transformed_position(vertex) for vertex, _ in triangle)
                fallback_normal = normalize(cross(subtract(p1, p0), subtract(p2, p0)))
            for vertex_index, normal_index in triangle:
                key = (vertex_index, normal_index)
                if key not in lookup:
                    normal = transformed_normal(normal_index) if normal_index >= 0 else fallback_normal
                    lookup[key] = len(vertices)
                    vertices.append((transformed_position(vertex_index), normal))
                indices.append(lookup[key])

    if len(vertices) > 65535:
        raise ValueError(f"{source_name} exceeds GLES2's 16-bit index limit")
    return {"vertices": vertices, "indices": indices, "triangles": len(indices) // 3}


def normalize(vector):
    length = math.sqrt(sum(component * component for component in vector))
    if length == 0:
        return (0.0, 1.0, 0.0)
    return tuple(component / length for component in vector)


def subtract(left, right):
    return tuple(a - b for a, b in zip(left, right))


def cross(left, right):
    return (
        left[1] * right[2] - left[2] * right[1],
        left[2] * right[0] - left[0] * right[2],
        left[0] * right[1] - left[1] * right[0],
    )


def add_blob(binary, blob, target=None, stride=None):
    while len(binary) % 4:
        binary.append(0)
    offset = len(binary)
    binary.extend(blob)
    view = {"buffer": 0, "byteOffset": offset, "byteLength": len(blob)}
    if target is not None:
        view["target"] = target
    if stride is not None:
        view["byteStride"] = stride
    return view


def make_glb(regions, output_path):
    all_positions = [
        vertex[0]
        for region in regions
        for mesh in region["meshes"]
        for vertex in mesh["vertices"]
    ]
    minimum = tuple(min(point[axis] for point in all_positions) for axis in range(3))
    maximum = tuple(max(point[axis] for point in all_positions) for axis in range(3))
    center = tuple((minimum[axis] + maximum[axis]) / 2 for axis in range(3))
    scale = 1.85 / max(maximum[axis] - minimum[axis] for axis in range(3))

    binary = bytearray()
    buffer_views = []
    accessors = []
    gltf_meshes = []
    nodes = []
    triangle_count = 0

    for region in regions:
        primitives = []
        for mesh in region["meshes"]:
            interleaved = bytearray()
            normalized_positions = []
            for position, normal in mesh["vertices"]:
                point = tuple((position[axis] - center[axis]) * scale for axis in range(3))
                normalized_positions.append(point)
                interleaved.extend(struct.pack("<6f", *point, *normal))
            vertex_view = add_blob(binary, interleaved, target=34962, stride=24)
            vertex_view_index = len(buffer_views)
            buffer_views.append(vertex_view)

            position_index = len(accessors)
            accessors.append({
                "bufferView": vertex_view_index,
                "byteOffset": 0,
                "componentType": 5126,
                "count": len(mesh["vertices"]),
                "type": "VEC3",
                "min": [min(point[axis] for point in normalized_positions) for axis in range(3)],
                "max": [max(point[axis] for point in normalized_positions) for axis in range(3)],
            })
            normal_index = len(accessors)
            accessors.append({
                "bufferView": vertex_view_index,
                "byteOffset": 12,
                "componentType": 5126,
                "count": len(mesh["vertices"]),
                "type": "VEC3",
            })

            index_blob = struct.pack(f"<{len(mesh['indices'])}H", *mesh["indices"])
            index_view = add_blob(binary, index_blob, target=34963)
            index_view_index = len(buffer_views)
            buffer_views.append(index_view)
            indices_index = len(accessors)
            accessors.append({
                "bufferView": index_view_index,
                "componentType": 5123,
                "count": len(mesh["indices"]),
                "type": "SCALAR",
                "min": [min(mesh["indices"])],
                "max": [max(mesh["indices"])],
            })
            primitives.append({
                "attributes": {"POSITION": position_index, "NORMAL": normal_index},
                "indices": indices_index,
                "mode": 4,
            })
            triangle_count += mesh["triangles"]
        gltf_meshes.append({"name": region["id"], "primitives": primitives})
        nodes.append({"name": region["id"], "mesh": len(gltf_meshes) - 1})

    gltf = {
        "asset": {
            "version": "2.0",
            "generator": "SAJID BodyParts3D mesh packer",
            "copyright": "BodyParts3D, © The Database Center for Life Science licensed under CC Attribution 4.0 International",
        },
        "scene": 0,
        "scenes": [{"nodes": list(range(len(nodes)))}],
        "nodes": nodes,
        "meshes": gltf_meshes,
        "buffers": [{"byteLength": len(binary)}],
        "bufferViews": buffer_views,
        "accessors": accessors,
    }

    json_chunk = json.dumps(gltf, separators=(",", ":"), ensure_ascii=True).encode("utf-8")
    json_chunk += b" " * ((-len(json_chunk)) % 4)
    binary_chunk = bytes(binary) + b"\0" * ((-len(binary)) % 4)
    total_length = 12 + 8 + len(json_chunk) + 8 + len(binary_chunk)
    with output_path.open("wb") as output:
        output.write(struct.pack("<III", 0x46546C67, 2, total_length))
        output.write(struct.pack("<II", len(json_chunk), 0x4E4F534A))
        output.write(json_chunk)
        output.write(struct.pack("<II", len(binary_chunk), 0x004E4942))
        output.write(binary_chunk)
    return triangle_count


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--partof-zip", type=Path, required=True)
    parser.add_argument("--isa-zip", type=Path, required=True)
    parser.add_argument("--partof-elements", type=Path, required=True)
    parser.add_argument("--isa-elements", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()

    archives = {
        "partof": zipfile.ZipFile(args.partof_zip),
        "isa": zipfile.ZipFile(args.isa_zip),
    }
    tables = {"partof": args.partof_elements, "isa": args.isa_elements}
    regions = []
    for region_id, layer, tree, concepts in REGIONS:
        element_ids = load_element_ids(tables[tree], concepts)
        prefix = f"{tree}_BP3D_4.0_obj_99/"
        mesh_data = []
        for element_id in element_ids:
            mesh_path = prefix + element_id + ".obj"
            try:
                source = archives[tree].read(mesh_path)
            except KeyError as error:
                raise ValueError(f"Missing licensed source mesh: {mesh_path}") from error
            mesh_data.append(parse_obj(source, mesh_path))
        regions.append({"id": region_id, "layer": layer, "meshes": mesh_data})
        print(f"{region_id}: {len(mesh_data)} source meshes, "
              f"{sum(mesh['triangles'] for mesh in mesh_data)} triangles")

    args.output.parent.mkdir(parents=True, exist_ok=True)
    triangles = make_glb(regions, args.output)
    print(f"Packed {len(regions)} selectable regions and {triangles} triangles into "
          f"{args.output} ({args.output.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
