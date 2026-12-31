#!/usr/bin/env python3
"""Run the disposable two-JVM Cluster Messaging example using JDK 21."""
import argparse
import os
from pathlib import Path
import queue
import secrets
import subprocess
import tempfile
import threading
import time

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / "target/tenio-examples-2.0.0-jar-with-dependencies.jar"
ENTRY = "com.tenio.examples.example19.ClusterMessagingExample"
PASSWORD_ENV = "TENIO_CLUSTER_STORE_PASSWORD"
PEERS = ("alpha", "beta")
WAIT_SECONDS = 12


def java_tools():
    """Find the JDK executables without changing system Java settings."""
    home = os.environ.get("JAVA_HOME")
    suffix = ".exe" if os.name == "nt" else ""
    return tuple(str(Path(home) / "bin" / (name + suffix)) if home else name
                 for name in ("java", "keytool"))


def setup():
    """Create new, short-lived, reciprocal credentials; never overwrite existing stores."""
    root = ROOT / "target"
    root.mkdir(exist_ok=True)
    work = Path(tempfile.mkdtemp(prefix="cluster-example-", dir=root))
    password = secrets.token_urlsafe(24)
    env = dict(os.environ, **{PASSWORD_ENV: password})
    _, keytool = java_tools()

    def run(*args):
        subprocess.run([keytool, *args, "-storepass:env", PASSWORD_ENV],
                       cwd=work, env=env, check=True, timeout=30, capture_output=True)

    for name in PEERS:
        run("-genkeypair", "-alias", name, "-keyalg", "EC", "-groupname", "secp256r1",
            "-dname", "CN=" + name, "-validity", "2", "-storetype", "PKCS12",
            "-keystore", name + ".p12")
        run("-exportcert", "-alias", name, "-keystore", name + ".p12",
            "-file", name + ".cer")
    for local, remote in (("alpha", "beta"), ("beta", "alpha")):
        run("-importcert", "-noprompt", "-alias", remote, "-file", remote + ".cer",
            "-keystore", local + ".p12")
    # Keep these disposable credentials beneath ignored target/, not in source control.
    secret = work / "password.txt"
    with secret.open("x", encoding="utf-8") as file:
        file.write(password)
    secret.chmod(0o600)
    return work


def launch(work, name, interactive=False):
    """Start one configured JVM using the matching reciprocal store."""
    java, _ = java_tools()
    password = (work / "password.txt").read_text(encoding="utf-8")
    env = dict(os.environ, **{PASSWORD_ENV: password})
    other = PEERS[1 - PEERS.index(name)]
    command = [java, "-Djava.awt.headless=true", "-cp", str(JAR), ENTRY,
               str(ROOT / f"configuration.example19.{name}.xml"), name, other]
    return subprocess.Popen(command, cwd=work, env=env, text=True, encoding="utf-8",
                            errors="replace", stdin=None if interactive else subprocess.PIPE,
                            stdout=None if interactive else subprocess.PIPE,
                            stderr=None if interactive else subprocess.STDOUT)


class Peer:
    """Bounded test driver consuming a single peer's output."""

    def __init__(self, work, name):
        self.name = name
        self.process = launch(work, name)
        self.lines = queue.Queue()
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for line in self.process.stdout:
            self.lines.put(line.rstrip())

    def send(self, command):
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def expect(self, marker):
        deadline = time.monotonic() + WAIT_SECONDS
        while time.monotonic() < deadline:
            try:
                line = self.lines.get(timeout=max(0.01, deadline - time.monotonic()))
            except queue.Empty:
                break
            if line.startswith(marker):
                print(f"{self.name}: {line}", flush=True)
                return
        raise RuntimeError(f"{self.name} did not produce: {marker}")

    def stop(self):
        if self.process.poll() is None:
            try:
                self.send("stop")
                self.process.wait(timeout=WAIT_SECONDS)
            except (OSError, subprocess.TimeoutExpired):
                self.process.kill()
                self.process.wait(timeout=WAIT_SECONDS)


def demo(work):
    """Prove both chat directions, snapshots, denial, deadline and offline failure."""
    peers = []
    try:
        alpha = Peer(work, "alpha")
        peers.append(alpha)
        alpha.expect("READY alpha")
        beta = Peer(work, "beta")
        peers.append(beta)
        beta.expect("READY beta")
        alpha.send("chat hello beta")
        beta.expect("CHAT alpha -> beta: hello beta")
        alpha.expect("RESULT chat/announce ACK beta")
        beta.send("chat hello alpha")
        alpha.expect("CHAT beta -> alpha: hello alpha")
        beta.expect("RESULT chat/announce ACK alpha")
        beta.send("presence Bob")
        beta.expect("PRESENCE beta:Bob")
        alpha.send("snapshots")
        alpha.expect("SNAPSHOT beta:Bob")
        alpha.expect("SNAPSHOT beta:Bob")
        alpha.expect("SNAPSHOTS_DONE")
        alpha.send("denied")
        alpha.expect("FAILED private/denied")
        alpha.send("timeout")
        alpha.expect("FAILED diagnostics/wait")
        beta.stop()
        alpha.send("chat beta unavailable")
        alpha.expect("FAILED chat/announce")
        alpha.send("stats")
        alpha.expect("STATS beta completed=")
        print("PASS: two-peer Cluster Messaging walkthrough", flush=True)
    finally:
        for peer in reversed(peers):
            peer.stop()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("setup", "alpha", "beta", "demo"))
    parser.add_argument("directory", nargs="?", type=Path)
    args = parser.parse_args()
    if args.action == "setup":
        print(setup())
        return
    if not JAR.is_file():
        parser.error("Build the executable examples package first: mvn clean package")
    if args.action == "demo":
        demo(setup())
    else:
        if args.directory is None:
            parser.error("Provide the directory printed by setup")
        work = args.directory.resolve()
        import sys
        sys.exit(launch(work, args.action, interactive=True).wait())


if __name__ == "__main__":
    main()
