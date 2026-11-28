#!/usr/bin/env python3
"""
Minimal HTTP/CONNECT proxy for the Android emulator.

Why: this host's emulator has broken slirp DNS (every hostname fails inside the guest, while the host
resolves fine), which makes OSRM routes and map tiles unreachable in the app. Pointing the emulator's
global proxy at this script sends CONNECT tunnels to the host, which does have working DNS — no TLS
interception, the app still verifies the real certificate.

Run: python3 tools/emu_proxy.py 8899      (then: adb shell settings put global http_proxy 10.0.2.2:8899)
Stop: adb shell settings put global http_proxy :0
"""
import json
import select
import socket
import sys
import threading
import urllib.request

BUFFER = 65536
DOH = "https://8.8.8.8/resolve?name={name}&type=A"


def resolve(host: str) -> str:
    """Resolve with the OS first, then fall back to DNS-over-HTTPS by IP.

    The host's own resolver flaps on this machine (getaddrinfo intermittently answers ENOTFOUND while
    dig works), and a flapping resolver makes every guest connection fail. Asking 8.8.8.8 by IP keeps
    the proxy independent of whatever the host's resolver is doing.
    """
    try:
        return socket.gethostbyname(host)
    except OSError:
        pass
    with urllib.request.urlopen(DOH.format(name=host), timeout=10) as response:
        data = json.load(response)
    for answer in data.get("Answer", []):
        if answer.get("type") == 1:
            return answer["data"]
    raise OSError(f"DoH found no A record for {host}")


def pump(a: socket.socket, b: socket.socket) -> None:
    sockets = [a, b]
    try:
        while True:
            readable, _, errored = select.select(sockets, [], sockets, 120)
            if errored or not readable:
                return
            for source in readable:
                other = b if source is a else a
                try:
                    data = source.recv(BUFFER)
                except OSError:
                    return
                if not data:
                    return
                other.sendall(data)
    finally:
        for s in sockets:
            try:
                s.close()
            except OSError:
                pass


def handle(client: socket.socket) -> None:
    try:
        client.settimeout(30)
        head = b""
        while b"\r\n\r\n" not in head and len(head) < 16384:
            chunk = client.recv(BUFFER)
            if not chunk:
                client.close()
                return
            head += chunk

        first, _, headers = head.partition(b"\r\n")
        # Bytes after the blank line belong to the tunnelled protocol (a TLS ClientHello can arrive in
        # the same read as the CONNECT). Forwarding `headers` instead — the old bug — injected
        # "Host: ..." into the TLS stream and every request failed with WRONG_VERSION_NUMBER.
        _, _, leftover = head.partition(b"\r\n\r\n")
        parts = first.split()
        if len(parts) < 3:
            client.close()
            return
        method, target, version = parts[0].decode(), parts[1].decode(), parts[2].decode()

        if method.upper() == "CONNECT":
            host, _, port = target.partition(":")
            address = resolve(host)
            print(f"CONNECT {host}:{port or 443} -> {address}", flush=True)
            upstream = socket.create_connection((address, int(port or 443)), timeout=30)
            client.sendall(b"HTTP/1.1 200 Connection Established\r\n\r\n")
            if leftover:
                upstream.sendall(leftover)
            pump(client, upstream)
            return

        # Plain HTTP: absolute URI in the request line -> origin form upstream.
        if not target.startswith("http://"):
            client.sendall(b"HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\n\r\n")
            client.close()
            return
        without_scheme = target[len("http://"):]
        hostport, _, path = without_scheme.partition("/")
        host, _, port = hostport.partition(":")
        upstream = socket.create_connection((resolve(host), int(port or 80)), timeout=30)
        rebuilt = f"{method} /{path} {version}\r\n".encode()
        upstream.sendall(rebuilt + headers + b"\r\n\r\n" + leftover)
        pump(client, upstream)
    except Exception as exc:  # a dev proxy must never die on one bad connection
        print("proxy error:", exc, flush=True)
        try:
            client.close()
        except OSError:
            pass


def main() -> int:
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8899
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    server.bind(("0.0.0.0", port))
    server.listen(64)
    print(f"emulator proxy listening on :{port}", flush=True)
    while True:
        client, _ = server.accept()
        threading.Thread(target=handle, args=(client,), daemon=True).start()


if __name__ == "__main__":
    raise SystemExit(main())