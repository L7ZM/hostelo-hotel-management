"""Loopback-only static server for the built Angular demo."""
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import os

os.chdir(Path(__file__).parent / "front/angular/dist/angular")


class DemoHandler(SimpleHTTPRequestHandler):
    def do_GET(self):
        path = Path(self.translate_path(self.path))
        if not path.is_file() and not path.suffix:
            self.path = "/index.html"
        super().do_GET()

    def list_directory(self, path):
        self.send_error(404)


ThreadingHTTPServer(("127.0.0.1", 4200), DemoHandler).serve_forever()
