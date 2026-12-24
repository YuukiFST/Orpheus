// Drives a phone over adb and prints one JSON line of metrics for one scenario:
//   node .perf/measure/phone.mjs <startup|library|play|youtube|navigate|sheet|idle|memory>
// The phone must be unlocked, with music on it and the app already installed.
// PERF_PACKAGE picks the build, so two builds installed side by side (-Porpheus.appIdSuffix) can be compared.
import { execFileSync } from "node:child_process";
import { join } from "node:path";

const PACKAGE = process.env.PERF_PACKAGE ?? "com.yuukifst.orpheus.perf";
const COMPONENT = `${PACKAGE}/com.yuukifst.orpheus.MainActivity`;
const sdk = process.env.ANDROID_HOME ?? process.env.ANDROID_SDK_ROOT;
const ADB = sdk ? join(sdk, "platform-tools", "adb") : "adb";
const SETTLE_MS = 6_000;
const IDLE_WINDOW_MS = 20_000;

const sleep = (ms) => Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms);
const adb = (...args) => execFileSync(ADB, args, { encoding: "utf8", maxBuffer: 64 << 20 }).replaceAll("\r", "");
const shell = (command) => adb("shell", command);

function match(text, pattern, what) {
  const found = text.match(pattern);
  if (!found) throw new Error(`no ${what} in:\n${text.slice(0, 1500)}`);
  return found[1];
}

const [width, height] = match(shell("wm size"), /(\d+x\d+)\s*$/, "screen size").split("x").map(Number);
const x = (share) => Math.round(width * share);
const y = (share) => Math.round(height * share);
function swipe(x1, y1, x2, y2, ms) {
  requireFocus();
  shell(`input swipe ${x(x1)} ${y(y1)} ${x(x2)} ${y(y2)} ${ms}`);
}
// A notification shade or another app on top would take the touch, so nothing is sent unless the app has focus.
function requireFocus() {
  const focus = shell("dumpsys window 2>/dev/null | grep mCurrentFocus; true");
  if (!focus.includes(`${PACKAGE}/`)) throw new Error(`the app is not in front: ${focus.trim()}`);
}
function tap(px, py) {
  requireFocus();
  shell(`input tap ${px} ${py}`);
}

const ticksPerSecond = Number(shell("getconf CLK_TCK"));
const pid = () => match(shell(`pidof ${PACKAGE}`), /^(\d+)/, "app process");
function cpuUs() {
  const fields = shell(`cat /proc/${pid()}/stat`).split(") ")[1].split(" ");
  return ((Number(fields[11]) + Number(fields[12])) * 1_000_000) / ticksPerSecond;
}

function launch() {
  adb("logcat", "-c");
  const out = shell(`am start -W -n ${COMPONENT} --ez is_benchmark true`);
  return Number(match(out, /TotalTime: (\d+)/, "TotalTime")) * 1000;
}

function fullyDrawnUs() {
  for (let attempt = 0; attempt < 40; attempt++) {
    const line = adb("logcat", "-d", "-s", "ActivityTaskManager:I").match(/Fully drawn \S+: \+(?:(\d+)s)?(\d+)ms/);
    if (line) return (Number(line[1] ?? 0) * 1000 + Number(line[2])) * 1000;
    sleep(250);
  }
  throw new Error("the app never reported fully drawn");
}

function coldLaunch() {
  shell(`am force-stop ${PACKAGE}`);
  sleep(1_500);
  return launch();
}

function openSongsTab() {
  const songsTab = nodeCenter("OFFLINE");
  if (!songsTab) throw new Error("the Offline (songs) tab is not on screen");
  tap(...songsTab);
  sleep(1_500);
}

function measureFrames(interaction) {
  shell(`dumpsys gfxinfo ${PACKAGE} reset`);
  const cpuBefore = cpuUs();
  interaction();
  const cpu = cpuUs() - cpuBefore;
  const stats = shell(`dumpsys gfxinfo ${PACKAGE}`);
  const number = (pattern, what) => Number(match(stats, pattern, what));
  return {
    frames: number(/Total frames rendered: (\d+)/, "frame count"),
    frame_us_p50: number(/50th percentile: (\d+)ms/, "p50") * 1000,
    frame_us_p95: number(/95th percentile: (\d+)ms/, "p95") * 1000,
    frame_us_p99: number(/99th percentile: (\d+)ms/, "p99") * 1000,
    missed_deadlines: number(/Number Frame deadline missed: (\d+)/, "missed deadlines"),
    cpu_us: cpu,
  };
}

