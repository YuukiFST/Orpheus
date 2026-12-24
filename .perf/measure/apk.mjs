// Sizes of the arm64 release APK: `gradlew :app:assembleRelease` first, or pass an APK path.
// Reads the zip central directory, so the numbers are the compressed bytes a phone downloads.
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const apk = process.argv[2] ?? join(root, "app/build/outputs/apk/release/app-arm64-v8a-release.apk");
const zip = readFileSync(apk);

const END_OF_CENTRAL_DIR = 0x06054b50;
let end = zip.length - 22;
while (end >= 0 && zip.readUInt32LE(end) !== END_OF_CENTRAL_DIR) end--;
if (end < 0) throw new Error(`${apk} is not a zip file`);

const groups = { dex: 0, font: 0, native: 0, java_resources: 0, resources: 0, baseline_profile: 0 };
let dexRaw = 0;
let at = zip.readUInt32LE(end + 16);
for (let left = zip.readUInt16LE(end + 10); left > 0; left--) {
  const packed = zip.readUInt32LE(at + 20);
  const nameLength = zip.readUInt16LE(at + 28);
  const name = zip.toString("utf8", at + 46, at + 46 + nameLength);
  if (name.endsWith(".dex")) {
    groups.dex += packed;
    dexRaw += zip.readUInt32LE(at + 24);
  } else if (/\.(ttf|otf)$/.test(name)) groups.font += packed;
  else if (name.endsWith(".so")) groups.native += packed;
  else if (name.includes("dexopt/")) groups.baseline_profile += packed;
  else if (name.startsWith("res/") || name === "resources.arsc") groups.resources += packed;
  else groups.java_resources += packed;
  at += 46 + nameLength + zip.readUInt16LE(at + 30) + zip.readUInt16LE(at + 32);
}

const bytes = Object.fromEntries(Object.entries(groups).map(([name, size]) => [`${name}_bytes`, size]));
console.log(JSON.stringify({ apk_bytes: zip.length, ...bytes, dex_raw_bytes: dexRaw }));
