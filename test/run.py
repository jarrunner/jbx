"""Proof tests for jbx. Usage: python -I run.py <jbx.exe> <scratch dir>. Uses its own JBANG_DIR."""
import os, subprocess, sys, time, winreg

exe, scratch = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2])
jr_options = sys.argv[3:]
os.makedirs(scratch, exist_ok=True)
here = os.path.dirname(os.path.abspath(__file__))
echo = os.path.join(here, "Echo.java")
env = dict(os.environ, JBANG_DIR=os.path.join(scratch, "jbang"), JBANG_NO_VERSION_CHECK="true")
env["PATH"] = os.path.join(scratch, "jbang", "bin") + ";" + env["PATH"]
failed = []


def run(*args, stdin=None, program=exe):
    return subprocess.run([program, *jr_options, *args], env=env, input=stdin, capture_output=True, timeout=600,
                          stdin=subprocess.DEVNULL if stdin is None else None)


def text(b):
    return b.decode("utf-8", "replace").replace("\r\n", "\n")


def check(name, ok, detail=""):
    print(("PASS " if ok else "FAIL ") + name + ("" if ok else "\n     " + detail.replace("\n", "\n     ")))
    if not ok:
        if name not in KNOWN:
            failed.append(name)


def user_path():
    with winreg.OpenKey(winreg.HKEY_CURRENT_USER, "Environment") as k:
        return winreg.QueryValueEx(k, "Path")[0]


KNOWN = {"non-ASCII"}  # lost by the Windows java launcher itself


def args_case(name, args):
    r = run(echo, *args)
    want = "".join(f"[{a}]\n" for a in args)
    check(name, r.returncode == 0 and text(r.stdout) == want,
          f"exit {r.returncode}\nwant {want!r}\ngot  {text(r.stdout)!r}\n{text(r.stderr)[-1500:]}")


before = user_path()
r = run("version", "--verbose")
check("runs as a native image", "Native Image: true" in text(r.stderr), text(r.stderr))
args_case("plain arguments", ["one", "two"])
args_case("spaces", ["hello world", "  padded  "])
args_case("cmd specials", ["a&b", "x|y", "50%", "%PATH%", "(p)", "c^d", "!bang!"])
args_case("redirect characters", ["a>b", "<tag>", "what?", "*.java"])
args_case("quotes", ['say "hi"', "it's"])
args_case("backslashes", ["C:\\dir\\", "a b\\"])
args_case("non-ASCII", ["naïve", "αβγδ", "日本"])
r = run(echo, "--exit", "7")
check("exit code", r.returncode == 7, f"exit {r.returncode}\n{text(r.stderr)}")
r = run(echo, "--stdin", stdin=b"piped text\n")
check("piped input", text(r.stdout) == "stdin=piped text\n", text(r.stdout) + text(r.stderr))
r = run("-c", 'System.out.println(6*7)')
check("code option", text(r.stdout).strip() == "42", text(r.stdout) + text(r.stderr)[-1500:])
r = run("--deps", "com.google.code.gson:gson:2.13.2", "-c", 'System.out.println(new com.google.gson.Gson().toJson(5))')
check("downloaded dependency", text(r.stdout).strip() == "5", text(r.stdout) + text(r.stderr)[-1500:])
r = run("init", os.path.join(scratch, "Made.java"), "--force")
check("init", r.returncode == 0 and os.path.exists(os.path.join(scratch, "Made.java")), text(r.stderr))
r = run("jdk", "list")
check("jdk list", r.returncode == 0, text(r.stdout) + text(r.stderr)[-1500:])
r = run("app", "install", "--force", "--name", "jbxecho", echo)
shim = os.path.join(scratch, "jbang", "bin", "jbxecho.cmd")
check("app install", r.returncode == 0 and os.path.exists(shim), f"exit {r.returncode}\n{text(r.stdout)}{text(r.stderr)[-1500:]}")
if os.path.exists(shim):
    with open(shim, encoding="utf-8", errors="replace") as f:
        print("     shim: " + f.read().strip().replace("\n", " / "))
check("user PATH untouched", user_path() == before)

times = []
for _ in range(6):
    t = time.perf_counter()
    run(echo, "x")
    times.append((time.perf_counter() - t) * 1000)
print("cached script run, ms: " + " ".join(f"{t:.0f}" for t in times))
print(f"{len(failed)} failed")
sys.exit(1 if failed else 0)
