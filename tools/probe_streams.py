"""Checks every address in Stations.java: does audio arrive? Run by each build on GitHub;
the result is attached to the release."""
import re, requests

UA = {"User-Agent": "KosherMusic/1.0"}
src = open("app/src/main/java/org/koshermusic/Stations.java", encoding="utf-8").read()

def check(url, depth=0):
    try:
        r = requests.get(url, headers=UA, stream=True, timeout=15)
        data = b""
        for chunk in r.iter_content(4096):
            data += chunk
            if len(data) > 16384:
                break
        r.close()
        if r.status_code != 200:
            return f"HTTP {r.status_code}"
        if data.lstrip().startswith(b"#EXTM3U") and depth < 2:
            lines = [l for l in data.decode("utf-8", "replace").splitlines() if l and not l.startswith("#")]
            return check(requests.compat.urljoin(r.url, lines[-1]), depth + 1) if lines else "empty playlist"
        if "html" in (r.headers.get("content-type") or "").lower():
            return "a web page, not audio"
        return "ok" if len(data) > 8000 else f"only {len(data)} bytes"
    except Exception as e:
        return "error " + type(e).__name__

bad = 0
body = src[src.index("List<Station> ALL"):src.index("public static Station byId")]
for block in re.split(r"\b(?=(?:s|kcm)\(\")", body)[1:]:
    kind, sid, name = re.match(r'(\w+)\("(\w+)", "([^"]+)"', block).groups()
    urls = re.findall(r'"(https?://[^"]+)"', block)
    if kind == "kcm":
        urls = [f"https://live.kcm.fm/{sid}/hls.m3u8"]
    results = [(u, check(u)) for u in urls]
    works = any(r == "ok" for _, r in results)
    bad += not works
    print(("OK  " if works else "FAIL") + f" {name}")
    for u, r in results:
        print(f"      {r:20} {u}")
print(f"\n{bad} station(s) with no working address")
