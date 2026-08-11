import fs from "node:fs";
import path from "node:path";

const root = path.resolve(import.meta.dirname, "..");
const outputDir = path.join(root, "src/main/resources/assets/ancientwarfare/geo/block/automation");

const faceNames = ["north", "east", "south", "west", "up", "down"];

function faceUv(face, scale) {
    const [u0, v0, u1, v1] = face.uv;
    return {
        uv: [u0 * scale, v0 * scale],
        uv_size: [(u1 - u0) * scale, (v1 - v0) * scale]
    };
}

function cube(element, uvScale) {
    const faces = {};
    for (const name of faceNames) {
        if (element.faces?.[name]?.uv) {
            faces[name] = faceUv(element.faces[name], uvScale);
        }
    }
    return {
        origin: [element.from[0] - 8, element.from[1], element.from[2] - 8],
        size: element.to.map((value, index) => value - element.from[index]),
        uv: faces
    };
}

function cubeWithSpecialFace(element, uvScale, targetFace) {
    const faces = {};
    for (const name of faceNames) {
        const sourceName = name === targetFace ? "west" : name === "west" ? targetFace : name;
        const face = element.faces?.[sourceName];
        if (face?.uv) {
            faces[name] = faceUv(face, uvScale);
        }
    }
    return {
        origin: [element.from[0] - 8, element.from[1], element.from[2] - 8],
        size: element.to.map((value, index) => value - element.from[index]),
        uv: faces
    };
}

function atlasCube(element, textureOffsets) {
    const faces = {};
    for (const name of faceNames) {
        const face = element.faces?.[name];
        if (!face?.uv) continue;
        const offset = textureOffsets[Number(face.texture)] ?? [0, 0];
        const [u0, v0, u1, v1] = face.uv;
        faces[name] = {
            uv: [u0 + offset[0], v0 + offset[1]],
            uv_size: [u1 - u0, v1 - v0]
        };
    }
    const result = {
        origin: [element.from[0] - 8, element.from[1], element.from[2] - 8],
        size: element.to.map((value, index) => value - element.from[index]),
        uv: faces
    };
    if (element.rotation?.some(value => value !== 0)) {
        result.pivot = [element.origin[0] - 8, element.origin[1], element.origin[2] - 8];
        result.rotation = element.rotation;
    }
    return result;
}

function geometry(identifier, textureWidth, textureHeight, bones) {
    return {
        format_version: "1.12.0",
        "minecraft:geometry": [{
            description: {
                identifier: `geometry.ancientwarfare.${identifier}`,
                texture_width: textureWidth,
                texture_height: textureHeight,
                visible_bounds_width: 6,
                visible_bounds_height: 6,
                visible_bounds_offset: [0, 1, 0]
            },
            bones
        }]
    };
}

function write(name, data) {
    fs.mkdirSync(outputDir, { recursive: true });
    fs.writeFileSync(path.join(outputDir, `${name}.geo.json`), `${JSON.stringify(data, null, 2)}\n`);
}

function convertBbmodel(sourceName, outputName, boneNames) {
    const source = JSON.parse(fs.readFileSync(path.join(root, "blockbench", sourceName), "utf8"));
    const elements = new Map(source.elements.map(element => [element.uuid, element]));
    const groups = new Map(source.groups.map(group => [group.uuid, group]));
    // Blockbench stores the element UUIDs on the outliner entry; group metadata
    // does not reliably contain the children after export.
    const outliner = new Map(source.outliner.map(entry => [entry.uuid, entry]));
    const texture = source.textures[0];
    const textureWidth = texture?.width ?? source.resolution.width;
    const textureHeight = texture?.height ?? source.resolution.height;
    const uvScale = textureWidth / source.resolution.width;
    const bones = source.outliner.map((entry, index) => {
        const group = groups.get(entry.uuid);
        const children = outliner.get(entry.uuid)?.children ?? [];
        return {
            name: boneNames[index],
            pivot: [group.origin[0] - 8, group.origin[1], group.origin[2] - 8],
            cubes: children.map(uuid => cube(elements.get(uuid), uvScale)).filter(Boolean)
        };
    });
    write(outputName, geometry(outputName, textureWidth, textureHeight, bones));
}