const prefixed = (prefix, values) =>
  Object.fromEntries(Object.entries(values).map(([key, value]) => [`${prefix}_${key}`, value]));

function nodeCenter(description) {
  const exact = /^\^.*\$$/.test(description);
  shell("uiautomator dump /data/local/tmp/orpheus-ui.xml");
  const xml = shell("cat /data/local/tmp/orpheus-ui.xml");
  const node = xml.match(new RegExp(`<node[^>]*(?:content-desc|text)="${exact ? description.slice(1, -1) : `[^"]*(?:${description})[^"]*`}"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"`, "i"));
  if (!node) return null;
  const [left, top, right, bottom] = node.slice(1).map(Number);
  return [Math.round((left + right) / 2), Math.round((top + bottom) / 2)];
}


const playbackState = () =>
  shell("dumpsys media_session").split(/\n(?=    \S)/).find((session) => session.includes(`package=${PACKAGE}\n`))
    ?.match(/state=(?:PlaybackState \{state=)?(\w+)/)?.[1] ?? "none";
const isPlaying = () => /PLAYING|^3$/.test(playbackState());

function waitForPlaying(expected) {
  for (let attempt = 0; attempt < 30; attempt++) {
    if (isPlaying() === expected) return;
    sleep(300);
  }
  throw new Error(`playback never became ${expected ? "playing" : "paused"}: ${playbackState()}`);
}

const median = (values) => [...values].sort((a, b) => a - b)[values.length >> 1];

// Tap until the media session reports the new song playing. Both ends read the phone's boot clock; the start
// includes the ~50 ms `input` needs to inject the tap, the same for every build.
function tapToPlayingUs(px, py) {
  requireFocus();
  const out = shell(`
    session() { dumpsys media_session | grep -A16 "package=${PACKAGE}\$" | grep -E "^ +state=|description="; }
    before=$(session | grep -o "description=.*")
    start=$(cut -d" " -f1 /proc/uptime)
    input tap ${px} ${py}
    i=0
    while [ $i -lt 1200 ]; do
      now=$(session)
      case "$now" in *PLAYING*) [ "$(echo "$now" | grep -o "description=.*")" != "$before" ] && break;; esac
      i=$((i+1))
    done
    echo "start=$start $now"`);
  const start = Number(match(out, /start=([\d.]+)/, "tap time")) * 1000;
  const [, position, updated] = out.match(/PLAYING\(3\), position=(\d+),.*?updated=(\d+)/) ?? [];
  if (!updated) throw new Error(`the tapped song never played:
${out}`);
  return Math.round(Number(updated) - Number(position) - start) * 1000;
}

// Muted for the whole run, volume restored at the end.
function withMutedPlayback(run) {
  const volume = match(shell("cmd media_session volume --stream 3 --get"), /volume is (\d+)/, "volume");
  shell("cmd media_session volume --stream 3 --set 0");
  try {
    coldLaunch();
    sleep(SETTLE_MS);
    if (!isPlaying()) {
      openSongsTab();
      tap(x(0.4), y(0.54)); // the middle of a row; y 0.5 falls in the gap between two
    }
    waitForPlaying(true);
    sleep(3_000);
    return run();
  } finally {
    // A queue saved while playing starts playing on the next launch and skews the scenario after this one.
    shell("input keyevent MEDIA_PAUSE");
    sleep(3_000);
    shell(`am force-stop ${PACKAGE}`);
    shell(`cmd media_session volume --stream 3 --set ${volume}`);
  }
}

const scenarios = {
  startup() {
    // The app reopens on the last library tab, so every run starts from the songs tab.
    launch();
    sleep(2_000);
    openSongsTab();
    const cold_first_frame_us = coldLaunch();
    const cold_content_us = fullyDrawnUs();
    sleep(SETTLE_MS);
    const cold_cpu_us = cpuUs();
    shell("input keyevent HOME");
    sleep(1_500);
    return { cold_first_frame_us, cold_content_us, cold_cpu_us, hot_first_frame_us: launch() };
  },

  library() {
    coldLaunch();
    sleep(SETTLE_MS);
    openSongsTab();
    const fling = measureFrames(() => {
      for (let i = 0; i < 5; i++) swipe(0.5, 0.75, 0.5, 0.25, 120), sleep(500);
      for (let i = 0; i < 5; i++) swipe(0.5, 0.35, 0.5, 0.8, 120), sleep(500);
    });
    const tabs = measureFrames(() => {
      for (let i = 0; i < 4; i++) swipe(0.9, 0.5, 0.1, 0.5, 150), sleep(700);
      for (let i = 0; i < 4; i++) swipe(0.1, 0.5, 0.9, 0.5, 150), sleep(700);
    });
    return { ...prefixed("fling", fling), ...prefixed("tabs", tabs) };
  },

  play() {
    return withMutedPlayback(() => {
      const rows = [0.45, 0.62, 0.37, 0.54, 0.45, 0.62, 0.37];
      return { local_start_us: median(rows.map((row) => (sleep(2_500), tapToPlayingUs(x(0.4), y(row))))) };
    });
  },

  youtube() {
    return withMutedPlayback(() => {
      shell("input keyevent MEDIA_PAUSE");
      tap(...nodeCenter("^Search$"));
      sleep(2_000);
      tap(...nodeCenter("Search YouTube"));
      sleep(1_000);
      requireFocus();
      shell("input text 'big%sbuck%sbunny'; input keyevent ENTER; sleep 6; input keyevent BACK");
      sleep(1_500);
      const [first, second, third] = [0.215, 0.335, 0.455].map((row) => {
        const us = tapToPlayingUs(x(0.5), y(row));
        sleep(4_000);
        return us;
      });
      return { top_result_us: first, second_result_us: second, third_result_us: third };
    });
  },

  navigate() {
    coldLaunch();
    sleep(SETTLE_MS);
    openSongsTab();
    const openAndBack = () => {
      const row = [x(0.4), y(0.54)];
      for (let i = 0; i < 4; i++) {
        tap(...row);
        sleep(900);
        shell("input keyevent BACK");
        sleep(900);
      }
    };
    swipe(0.9, 0.5, 0.1, 0.5, 150);
    sleep(1_500);
    const album = measureFrames(openAndBack);
    swipe(0.9, 0.5, 0.1, 0.5, 150);
    sleep(1_500);
    const artist = measureFrames(openAndBack);
    const bar = ["Search", "Downloads", "Library"].map((tab) => nodeCenter(`^${tab}$`));
    const tabs = measureFrames(() => {
      for (let i = 0; i < 3; i++) for (const tab of bar) tap(...tab), sleep(700);
    });
    return { ...prefixed("album", album), ...prefixed("artist", artist), ...prefixed("tabs", tabs) };
  },

  sheet() {
    return withMutedPlayback(() => {
      const mini = nodeCenter("player sheet collapsed") ?? [x(0.4), y(0.86)];
      const sheet = measureFrames(() => {
        for (let i = 0; i < 4; i++) {
          tap(...mini);
          sleep(900);
          swipe(0.5, 0.15, 0.5, 0.9, 200);
          sleep(900);
        }
      });
      tap(...mini);
      sleep(1_500);
      const skip = measureFrames(() => {
        for (let i = 0; i < 5; i++) shell("input keyevent MEDIA_NEXT"), sleep(1_500);
      });
      return { ...prefixed("open_close", sheet), ...prefixed("skip", skip) };
    });
  },

  idle() {
    return withMutedPlayback(() => {
      const playing = measureFrames(() => sleep(IDLE_WINDOW_MS));
      shell("input keyevent HOME");
      sleep(3_000);
      const cpuBefore = cpuUs();
      sleep(IDLE_WINDOW_MS);
      const background_playing_cpu_us = cpuUs() - cpuBefore;
      launch();
      shell("input keyevent MEDIA_PAUSE");
      waitForPlaying(false);
      sleep(4_000);
      const paused = measureFrames(() => sleep(IDLE_WINDOW_MS));
      return {
        playing_frames: playing.frames,
        playing_cpu_us: playing.cpu_us,
        background_playing_cpu_us,
        paused_frames: paused.frames,
        paused_cpu_us: paused.cpu_us,
      };
    });
  },

  memory() {
    coldLaunch();
    sleep(SETTLE_MS * 2);
    // The first read makes the app collect garbage; the second counts only memory still in use.
    shell(`dumpsys meminfo ${PACKAGE}`);
    sleep(3_000);
    const info = shell(`dumpsys meminfo ${PACKAGE}`);
    const kb = (label) => Number(match(info, new RegExp(`${label}:\\s+(\\d+)`), label));
    return {
      total_pss_mb: kb("TOTAL PSS") / 1024,
      java_heap_mb: kb("Java Heap") / 1024,
      native_heap_mb: kb("Native Heap") / 1024,
      graphics_mb: kb("Graphics") / 1024,
    };
  },
};

const scenario = scenarios[process.argv[2]];
if (!scenario) throw new Error(`usage: phone.mjs <${Object.keys(scenarios).join("|")}>`);
console.log(JSON.stringify(scenario()));
