#!/usr/bin/env node
import { spawnSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";

function die(message) {
  process.stderr.write(`count: ${message}\n`);
  process.exit(2);
}

class CountError extends Error {}
const fail = (message) => {
  throw new CountError(message);
};

const [mode, dash, program, ...args] = process.argv.slice(2);
if (!["instructions", "heap"].includes(mode) || dash !== "--" || !program) {
  die("usage: count.mjs <instructions|heap> -- <program> [args...]");
}
if (os.platform() !== "linux") die(`Valgrind runs on Linux only, not ${os.platform()}; WSL counts as Linux`);

const scratch = fs.mkdtempSync(path.join(os.tmpdir(), "count-"));
const outFile = path.join(scratch, "valgrind.out");
const toolArgs =
  mode === "instructions"
    ? ["--tool=callgrind", `--callgrind-out-file=${outFile}`]
    : ["--tool=dhat", `--dhat-out-file=${outFile}`];

try {
  const res = spawnSync("valgrind", [...toolArgs, "--", program, ...args], { encoding: "utf8", maxBuffer: 64 * 2 ** 20 });
  if (res.error) fail(res.error.code === "ENOENT" ? "valgrind is not installed (apt-get install valgrind)" : res.error.message);
  if (res.status !== 0) fail(`${program} exited ${res.status} under valgrind:\n${res.stderr.trim().split("\n").slice(-20).join("\n")}`);
  process.stdout.write(`${JSON.stringify(mode === "instructions" ? instructions(outFile) : heap(res.stderr))}\n`);
} catch (err) {
  if (!(err instanceof CountError)) throw err;
  process.stderr.write(`count: ${err.message}\n`);
  process.exitCode = 2;
} finally {
  fs.rmSync(scratch, { recursive: true, force: true });
}

function instructions(file) {
  const profile = fs.readFileSync(file, "utf8");
  const total = profile.match(/^(?:summary|totals):\s*(\d+)/m);
  if (!total) fail(`no summary or totals line in the callgrind profile ${file}`);
  return { instructions: Number(total[1]) };
}

function heap(stderr) {
  const num = (s) => Number(s.replaceAll(",", ""));
  const total = stderr.match(/Total:\s+([\d,]+) bytes in ([\d,]+) blocks/);
  const peak = stderr.match(/At t-gmax:\s+([\d,]+) bytes/);
  if (!total || !peak) fail(`no DHAT summary in valgrind's output:\n${stderr.trim().split("\n").slice(-10).join("\n")}`);
  return { heap_bytes: num(total[1]), heap_blocks: num(total[2]), heap_peak_bytes: num(peak[1]) };
}