function convertFlywheelController() {
    const source = JSON.parse(fs.readFileSync(path.join(root, "blockbench", "aw2_flywheel_controller_original_light.bbmodel"), "utf8"));
    const elements = new Map(source.elements.map(element => [element.uuid, element]));
    const groups = new Map(source.groups.map(group => [group.uuid, group]));
    const bones = source.outliner.map(entry => {
        const group = groups.get(entry.uuid);
        return {
            name: group.name,
            pivot: [group.origin[0] - 8, group.origin[1], group.origin[2] - 8],
            cubes: entry.children.map(uuid => atlasCube(elements.get(uuid), {})).filter(Boolean)
        };
    });
    // The embedded Blockbench texture uses a 16x16 UV space even though the
    // source image metadata is empty. Keep the exported atlas dimensions in
    // that same space so all three tier textures line up in-game.
    write("flywheel_controller", geometry("flywheel_controller", 16, 16, bones));
}

function convertTorqueRouter(sourceName, outputName, prefix) {
    const source = JSON.parse(fs.readFileSync(path.join(root, "blockbench", sourceName), "utf8"));
    const elements = new Map(source.elements.map(element => [element.uuid, element]));
    const groups = new Map(source.groups.map(group => [group.uuid, group]));
    const texture = source.textures[0];
    const textureWidth = texture?.width ?? source.resolution.width;
    const textureHeight = texture?.height ?? source.resolution.height;
    const uvScale = textureWidth / source.resolution.width;
    const centerEntry = source.outliner[0];
    const centerGroup = groups.get(centerEntry.uuid);
    const centerElement = elements.get(centerEntry.children[0]);
    const centerBones = faceNames.map(direction => ({
        name: `${prefix}_center_${direction}`,
        pivot: [centerGroup.origin[0] - 8, centerGroup.origin[1], centerGroup.origin[2] - 8],
        cubes: [cubeWithSpecialFace(centerElement, uvScale, direction)]
    }));
    const rotatingBones = source.outliner.slice(1).map(entry => {
        const group = groups.get(entry.uuid);
        return {
            name: group.name,
            pivot: [group.origin[0] - 8, group.origin[1], group.origin[2] - 8],
            cubes: entry.children.map(uuid => cube(elements.get(uuid), uvScale)).filter(Boolean)
        };
    });
    write(outputName, geometry(outputName, textureWidth, textureHeight, [...centerBones, ...rotatingBones]));
}

convertTorqueRouter("aw2_torque_junction_original_light.bbmodel", "torque_junction", "junction");
convertTorqueRouter("aw2_torque_distributor_original_shared.bbmodel", "torque_distributor", "distributor");
convertFlywheelController();

function convertWaterwheel() {
    const source = JSON.parse(fs.readFileSync(path.join(root,
        "src/main/resources/assets/ancientwarfare/models/block/waterwheel_generator.json"), "utf8"));
    const groups = [
        ["body", 0, 6, [0, 0, 0]],
        ["output_gear", 6, 46, [0, 8, 0]],
        ["waterwheel", 46, source.elements.length, [0, 8, 8]]
    ];
    const bones = groups.map(([name, start, end, pivot]) => ({
        name,
        pivot,
        cubes: source.elements.slice(start, end).map(element => cube(element, 8))
    }));
    write("waterwheel_generator", geometry("waterwheel_generator", 128, 128, bones));
}

function convertStaticWindmill() {
    const source = JSON.parse(fs.readFileSync(path.join(root,
        "src/main/resources/assets/ancientwarfare/models/block/windmill_generator.json"), "utf8"));
    const bones = [{
        name: "body",
        pivot: [0, 0, 0],
        cubes: source.elements.map(element => cube(element, 8))
    }];
    write("windmill_generator_static", geometry("windmill_generator_static", 128, 128, bones));
}

function convertAnimatedWindmill() {
    const source = JSON.parse(fs.readFileSync(path.join(root,
        "blockbench/aw2_windmill_generator_animated.bbmodel"), "utf8"));
    const elements = new Map(source.elements.map(element => [element.uuid, element]));
    const groups = new Map(source.groups.map(group => [group.uuid, group]));
    const names = ["body", "rotating_assembly"];
    const bones = source.outliner.map((entry, index) => {
        const group = groups.get(entry.uuid);
        return {
            name: names[index],
            pivot: [group.origin[0] - 8, group.origin[1], group.origin[2] - 8],
            cubes: entry.children.map(uuid => atlasCube(elements.get(uuid), {
                2: [0, 0],
                3: [64, 0]
            }))
        };
    });
    write("windmill_generator", geometry("windmill_generator", 128, 64, bones));
}

convertBbmodel("aw2_hand_cranked_generator_original.bbmodel", "hand_cranked_generator", [
    "body", "input_gear", "output_gear", "linkage"
]);
convertWaterwheel();
convertStaticWindmill();
convertAnimatedWindmill();
