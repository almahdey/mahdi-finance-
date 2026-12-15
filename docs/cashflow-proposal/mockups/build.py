"""Writes every mockup page to src/. Run: python3 build.py && node render.mjs"""
import importlib, os, sys
os.makedirs("src", exist_ok=True); os.makedirs("png", exist_ok=True)
mods = [m for m in sys.argv[1:]] or ["screens_home"]
for m in mods:
    for name, html in importlib.import_module(m).build().items():
        open(f"src/{name}.html", "w").write(html)
        print("wrote", name)
