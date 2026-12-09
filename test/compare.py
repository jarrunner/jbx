"""The same cached script through jbx, the official jbang.cmd (jar and native) and plain java.
Usage: python -I -X utf8 compare.py <jbx.exe> <official bin dir> <scratch dir>"""
import os, statistics, subprocess, sys, time

exe, official, scratch = (os.path.abspath(a) for a in sys.argv[1:4])
echo = os.path.join(os.path.dirname(os.path.abspath(__file__)), "Echo.java")
env = dict(os.environ, JBANG_DIR=os.path.join(scratch, "jbang"), JBANG_NO_VERSION_CHECK="true")
cmd = os.path.join(official, "jbang.cmd")
command = subprocess.run([os.path.join(official, "jbang.bin-windows-x64.exe"), echo],
                         env=dict(env, JBANG_RUNTIME_SHELL="cmd"), capture_output=True).stdout.decode().split()
java = command[:command.index("Echo") + 1]
ways = {
    "jbx": ([exe, echo], env),
    "jbang.cmd (jar)": ([cmd, echo], dict(env, JBANG_USE_NATIVE="false")),
    "jbang.cmd (native)": ([cmd, echo], dict(env, JBANG_USE_NATIVE="true")),
    "plain java": (java, env),
}
for name, (argv, e) in ways.items():
    out = subprocess.run([*argv, "αβγδ"], env=e, capture_output=True, stdin=subprocess.DEVNULL)
    times = []
    for _ in range(12):
        t = time.perf_counter()
        subprocess.run([*argv, "x"], env=e, capture_output=True, stdin=subprocess.DEVNULL, check=True)
        times.append((time.perf_counter() - t) * 1000)
    print(f"{name:20} median {statistics.median(times):4.0f} ms   non-ASCII arrives as {out.stdout.decode('utf-8', 'replace').strip()}")
