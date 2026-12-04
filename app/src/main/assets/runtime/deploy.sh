command -v python >/dev/null || pkg install python
command -v git >/dev/null || pkg install git
read -rp 'Public GitHub repository (owner/name): ' repo
[[ "$repo" =~ ^[A-Za-z0-9_-]+/[A-Za-z0-9_-]+$ ]] || exit 1
read -rp 'Branch to deploy: ' branch
git check-ref-format --branch "$branch" >/dev/null
export repo branch
python -u - <<'PY'
import os, json, hmac, secrets, tempfile, subprocess, shutil
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
root = Path.home() / "hearth-deploy"
root.mkdir(mode=0o700, exist_ok=True)
repo, branch = os.environ["repo"], os.environ["branch"]
secret = secrets.token_hex(32)
class Hook(BaseHTTPRequestHandler):
    timeout = 15
    def do_POST(self):
        if self.path != "/deploy": return self.send_error(404)
        try: length = int(self.headers.get("Content-Length", "0"))
        except ValueError: return self.send_error(400)
        if not 0 < length <= 1048576: return self.send_error(413)
        body = self.rfile.read(length)
        signature = "sha256=" + hmac.digest(secret.encode(), body, "sha256").hex()
        if not hmac.compare_digest(signature, self.headers.get("X-Hub-Signature-256", "")): return self.send_error(403)
        try:
            event = json.loads(body)
            if self.headers.get("X-GitHub-Event") == "push" and not event.get("deleted") and event["ref"] == "refs/heads/"+branch and event["repository"]["full_name"].lower() == repo.lower():
                stage = Path(tempfile.mkdtemp(dir=root))
                try:
                    subprocess.run(["git","clone","--depth","1","--single-branch","--branch",branch,"https://github.com/"+repo+".git",str(stage)],check=True,timeout=120)
                    shutil.rmtree(stage/".git")
                    link = root / "next"
                    link.unlink(missing_ok=True)
                    link.symlink_to(stage)
                    current = root / "current"
                    previous = current.resolve() if current.is_symlink() else None
                    link.replace(current)
                    if previous and previous.parent == root: shutil.rmtree(previous)
                except Exception:
                    if not (root/"current").resolve() == stage: shutil.rmtree(stage, ignore_errors=True)
                    raise
        except (ValueError, KeyError): return self.send_error(400)
        except (OSError, subprocess.SubprocessError): return self.send_error(502)
        self.send_response(204)
        self.end_headers()
with HTTPServer(("127.0.0.1", 8091), Hook) as server:
    print("Forward your HTTPS webhook endpoint to http://127.0.0.1:8091/deploy")
    print("GitHub webhook secret for this session:",secret)
    print("Push events update ~/hearth-deploy/current")
    server.serve_forever()
PY
