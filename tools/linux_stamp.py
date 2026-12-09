"""Stopgap until jr-maven-plugin builds Linux binaries (jarrunner/jr, branch linux-apps).

stamp:   linux_stamp.py stamp <jr binary> <jrc.json> <out> [jar path]    append the config to a Linux jr
release: linux_stamp.py release <release dir> <jrc.json> <jr dir>        add both Linux binaries to a release folder
"""
import hashlib, json, os, struct, sys


def stamp(binary, config, out, jar=None):
    cfg = json.load(open(config, encoding="utf-8"))
    cfg.pop("native", None)
    if jar:
        cfg["jar"] = {"sources": [{"path": os.path.abspath(jar)}]}
    text = json.dumps(cfg, separators=(",", ":")).encode()
    with open(out, "wb") as f:
        f.write(open(binary, "rb").read() + text + struct.pack("<I", len(text)) + b"JRCTAIL1")
    os.chmod(out, 0o755)


def sha256(path):
    return hashlib.sha256(open(path, "rb").read()).hexdigest()


def release(folder, config, jr_dir):
    update_file = os.path.join(folder, "jbx.update.json")
    update = json.load(open(update_file, encoding="utf-8"))
    entry = update["releases"][0]
    base = entry["exe"]["windows-x86_64"]["urls"][0].rsplit("/", 1)[0]
    for arch in ("x86_64", "aarch64"):
        name = f"jbx-linux-{arch}"
        stamp(os.path.join(jr_dir, f"jr-linux-{arch}"), config, os.path.join(folder, name))
        entry["exe"][f"linux-{arch}"] = {"sha256": sha256(os.path.join(folder, name)), "urls": [f"{base}/{name}"]}
    with open(update_file, "w", encoding="utf-8", newline="\n") as f:
        json.dump(update, f, indent=2)
    names = sorted(n for n in os.listdir(folder) if n != "SHA256SUMS")
    with open(os.path.join(folder, "SHA256SUMS"), "w", newline="\n") as f:
        f.writelines(f"{sha256(os.path.join(folder, n))}  {n}\n" for n in names)


if __name__ == "__main__":
    {"stamp": stamp, "release": release}[sys.argv[1]](*sys.argv[2:])
