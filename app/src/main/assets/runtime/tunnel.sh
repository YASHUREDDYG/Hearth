command -v cloudflared >/dev/null || pkg install cloudflared
command -v python >/dev/null || pkg install python
echo '1) Share the site selected in Hearth Settings (port 8088)'
echo '2) Share files from ~/hearth-public'
read -rp 'Choose the site [1]: ' source
if [ "${source:-1}" = 1 ]; then
  python -c "import socket; socket.create_connection(('127.0.0.1', 8088), timeout=3).close()" || { echo 'Choose a site folder in Hearth Settings first.'; exit 1; }
  echo 'Anyone with the tunnel address will be able to read the selected site.'
  read -rp 'Type publish to continue: ' choice
  test "$choice" = publish || exit 0
  read -rp 'Quick tunnel or configured Cloudflare hostname? [quick/named]: ' mode
  case "${mode:-quick}" in
    quick) exec cloudflared tunnel --url http://127.0.0.1:8088 ;;
    named)
      echo 'Set the public hostname service in Cloudflare to http://127.0.0.1:8088.'
      read -rsp 'Tunnel token: ' TUNNEL_TOKEN
      echo
      test -n "$TUNNEL_TOKEN" || exit 1
      export TUNNEL_TOKEN
      exec cloudflared tunnel run ;;
    *) echo 'Unknown tunnel type'; exit 1 ;;
  esac
fi
test "$source" = 2 || exit 1
mkdir -p ~/hearth-public
echo 'Files in ~/hearth-public will be publicly readable until you stop this session.'
read -rp 'Type publish to continue: ' choice
test "$choice" = publish || exit 0
python -u - <<'PY'
import functools, http.server, os, subprocess
from pathlib import Path
from threading import Thread
root = (Path.home() / "hearth-public").resolve()
class PublicFiles(http.server.SimpleHTTPRequestHandler):
    def translate_path(self, path):
        target = Path(super().translate_path(path)).resolve()
        return str(target if target.is_relative_to(root) else Path(os.devnull))
with http.server.ThreadingHTTPServer(("127.0.0.1", 0), functools.partial(PublicFiles, directory=str(root))) as server:
    Thread(target=server.serve_forever, daemon=True).start()
    subprocess.run(["cloudflared", "tunnel", "--url", "http://127.0.0.1:%s" % server.server_port], check=True)
PY
