// Find the center of a visible accessibility node from the emulator.
const xml = require("fs").readFileSync("screens/latest.xml", "utf8");
const label = process.argv[2];
const node = xml.split("<node ").find(s =>
    s.includes('text="' + label + '"') || s.includes('content-desc="' + label + '"'));
if (!node) throw new Error("No such control: " + label);
const [, x, y, right, bottom] = node.match(/bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"/).map(Number);
console.log(Math.floor((x + right) / 2), Math.floor((y + bottom) / 2));
