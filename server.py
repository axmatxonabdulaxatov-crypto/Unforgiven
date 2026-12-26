"""Unforgiven namuna serveri. Ishga tushirish: python server.py  (faqat Python kerak)."""
import html, json, re, sqlite3
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

THRESHOLD = 3  # nechta alohida qurilma shikoyat qilsa, raqam ro'yxatga kiradi
DB = "toxta.db"

def db():
    con = sqlite3.connect(DB)
    con.execute("CREATE TABLE IF NOT EXISTS reports(number TEXT, device TEXT, UNIQUE(number, device))")
    return con

def normalize(raw):
    d = re.sub(r"\D", "", str(raw))
    if len(d) == 9:
        return "998" + d
    return d if 7 <= len(d) <= 15 else None

def add_report(number, device):
    n = normalize(number)
    if not n or not device:
        return False
    with db() as con:
        con.execute("INSERT OR IGNORE INTO reports VALUES(?,?)", (n, str(device)[:64]))
    return True

def stats():
    with db() as con:
        return con.execute("SELECT number, COUNT(*) FROM reports GROUP BY number ORDER BY 2 DESC").fetchall()

def blocked():
    return [n for n, c in stats() if c >= THRESHOLD]

class Handler(BaseHTTPRequestHandler):
    def send(self, code, body, kind="application/json"):
        data = body.encode()
        self.send_response(code)
        self.send_header("Content-Type", kind + "; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        if self.path == "/blocklist":
            return self.send(200, json.dumps(blocked()))
        if self.path != "/":
            return self.send(404, "{}")
        rows = "".join(
            f"<tr><td>+{html.escape(n)}</td><td>{c}</td><td>{'Bloklangan' if c >= THRESHOLD else 'Tekshirilmoqda'}</td></tr>"
            for n, c in stats())
        self.send(200, "<meta name=viewport content='width=device-width'><meta http-equiv=refresh content=3>"
                  "<h1>Unforgiven shikoyatlar paneli</h1><table border=1 cellpadding=8>"
                  f"<tr><th>Raqam</th><th>Shikoyat</th><th>Holat</th></tr>{rows}</table>", "text/html")

    def do_POST(self):
        if self.path != "/report":
            return self.send(404, "{}")
        try:
            size = int(self.headers.get("Content-Length", 0))
            if not 0 < size <= 1000:
                raise ValueError
            body = json.loads(self.rfile.read(size))
            ok = add_report(body["number"], body["device"])
        except (ValueError, KeyError, TypeError):
            ok = False
        self.send(200 if ok else 400, json.dumps({"ok": ok}))

if __name__ == "__main__":
    print("Panel: http://localhost:8000")
    ThreadingHTTPServer(("0.0.0.0", 8000), Handler).serve_forever()
