#!/usr/bin/env python3
"""Converteix informe.html en informe-prac1c.pdf amb Chrome headless."""

import base64
import os
import re
import subprocess

BASE = os.path.dirname(os.path.abspath(__file__))
CHROME = os.environ.get(
    "CHROME", r"C:\Program Files\Google\Chrome\Application\chrome.exe")

html = open(os.path.join(BASE, "informe.html"), encoding="utf-8").read()
imatges = 0


def incrusta(m):
    global imatges
    ruta = os.path.join(BASE, m.group(1))
    imatges += 1
    dades = base64.b64encode(open(ruta, "rb").read()).decode("ascii")
    return "src=\"data:image/png;base64,%s\"" % dades


html = re.sub(r'src="(captures/[^"]+)"', incrusta, html)
inline = os.path.join(BASE, "informe-inline.html")
open(inline, "w", encoding="utf-8").write(html)
print("captures incrustades:", imatges)

pdf = os.path.join(BASE, "informe-prac1c.pdf")
subprocess.run([
    CHROME,
    "--headless=new",
    "--disable-gpu",
    "--no-pdf-header-footer",
    "--virtual-time-budget=10000",
    "--print-to-pdf=" + pdf,
    "file:///" + inline.replace("\\", "/"),
], check=True)

print("PDF:", pdf, os.path.getsize(pdf), "bytes")
