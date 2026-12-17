#!/usr/bin/env python3
"""Tiny local server for the .tickets Kanban board.

Serves the static web GUI from this folder and a small JSON API that reads and
writes the Markdown files in the project's .tickets folder. Standard library
only, works with the python3 that ships with the Xcode command line tools.

    python3 tools/tickets-web/server.py            # http://localhost:8765
    python3 tools/tickets-web/server.py --port 9000 --dir path/to/.tickets \
        --config path/to/board.json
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
# Board settings (title, icon) live with the web GUI, not in the tickets
# folder, so they don't show up when someone reads through the tickets.
DEFAULT_CONFIG = os.path.join(HERE, "board.json")
ICON_TYPES = {
    ".png": "image/png", ".jpg": "image/jpeg", ".jpeg": "image/jpeg",
    ".gif": "image/gif", ".svg": "image/svg+xml", ".webp": "image/webp",
    ".ico": "image/x-icon",
}


class Handler(SimpleHTTPRequestHandler):
    tickets_dir = DEFAULT_TICKETS
    config_file = DEFAULT_CONFIG

    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=HERE, **kwargs)

    # --- API -------------------------------------------------------------

    def do_GET(self):
        path = urlparse(self.path).path
        if path == "/api/tickets":
            return self.list_tickets()
        if path == "/api/board":
            return self.send_json(200, self.board_info())
        if path == "/api/board/icon":
            return self.send_icon()
        if path.startswith("/api/"):
            return self.send_json(404, {"error": "not found"})
        return super().do_GET()

    def do_PUT(self):
        """Overwrite an existing ticket file: PUT /api/tickets/<file>."""
        if urlparse(self.path).path == "/api/board":
            return self.save_board()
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
        self.send_json(200, {
            "dir": self.tickets_dir,
            "project": self.project_name(),
            "board": self.board_info(),
            "files": files,
        })

    # --- board settings --------------------------------------------------

    def project_name(self):
        return os.path.basename(os.path.dirname(self.tickets_dir))

    def read_board(self):
        try:
            with open(self.config_file, encoding="utf-8") as f:
                data = json.load(f)
        except (OSError, ValueError):
            return {}
        return data if isinstance(data, dict) else {}

    def icon_path(self, icon):
        """Icon paths are absolute, ~/..., or relative to the project folder."""
        if not icon:
            return None
        path = os.path.expanduser(icon)
        if not os.path.isabs(path):
            path = os.path.join(os.path.dirname(self.tickets_dir), path)
        return os.path.normpath(path)

    def board_info(self):
        config = self.read_board()
        title = str(config.get("title") or "").strip()
        icon = str(config.get("icon") or "").strip()
        path = self.icon_path(icon)
        icon_ok = bool(path and os.path.isfile(path)
                       and os.path.splitext(path)[1].lower() in ICON_TYPES)
        return {
            "title": title or self.project_name(),
            "customTitle": title,
            "defaultTitle": self.project_name(),
            "icon": icon,
            # Changes when the file changes, so the browser refetches it.
            "iconUrl": "/api/board/icon?v=%d" % os.stat(path).st_mtime_ns if icon_ok else "",
            "iconError": "" if not icon or icon_ok else "Icon not found or not an image: %s" % path,
            "file": self.config_file,
        }

    def save_board(self):
        """PUT /api/board {"title": ..., "icon": ...}. Empty values reset to the default."""
        try:
            length = int(self.headers.get("Content-Length", 0))
            data = json.loads(self.rfile.read(length) or b"{}")
        except (ValueError, json.JSONDecodeError):
            return self.send_json(400, {"error": "bad JSON"})
        if not isinstance(data, dict):
            return self.send_json(400, {"error": "bad JSON"})
        config = self.read_board()
        for key in ("title", "icon"):
            if key in data:
                value = str(data[key] or "").strip()
                if value and not (key == "title" and value == self.project_name()):
                    config[key] = value
                else:
                    config.pop(key, None)
        self.write_file(self.config_file,
                        json.dumps(config, indent=2, ensure_ascii=False) + "\n")
        return self.send_json(200, self.board_info())

    def send_icon(self):
        path = self.icon_path(str(self.read_board().get("icon") or "").strip())
        kind = ICON_TYPES.get(os.path.splitext(path or "")[1].lower())
        if not kind or not os.path.isfile(path):
            return self.send_json(404, {"error": "no icon"})
        with open(path, "rb") as f:
            body = f.read()
        self.send_response(200)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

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
    parser.add_argument("--config", default=DEFAULT_CONFIG, help="board settings file")
    args = parser.parse_args()

    Handler.tickets_dir = os.path.abspath(args.dir)
    Handler.config_file = os.path.abspath(args.config)
    # Bind to localhost only: the API writes files.
    server = ThreadingHTTPServer(("127.0.0.1", args.port), Handler)
    print("Tickets: %s" % Handler.tickets_dir)
    print("Config:  %s" % Handler.config_file)
    print("Board:   http://localhost:%d" % args.port)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
