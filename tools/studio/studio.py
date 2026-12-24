"""Live view of the agents. Reads their logs, changes nothing, and answers only this computer."""
import json, os, pathlib, sys, time
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import threading
HERE = pathlib.Path(__file__).parent
if len(sys.argv) < 2: sys.exit("usage: studio.py SESSION_FOLDER [SINCE, e.g. 2026-12-24T11:15:00]\nThe folder is the Claude Code session's, beside its .jsonl file. Then open http://127.0.0.1:8765/")
SESSION = pathlib.Path(sys.argv[1]).resolve()
SINCE = datetime.fromisoformat(sys.argv[2]).timestamp() if len(sys.argv) > 2 else time.time() - 3 * 3600
LOCK = threading.Lock()

class Log:
    """Follows one log file, reading only what was added."""
    def __init__(self, path, tail=None):
        self.path, self.at, self.acts, self.count, self.first, self.last, self.state = path, 0, [], 0, None, None, "starting"
        if tail and path.stat().st_size > tail: self.at = path.stat().st_size - tail; self.skip = True
        else: self.skip = False
    def read(self):
        with open(self.path, "rb") as f:
            f.seek(self.at); data = f.read()
        end = data.rfind(b"\n") + 1; self.at += end
        for line in data[:end].splitlines():
            if self.skip: self.skip = False; continue
            try: d = json.loads(line)
            except ValueError: continue
            if not isinstance(d, dict): continue
            t = d.get("timestamp")
            try: t = datetime.fromisoformat(t.replace("Z", "+00:00")).timestamp() if t else None
            except (ValueError, AttributeError): t = None
            if d.get("isSidechain") and self.path.parent == SESSION.parent: continue
            if t and d.get("type") in ("assistant", "user", "api-request"): self.first = self.first or t; self.last = t
            c = (d.get("message") or {}).get("content") if isinstance(d.get("message"), dict) else None
            if d.get("type") == "api-request" and self.state != "done": self.state = "thinking"
            if d.get("type") == "user": self.state = "done" if self.state == "done" else "thinking"
            if d.get("type") != "assistant" or not isinstance(c, list): continue
            for x in c:
                if not isinstance(x, dict): continue
                if x.get("type") == "tool_use":
                    i = x.get("input") or {}; name = x.get("name", ""); self.count += 1
                    f = os.path.basename(str(i.get("file_path", "")))
                    what = i.get("description") or (f"{'Reads' if name == 'Read' else 'Writes'} {f}" if f else "Runs a command" if name == "Bash" else name)
                    self.state = "done" if name == "SubagentHandback" else "helper" if name in ("Agent", "Task") else "working"
                    self.acts = (self.acts + [{"t": t, "what": "Handed in the report" if self.state == "done" else ("Sent a helper: " if self.state == "helper" else "") + str(what)[:140]}])[-7:]
                elif x.get("type") == "text":
                    self.state = "resting" if d["message"].get("stop_reason") == "end_turn" else "thinking"
LOGS = {}
def follow(p, tail=None):
    if p not in LOGS: LOGS[p] = Log(p, tail)
    LOGS[p].read(); return LOGS[p]

def snapshot():
    plan = json.loads((HERE / "plan.json").read_text()); out = []
    def card(id, name, job, log, makes=""): return {"id": id, "name": name, "job": job, "makes": makes, "state": log.state, "first": log.first, "last": log.last, "count": log.count, "acts": log.acts[::-1]}
    m = follow(SESSION.with_suffix(".jsonl"), 6 << 20); main = card("main", "Main session", "Builds the game and directs the others", m); main["count"] = None; main["first"] = None
    if main["state"] == "resting": main["state"] = "you"
    out.append(main)
    for meta in sorted((SESSION / "subagents").glob("*.meta.json")):
        log = meta.with_name(meta.name.replace(".meta.json", ".jsonl"))
        if not log.exists() or log.stat().st_mtime < SINCE: continue
        id = log.stem.removeprefix("agent-"); info = plan["agents"].get(id, {})
        try: d = json.loads(meta.read_text())
        except ValueError: d = {}
        l = follow(log); 
        if l.state == "resting": l.state = "done"
        out.append(card(id, info.get("name") or d.get("description") or "Helper", info.get("job") or "Helper sent by another agent", l, info.get("makes", "")))
    names = {c["id"]: c["name"] for c in out}; finished = {c["id"] for c in out if c["state"] == "done"} | set(plan["done"]); queue = []
    for q in plan["queue"]:
        if q["title"] in plan["done"]: continue
        queue.append({"title": q["title"], "detail": q["detail"], "waits": [{"name": "your go" if a == "you" else names.get(a, a), "met": a in finished} for a in q["after"]]})
    return {"now": time.time(), "agents": out, "queue": queue}

class Web(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.headers.get("Host", "").split(":")[0] not in ("127.0.0.1", "localhost"): return self.send_error(403)
        try:
            if self.path == "/state":
                with LOCK: body, kind = json.dumps(snapshot()).encode(), "application/json"
            elif self.path == "/": body, kind = (HERE / "index.html").read_bytes(), "text/html; charset=utf-8"
            else: return self.send_error(404)
        except Exception as e: return self.send_error(500, type(e).__name__)
        self.send_response(200); self.send_header("Content-Type", kind); self.send_header("Cache-Control", "no-store"); self.end_headers(); self.wfile.write(body)
    def log_message(self, *a): pass
ThreadingHTTPServer(("127.0.0.1", 8765), Web).serve_forever()
