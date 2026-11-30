#!/usr/bin/env python3
"""Small stdio client for the FigCraft CLI (headless), plus lookup helpers.

The desktop app is normally started for the user without `--control PORT`, so headless is the path that
works: `file.open` reads the .figcraft file on disk, edits happen in-process, `file.save` writes it back.

    from fc import FC
    fc = FC().open("/path/design.figcraft")
    tree = fc.inspect(depth=4)
    fc.create("frame", parent=id, name="Card", props={...})
    fc.save()
"""
import json
import os
import subprocess
import time

CLI = os.environ.get("FC_CLI", os.path.expanduser("~/.local/bin/figcraft-cli"))


class FC:
    def __init__(self, cli=CLI, attach=None):
        """attach="7979" drives the OPEN app (the user watches); None runs headless on a file."""
        args = [cli, "mcp"] + (["--attach", str(attach)] if attach else [])
        self.p = subprocess.Popen(args, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                  stderr=subprocess.PIPE, text=True, bufsize=1)
        self.rid = 0
        self.path = None
        self._call("initialize", {"protocolVersion": "2025-06-18", "capabilities": {},
                                  "clientInfo": {"name": "hermes", "version": "1"}})
        self.p.stdin.write(json.dumps({"jsonrpc": "2.0", "method": "notifications/initialized",
                                       "params": {}}) + "\n")
        self.p.stdin.flush()

    # ---- transport
    def _call(self, method, params, timeout=120):
        self.rid += 1
        self.p.stdin.write(json.dumps({"jsonrpc": "2.0", "id": self.rid, "method": method,
                                       "params": params}) + "\n")
        self.p.stdin.flush()
        end = time.time() + timeout
        while time.time() < end:
            line = self.p.stdout.readline()
            if not line:
                raise RuntimeError("figcraft-cli berhenti (stderr: %s)" % self.p.stderr.read()[:400])
            line = line.strip()
            if not line:
                continue
            try:
                out = json.loads(line)
            except Exception:
                continue
            if out.get("id") == self.rid:
                return out
        raise TimeoutError(method)

    def tool(self, name, args=None, soft=False):
        r = self._call("tools/call", {"name": name, "arguments": args or {}})
        res = r.get("result", {})
        txt = "\n".join(c.get("text", "") for c in res.get("content", []) if c.get("type") == "text")
        if res.get("isError") and not soft:
            raise RuntimeError("%s %s -> %s" % (name, json.dumps(args)[:120], txt[:300]))
        try:
            return json.loads(txt) if txt else {"raw": res}
        except Exception:
            return {"text": txt[:500]}

    # ---- documents
    def open(self, path):
        self.path = path
        return self.tool("run_command", {"command": "file.open", "params": {"path": path}})

    def save(self):
        """Save to the path we opened.

        In attached mode `file.save` with no params answers "file.saveAs is not available right now: pass
        path" and nothing is written — the edits stay in the app's memory and the next audit reads the old
        file. Always pass the path.
        """
        r = self.tool("run_command", {"command": "file.save", "params": {"path": self.path}}, soft=True)
        if "error" in r:
            r = self.tool("run_command", {"command": "file.saveAs",
                                          "params": {"path": self.path}}, soft=True)
        return r

    def inspect(self, depth=4):
        return self.tool("inspect_document", {"depth": depth})

    def node(self, nid):
        return self.tool("get_node", {"id": nid})

    def export(self, ids, path, scale=2):
        return self.tool("run_command", {"command": "file.export",
                                         "params": {"ids": ids, "format": "png", "scale": scale,
                                                    "path": path}}, soft=True)

    # ---- editing
    def create(self, type_, parent=None, name=None, props=None, **kw):
        a = {"type": type_}
        if parent is not None:
            a["parent"] = parent
        if name:
            a["name"] = name
        if props:
            a["props"] = props
        a.update(kw)
        return self.tool("create_node", a)["id"]

    def set(self, ids, props):
        return self.tool("set_properties", {"ids": ids, "props": props}, soft=True)

    def delete(self, ids):
        """Delete layers. There is no delete TOOL — it is the menu command `edit.delete {ids}`; the
        earlier `delete_nodes` call failed softly and silently left every node in place."""
        return self.tool("run_command", {"command": "edit.delete", "params": {"ids": ids}}, soft=True)

    def command(self, command, **params):
        return self.tool("run_command", {"command": command, "params": params}, soft=True)

    def close(self):
        try:
            self.p.terminate()
            self.p.wait(timeout=5)
        except Exception:
            self.p.kill()


# ---- tree helpers
def walk(doc, page_filter=None):
    """{id: node} and {name: [id]} for the pages in a doc from inspect()."""
    nodes, by_name = {}, {}
    for page in doc.get("pages", []):
        if page_filter and page_filter not in (page.get("name") or ""):
            continue
        stack = list(page.get("children") or [])
        while stack:
            n = stack.pop()
            nodes[n["id"]] = n
            by_name.setdefault((n.get("name") or "").strip(), []).append(n["id"])
            stack.extend(n.get("children") or [])
    return nodes, by_name


def dump(node, depth=0, max_depth=6, out=None):
    """Print a readable tree with ids, sizes and text."""
    out = out if out is not None else []
    if depth > max_depth:
        return out
    label = node.get("name") or node.get("text") or ""
    text = (" «%s»" % node["text"]) if node.get("text") else ""
    out.append("%s%6d %-9s %-30s %4.0fx%-4.0f%s" % (
        "  " * depth, node["id"], (node.get("type") or "")[:9], label[:30],
        node.get("width") or 0, node.get("height") or 0, text[:40]))
    for kid in node.get("children") or []:
        dump(kid, depth + 1, max_depth, out)
    return out