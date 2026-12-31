"""Opens a test page in a real browser and waits until it has finished.

    python tests/web/drive.py firefox linux-firefox "http://localhost:8000/tests/web/sheet.html" out

Uses the WebDriver that belongs to each browser, without any library.
"""

import base64
import json
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

DRIVERS = {
    "chrome": ("CHROMEWEBDRIVER", "chromedriver", {"goog:chromeOptions": {"args": ["--headless=new", "--window-size=1100,900"]}}),
    "edge": ("EDGEWEBDRIVER", "msedgedriver", {"browserName": "MicrosoftEdge", "ms:edgeOptions": {"args": ["--headless=new", "--window-size=1100,900"]}}),
    "firefox": ("GECKOWEBDRIVER", "geckodriver", {"moz:firefoxOptions": {"args": ["-headless", "--width=1100", "--height=900"]}}),
}
PORT = 9515


def call(method, path, body=None):
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(f"http://127.0.0.1:{PORT}{path}", data, {"Content-Type": "application/json"}, method=method)
    try:
        with urllib.request.urlopen(request, timeout=120) as answer:
            return json.load(answer)["value"]
    except urllib.error.HTTPError as error:
        raise SystemExit(f"{method} {path}: {error.read().decode()[:600]}")


def main():
    browser, name, address, out = sys.argv[1:5]
    folder, program, wanted = DRIVERS[browser]
    place = shutil.which(program, path=os.environ.get(folder)) or shutil.which(program)
    driver = subprocess.Popen([place, "--port", str(PORT)] if browser == "firefox" else [place, f"--port={PORT}"])
    try:
        for _ in range(60):
            try:
                call("GET", "/status")
                break
            except OSError:
                time.sleep(0.5)
        made = call("POST", "/session", {"capabilities": {"alwaysMatch": wanted}})
        session, about = f"/session/{made['sessionId']}", made["capabilities"]
        call("POST", f"{session}/url", {"url": f"{address}{'&' if '?' in address else '?'}name={name}"})
        state = ""
        for _ in range(120):
            state = call("POST", f"{session}/execute/sync", {"script": "return document.querySelector('#state')?.textContent ?? ''", "args": []})
            if re.match("Sent|Failed", state):
                break
            time.sleep(0.5)
        Path(out).mkdir(parents=True, exist_ok=True)
        (Path(out) / f"{name}-screen.png").write_bytes(base64.b64decode(call("GET", f"{session}/screenshot")))
        call("DELETE", session)
        print(name, "=", about.get("browserName"), about.get("browserVersion"), "|", state)
        if not state.startswith("Sent"):
            raise SystemExit(1)
    finally:
        driver.terminate()


if __name__ == "__main__":
    main()
