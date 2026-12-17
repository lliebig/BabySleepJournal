#!/usr/bin/env python3
"""Tiny local server for the .tickets Kanban board.

Serves the static web GUI from this folder and a small JSON API that reads and
writes the Markdown files in the project's .tickets folder. Standard library
only, works with the python3 that ships with the Xcode command line tools.

    python3 tools/tickets-web/server.py            # http://localhost:8765
    python3 tools/tickets-web/server.py --port 9000 --dir path/to/.tickets
"""

import argparse
import json
import os
import re
import sys
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import unquote, urlparse

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_TICKETS = os.path.normpath(os.path.join(HERE, "..", "..", ".tickets"))
FILE_NAME = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._-]*\.md$")


class Handler(SimpleHTTPRequestHandler):
    tickets_dir = DEFAULT_TICKETS

    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=HERE, **kwargs)

    # --- API -------------------------------------------------------------

    def do_GET(self):
        path = urlparse(self.path).path
        if path == "/api/tickets":
            return self.list_tickets()
        if path.startswith("/api/"):
            return self.send_json(404, {"error": "not found"})
        return super().do_GET()

    def do_PUT(self):
        """Overwrite an existing ticket file: PUT /api/tickets/<file>."""
        name = self.file_from_path()
        if not name:
            return self.send_json(400, {"error": "bad file name"})
        target = os.path.join(self.tickets_dir, name)
        if not os.path.isfile(target):
            return self.send_json(404, {"error": "no such ticket"})
        content = self.read_body_content()
        if content is None:
            return self.send_json(400, {"error": "missing content"})
        self.write_file(target, content)
        return self.send_json(200, {"file": name})

    def do_POST(self):
        """Create a new ticket file: POST /api/tickets/<file>."""
        name = self.file_from_path()
        if not name:
            return self.send_json(400, {"error": "bad file name"})
        target = os.path.join(self.tickets_dir, name)
        if os.path.exists(target):
            return self.send_json(409, {"error": "file already exists"})
        content = self.read_body_content()
        if content is None:
            return self.send_json(400, {"error": "missing content"})
        os.makedirs(self.tickets_dir, exist_ok=True)
        self.write_file(target, content)
        return self.send_json(201, {"file": name})

    # --- helpers ---------------------------------------------------------

    def list_tickets(self):
        files = []
        if os.path.isdir(self.tickets_dir):
            for name in sorted(os.listdir(self.tickets_dir)):
                full = os.path.join(self.tickets_dir, name)
                if FILE_NAME.match(name) and os.path.isfile(full):
                    with open(full, encoding="utf-8") as f:
                        files.append({"file": name, "content": f.read()})
        project = os.path.basename(os.path.dirname(self.tickets_dir))
        self.send_json(200, {"dir": self.tickets_dir, "project": project, "files": files})

    def file_from_path(self):
        path = urlparse(self.path).path
        prefix = "/api/tickets/"
        if not path.startswith(prefix):
            return None
        name = unquote(path[len(prefix):])
        return name if FILE_NAME.match(name) else None

    def read_body_content(self):
        try:
            length = int(self.headers.get("Content-Length", 0))
            data = json.loads(self.rfile.read(length) or b"{}")
        except (ValueError, json.JSONDecodeError):
            return None
        content = data.get("content")
        return content if isinstance(content, str) else None

    @staticmethod
    def write_file(target, content):
        tmp = target + ".tmp"
        with open(tmp, "w", encoding="utf-8", newline="\n") as f:
            f.write(content)
        os.replace(tmp, target)

    def send_json(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def end_headers(self):
        # Always serve fresh static files while the GUI is being tweaked.
        if not self.path.startswith("/api/"):
            self.send_header("Cache-Control", "no-store")
        super().end_headers()

    def log_message(self, fmt, *args):
        if self.command != "GET" or "/api/" in self.path:
            sys.stderr.write("%s %s\n" % (self.command, self.path))


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--dir", default=DEFAULT_TICKETS, help="tickets folder")
    args = parser.parse_args()

    Handler.tickets_dir = os.path.abspath(args.dir)
    # Bind to localhost only: the API writes files.
    server = ThreadingHTTPServer(("127.0.0.1", args.port), Handler)
    print("Tickets: %s" % Handler.tickets_dir)
    print("Board:   http://localhost:%d" % args.port)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
