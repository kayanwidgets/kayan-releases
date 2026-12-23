import os, sys, urllib.request, xml.etree.ElementTree as ET
from concurrent.futures import ThreadPoolExecutor

REPO = "https://repo1.maven.org/maven2"
NS = "{http://maven.apache.org/POM/4.0.0}"

def fetch(url, dest):
    if os.path.exists(dest) and os.path.getsize(dest) > 0:
        return True
    try:
        with urllib.request.urlopen(url, timeout=60) as r, open(dest, "wb") as f:
            f.write(r.read())
        return True
    except Exception as e:
        print("MISS", url, e)
        return False

def coord(s):
    g, a, v = s.split(":")
    return g, a, v

def pom_path(g, a, v):
    return "%s/%s/%s/%s/%s-%s.pom" % (REPO, g.replace(".", "/"), a, v, a, v)

def jar_path(g, a, v):
    return "%s/%s/%s/%s/%s-%s.jar" % (REPO, g.replace(".", "/"), a, v, a, v)

seen = set()
order = []

def resolve(spec, depth=0):
    if spec in seen or depth > 4:
        return
    seen.add(spec)
    g, a, v = coord(spec)
    p = os.path.join("poms", "%s-%s.pom" % (a, v))
    if not fetch(pom_path(g, a, v), p):
        return
    j = os.path.join("jars", "%s-%s.jar" % (a, v))
    fetch(jar_path(g, a, v), j)
    order.append(j)
    try:
        root = ET.parse(p).getroot()
    except Exception:
        return
    deps = root.find(NS + "dependencies")
    if deps is None:
        return
    for d in deps.findall(NS + "dependency"):
        scope = d.findtext(NS + "scope", "compile")
        opt = d.findtext(NS + "optional", "false")
        if scope not in ("compile", "runtime") or opt == "true":
            continue
        dg = d.findtext(NS + "groupId")
        da = d.findtext(NS + "artifactId")
        dv = d.findtext(NS + "version")
        if not dv or "${" in dv:
            continue
        resolve("%s:%s:%s" % (dg, da, dv), depth + 1)

os.makedirs("poms", exist_ok=True)
os.makedirs("jars", exist_ok=True)
for spec in sys.argv[1:]:
    resolve(spec)
print("\n".join(order))
