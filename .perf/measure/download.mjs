// Builds the JVM download bench (incremental) and runs one measured download of the fixture.
// Prints the bench's JSON line last: {"extract_us":..,"transfer_us":..,"bytes":..}.
// JAVA_HOME defaults to the JDK 17 this machine's baselines were taken with.
import { spawnSync } from "node:child_process";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..", "..");
const bench = join(here, "download-bench");
const win = process.platform === "win32";
const env = {
  ...process.env,
  JAVA_HOME: process.env.JAVA_HOME || "C:/Program Files/Microsoft/jdk-17.0.21.103-hotspot",
};

function run(command) {
  const res = spawnSync(command, { cwd: root, env, encoding: "utf8", shell: true });
  if (res.status !== 0) {
    process.stderr.write(res.stdout + res.stderr);
    process.exit(res.status ?? 1);
  }
  return res.stdout;
}

const gradlew = join(root, win ? "gradlew.bat" : "gradlew");
run(`"${gradlew}" -q -p "${bench}" installDist`);
const bin = join(bench, "build", "install", "download-bench", "bin", win ? "download-bench.bat" : "download-bench");
const out = run(`"${bin}"`).trim().split(/\r?\n/);
console.log(out[out.length - 1]);
