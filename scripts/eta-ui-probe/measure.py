"""Measure one manual chat interaction without clearing phone stats or saving chat data."""

import argparse
import math
import re
import subprocess
import time


def shell(*args):
    return subprocess.check_output(["adb", "shell", *args], text=True, timeout=15)


def snapshot(package):
    stats = shell("dumpsys", "gfxinfo", package)
    memory = shell("dumpsys", "meminfo", package)
    start = re.search(r"^Stats since: (\d+)", stats, re.M)
    jank = re.search(r"^Janky frames: (\d+)", stats, re.M)
    hist = re.search(r"^HISTOGRAM: (.+)", stats, re.M)
    if not (start and jank and hist):
        raise SystemExit(f"No frame data for {package}. Open its chat on the phone first.")
    for label in ("Java Heap", "TOTAL PSS"):
        value = re.search(label + r":\s+(\d+)", memory)
        if value:
            print(f"{label}: {int(value[1]) / 1024:.1f} MiB")
    buckets = {int(ms): int(n) for ms, n in re.findall(r"(\d+)ms=(\d+)", hist[1])}
    return start[1], int(jank[1]), buckets


def percentile(counts, fraction):
    target = math.ceil(sum(counts.values()) * fraction)
    for ms, n in sorted(counts.items()):
        target -= n
        if target <= 0:
            return ms


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", choices=["ai.antidev", "ai.antigem", "ai.antigem.uiprobe", "io.github.mangi.eta"])
    parser.add_argument("--seconds", type=int, default=30)
    args = parser.parse_args()
    if args.seconds < 1:
        parser.error("Use a positive measurement interval")
    start, old_jank, before = snapshot(args.package)
    since = float(shell("date", "+%s.%N")) if args.package == "ai.antidev" else None
    print(f"Perform the test on {args.package} for {args.seconds} seconds now.", flush=True)
    time.sleep(args.seconds)
    end, jank, after = snapshot(args.package)
    if start != end or jank < old_jank or before.keys() != after.keys():
        raise SystemExit("Frame counters restarted. Repeat the run.")
    delta = {ms: after[ms] - n for ms, n in before.items()}
    total = sum(delta.values())
    if min(delta.values(), default=-1) < 0 or total == 0:
        raise SystemExit("No valid new frame sample. Keep the chat visible and scroll during the run.")
    print(f"{total} frames, {jank - old_jank} janky, histogram median {percentile(delta, .5)} ms, "
          f"p95 {percentile(delta, .95)} ms")
    if since is not None:
        # Print numeric fields only. CHAT_PERF also includes agent names, session IDs and URLs.
        for line in shell("logcat", "-d", "-v", "epoch", "-s", "CHAT_PERF").splitlines():
            if not re.match(r"^\s*\d+\.", line) or float(line.split()[0]) < since:
                continue
            metric = re.search(r"\+(\d+)ms (FIRST FRAME|rows built)\b", line)
            if metric or ("stream " in line and "emits=" in line):
                label = metric[0] if metric else "stream"
                fields = re.findall(r"(?:msgs|rows|parses|builds|emits|heap|build)=\d+(?:ms|MB)?", line)
                print(label, *fields)


if __name__ == "__main__":
    main()
