"""Serves the repository to a browser, and keeps what a test page sends back.

    python tests/web/server.py out rows.txt [port]
"""

import sys
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
out, rows = Path(sys.argv[1]), Path(sys.argv[2])
port = int(sys.argv[3]) if len(sys.argv) > 3 else 8000


class Handler(SimpleHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/rows.txt":
            body = rows.read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "text/plain; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        else:
            super().do_GET()

    def do_POST(self):
        name = Path(self.path).name
        body = self.rfile.read(int(self.headers["Content-Length"]))
        out.mkdir(parents=True, exist_ok=True)
        (out / name).write_bytes(body)
        self.send_response(204)
        self.end_headers()
        print("saved", name, len(body), flush=True)

    def log_message(self, *_):
        pass


Handler.extensions_map[".woff2"] = "font/woff2"
ThreadingHTTPServer(("127.0.0.1", port), partial(Handler, directory=ROOT)).serve_forever()
