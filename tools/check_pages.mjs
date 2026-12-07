// Structural check for the static Pages demo (no browser needed).
import fs from "node:fs";

const W = 768;
const H = 1376;
const problems = [];

const src = fs.readFileSync("docs/data.js", "utf8");
const start = src.indexOf("{");
const end = src.lastIndexOf("}");
if (start < 0 || end < 0) problems.push("docs/data.js has no JSON payload");
const data = JSON.parse(src.slice(start, end + 1));
const screens = new Set(Object.keys(data));

for (const required of ["trim", "picker", "background", "size", "clips", "chat"]) {
  if (!screens.has(required)) problems.push(`missing screen: ${required}`);
  const file = `docs/screens/screen_${required}.jpg`;
  if (!fs.existsSync(file)) problems.push(`missing image: ${file}`);
}

for (const [name, spots] of Object.entries(data)) {
  if (!Array.isArray(spots) || spots.length === 0) {
    problems.push(`${name}: no hotspots`);
    continue;
  }
  for (const spot of spots) {
    const { x, y, w, h, label, action } = spot;
    if (!label) problems.push(`${name}: hotspot without label`);
    if (x < 0 || y < 0 || w <= 0 || h <= 0 || x + w > W || y + h > H) {
      problems.push(`${name}/${label}: out of bounds (${x},${y},${w},${h})`);
    }
    if (action.startsWith("go:") && !screens.has(action.slice(3))) {
      problems.push(`${name}/${label}: unknown target ${action}`);
    }
    if (!action.startsWith("go:") && !action.startsWith("toast:") && action !== "settings") {
      problems.push(`${name}/${label}: unknown action ${action}`);
    }
  }
}

const total = Object.values(data).reduce((n, s) => n + s.length, 0);
if (problems.length) {
  console.error(problems.join("\n"));
  process.exit(1);
}
console.log(`pages demo OK: ${screens.size} screens, ${total} hotspots`);
