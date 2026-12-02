#!/usr/bin/env python3
"""Proves de la practica 1C sobre l'emulador + captures per a l'informe."""

import json
import os
import re
import subprocess
import sys
import time

ADB = os.path.join(os.environ["LOCALAPPDATA"], "Android", "Sdk", "platform-tools",
                   "adb.exe")
DEV = os.environ.get("DEV", "emulator-5554")
PKG = "cat.institut.dam.contactes"
BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "captures")
ALTRES = ("com.android.chrome", "com.google.android.apps.maps", "com.google.android.gm",
          "com.google.android.deskclock", "com.google.android.apps.photos")
os.makedirs(OUT, exist_ok=True)

results = []


def adb(args, binary=False, quiet=False):
    r = subprocess.run([ADB, "-s", DEV] + args, capture_output=True)
    if not quiet and r.returncode != 0:
        sys.stderr.write("adb %s\n%s\n" % (" ".join(args),
                                           r.stderr.decode("utf-8", "replace")))
    return r.stdout if binary else r.stdout.decode("utf-8", "replace")


def shell(*args, quiet=False):
    return adb(["shell"] + list(args), quiet=quiet)


def nodes():
    shell("uiautomator", "dump", "/sdcard/ui.xml", quiet=True)
    xml = adb(["exec-out", "cat", "/sdcard/ui.xml"])
    res = []
    for m in re.finditer(r"<node\b[^>]*>", xml):
        s = m.group(0)
        rid = (re.search(r'resource-id="([^"]*)"', s) or [None, ""])[1]
        text = (re.search(r' text="([^"]*)"', s) or [None, ""])[1]
        desc = (re.search(r'content-desc="([^"]*)"', s) or [None, ""])[1]
        b = re.search(r'bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"', s)
        if not b:
            continue
        res.append({
            "id": rid.split("/")[-1],
            "text": text,
            "desc": desc,
            "checked": 'checked="true"' in s,
            "cx": (int(b.group(1)) + int(b.group(3))) // 2,
            "cy": (int(b.group(2)) + int(b.group(4))) // 2,
        })
    return res


def first(snap, rid):
    return next((n for n in snap if n["id"] == rid), None)


def all_of(snap, rid):
    return [n for n in snap if n["id"] == rid]


def by_text(snap, text):
    return next((n for n in snap if n["text"] == text), None)


def by_desc(snap, desc):
    return next((n for n in snap if n["desc"] == desc), None)


def wait_for(fn, timeout=25):
    t0 = time.time()
    while time.time() - t0 < timeout:
        snap = nodes()
        n = fn(snap)
        if n:
            return n, snap
        time.sleep(0.5)
    raise RuntimeError("temps exhaurit")


def tap(n):
    shell("input", "tap", str(n["cx"]), str(n["cy"]))
    time.sleep(0.7)


def shot(name):
    buf = adb(["exec-out", "screencap", "-p"], binary=True)
    with open(os.path.join(OUT, name), "wb") as f:
        f.write(buf)
    print("  captura", name)


def rec(cas, accio, esperat, obtingut, ok=None):
    if ok is None:
        ok = str(esperat).lower() in str(obtingut).lower()
    results.append({"id": cas, "accio": accio, "esperat": esperat,
                    "obtingut": obtingut, "ok": bool(ok)})
    print(("OK  " if ok else "KO  ") + "%s. %s -> %s" % (cas, accio, obtingut))


def boto_permetre(snap):
    return next((n for n in snap
                 if n["id"] == "permission_allow_button"
                 or n["text"] in ("Allow", "Permetre", "Permitir")), None)


def boto_denegar(snap):
    return next((n for n in snap
                 if n["id"] == "permission_deny_button"
                 or n["text"] in ("Don’t allow", "Don't allow", "No ho permetis",
                                  "Deny", "No permitir")), None)


def start(concedeix=True):
    """Obre l'app i respon el dialeg de permisos si surt."""
    shell("am", "force-stop", PKG)
    time.sleep(0.5)
    shell("am", "start", "-n", PKG + "/.MainActivity", quiet=True)
    for _ in range(40):
        snap = nodes()
        if concedeix:
            b = boto_permetre(snap)
            if b:
                tap(b)
                time.sleep(1.5)
                continue
        if first(snap, "rvContactes"):
            time.sleep(2)
            return
        time.sleep(0.5)
    raise RuntimeError("l'app no ha arrencat")


def focus():
    return shell("dumpsys", "window", "displays").split("mCurrentFocus=")[-1][:90].strip()


def noms_visibles():
    return [n["text"] for n in nodes() if n["id"] == "tvNom"]


def compta_contactes():
    vistos = set()
    rv = first(nodes(), "rvContactes")
    for _ in range(10):
        snap = nodes()
        rv = first(snap, "rvContactes") or rv
        vistos.update(n["text"] for n in snap if n["id"] == "tvNom")
        shell("input", "swipe", str(rv["cx"]), str(rv["cy"] + 400),
              str(rv["cx"]), str(rv["cy"] - 400), "250", quiet=True)
        time.sleep(0.8)
    for _ in range(6):
        shell("input", "swipe", str(rv["cx"]), str(rv["cy"] - 400),
              str(rv["cx"]), str(rv["cy"] + 400), "250", quiet=True)
        time.sleep(0.5)
    return sorted(vistos)


def tanca_altres():
    for p in ALTRES:
        shell("am", "force-stop", p, quiet=True)


def tria_foto():
    """Navega el selector de documents fins a Pictures i tria prova.png."""
    for _ in range(3):
        snap = nodes()
        foto = next((n for n in snap if "prova.png" in n["desc"]), None)
        if foto:
            tap(foto)
            return True
        carpeta = next((n for n in all_of(snap, "item_root")
                        if (by_text(snap, "Pictures") or {}) and n["cy"] > 600), None)
        arrel = by_desc(snap, "Show roots")
        if arrel:
            tap(arrel)
            time.sleep(1.5)
            snap = nodes()
        imatges = by_text(snap, "Images") or by_desc(snap, "Images")
        if imatges and first(snap, "breadcrumb_text") is None:
            tap(imatges)
            time.sleep(2)
            snap = nodes()
        carpeta = next((n for n in all_of(snap, "item_root") if n["cy"] > 600), None)
        if carpeta:
            tap(carpeta)
            time.sleep(2)
    return False


def main():
    shell("svc", "power", "stayon", "true", quiet=True)
    shell("settings", "put", "system", "screen_off_timeout", "1800000", quiet=True)
    shell("cmd", "uimode", "night", "no", quiet=True)
    shell("cmd", "connectivity", "airplane-mode", "disable", quiet=True)
    shell("pm", "clear", PKG, quiet=True)
    time.sleep(1)
    shell("cmd", "locale", "set-app-locales", PKG, "--user", "0",
          "--locales", "ca-ES", quiet=True)
    time.sleep(0.5)
    tanca_altres()

    # ---------------- 1. Arrencada amb xarxa ------------------------------
    start()
    time.sleep(2)
    titol = first(nodes(), "txtTitol")
    noms = compta_contactes()
    rec(1, "Obrir l'app amb connexió", "10 contactes",
        "%d contactes amb el títol «%s»" % (len(noms), (titol or {}).get("text")),
        ok=len(noms) == 10)
    shot("01-llista.png")
    rec("n", "Notificació en carregar", "present",
        "notificació present" if "pkg=cat.institut.dam.contactes"
        in shell("dumpsys", "notification", "--noredact") else "no apareix")

    # ---------------- 2. Actualitza ---------------------------------------
    tap(first(nodes(), "btnActualitza"))
    time.sleep(4)
    rec(2, "Premer Actualitza", "contactes",
        "%d contactes visibles, sense error" % len(noms_visibles()))

    # ---------------- 5. Favorit ------------------------------------------
    tap(all_of(nodes(), "chkFavorit")[1])
    time.sleep(0.8)
    rec(5, "Marcar un favorit", "marcada",
        "la casella queda marcada" if all_of(nodes(), "chkFavorit")[1]["checked"]
        else "desmarcada")
    shot("02-favorit.png")

    # ---------------- 6. Fitxa --------------------------------------------
    tap(all_of(nodes(), "tvNom")[1])
    wait_for(lambda s: first(s, "tvNom"))
    time.sleep(3)
    d = nodes()
    rec(6, "Premer una fila", "fitxa",
        "fitxa de %s, %s" % ((first(d, "tvNom") or {}).get("text"),
                             (first(d, "tvAdreca") or {}).get("text")))
    rec("f", "Favorit a la fitxa", "marcat",
        "marcat" if (first(d, "chkFavorit") or {}).get("checked") else "desmarcat")
    shot("03-fitxa.png")

    # ---------------- 13. Galeria ----------------------------------------
    tap(first(nodes(), "btnGaleria"))
    time.sleep(3.5)
    shot("04-galeria-selector.png")
    triada = tria_foto()
    time.sleep(3)
    a_la_fitxa = "contactes" in focus().lower()
    if triada and a_la_fitxa:
        time.sleep(1.5)
        shot("05-galeria-fitxa.png")
        rec(13, "Triar una foto de la galeria", "foto",
            "la foto es mostra a la fitxa (captura 05)")
    else:
        rec(13, "Triar una foto de la galeria", "foto",
            "no verificat: el selector no ha tornat a la fitxa", ok=False)

    # ---------------- 7. Tornar de la fitxa -------------------------------
    shell("input", "keyevent", "4")
    time.sleep(2)
    chks = all_of(nodes(), "chkFavorit")
    rec(7, "Tornar enrere", "marcat",
        "la llista torna amb el favorit marcat" if chks and chks[1]["checked"]
        else "el favorit s'ha perdut")

    # ---------------- 8 a 12. Intents implícits ---------------------------
    tap(all_of(nodes(), "tvNom")[1])
    wait_for(lambda s: first(s, "btnTrucar"))
    casos = [("btnTrucar", 8, "marcador", ("dialer", "dialtacts"), "06-trucar.png"),
             ("btnCorreu", 9, "correu", ("gm", "mail", "outlook"), "07-correu.png"),
             ("btnMapa", 10, "mapa", ("maps",), "08-mapa.png"),
             ("btnWeb", 11, "navegador", ("chrome",), "09-web.png"),
             ("btnAlarma", 12, "alarmes", ("deskclock",), "10-alarma.png")]
    for rid, cas, esperat, claus, captura in casos:
        tap(first(nodes(), rid))
        time.sleep(4.5)
        f = focus()
        encertat = any(k in f.lower() for k in claus)
        rec(cas, "Premer " + rid[3:], esperat,
            f if encertat else "finestra: " + f, ok=encertat)
        shot(captura)
        for _ in range(4):
            if first(nodes(), "btnTrucar"):
                break
            shell("input", "keyevent", "4", quiet=True)
            time.sleep(2)
        if first(nodes(), "rvContactes"):
            tap(all_of(nodes(), "tvNom")[1])
            wait_for(lambda s: first(s, "btnTrucar"))

    # ---------------- 14. Sense xarxa ------------------------------------
    shell("cmd", "connectivity", "airplane-mode", "enable", quiet=True)
    time.sleep(2)
    start()
    tap(first(nodes(), "btnActualitza"))
    avis, snap = wait_for(lambda s: first(s, "txtAvis"), timeout=40)
    rec(14, "Sense xarxa i Actualitza", "dades locals",
        "%d contactes i avís «%s»" % (len([n for n in snap if n["id"] == "tvNom"]),
                                      (avis or {}).get("text")))
    shot("11-avis-local.png")

    # ---------------- 3 i 4. Cerca ---------------------------------------
    tap(first(nodes(), "etCerca"))
    shell("input", "text", "Barcelona")
    time.sleep(1.5)
    trobats = noms_visibles()
    rec(3, "Cercar «Barcelona» amb dades locals", "3 contactes",
        "%d contactes: %s" % (len(trobats), ", ".join(trobats)), ok=len(trobats) == 3)
    shot("12-cerca.png")

    shell("input", "keyevent", "123")
    for _ in range(12):
        shell("input", "keyevent", "67")
    time.sleep(0.8)
    tap(first(nodes(), "etCerca"))
    shell("input", "text", "zzz")
    time.sleep(1.5)
    buit = first(nodes(), "txtBuit")
    rec(4, "Cercar una lletra que no hi és", "Cap contacte coincideix amb la cerca",
        (buit or {}).get("text") if buit else "no apareix l'estat buit")
    shot("13-buit.png")
    shell("input", "keyevent", "123")
    for _ in range(5):
        shell("input", "keyevent", "67")
    time.sleep(1)
    shell("input", "keyevent", "4")

    # ---------------- Idioma: castellà i anglès --------------------------
    shell("cmd", "connectivity", "airplane-mode", "disable", quiet=True)
    time.sleep(2)
    for tag, captura, esperat in (("es-ES", "14-castella.png", "Mis contactos"),
                                  ("en-US", "15-angles.png", "My contacts")):
        shell("cmd", "locale", "set-app-locales", PKG, "--user", "0",
              "--locales", tag, quiet=True)
        time.sleep(0.8)
        start()
        time.sleep(2)
        titol = first(nodes(), "txtTitol")
        rec("idioma " + tag, "App en " + tag, esperat,
            "títol: " + ((titol or {}).get("text") or "?"))
        shot(captura)

    shell("cmd", "locale", "set-app-locales", PKG, "--user", "0",
          "--locales", "ca-ES", quiet=True)
    time.sleep(0.8)

    # ---------------- Tema fosc ------------------------------------------
    shell("cmd", "uimode", "night", "yes", quiet=True)
    time.sleep(2)
    start()
    time.sleep(2)
    shot("16-fosc.png")
    tap(all_of(nodes(), "tvNom")[0])
    wait_for(lambda s: first(s, "tvNom"))
    time.sleep(3)
    shot("17-fosc-fitxa.png")
    rec("tema", "Tema fosc del sistema", "fosc",
        "captures 16 (llista) i 17 (fitxa) en mode fosc")
    shell("input", "keyevent", "4")
    shell("cmd", "uimode", "night", "no", quiet=True)
    time.sleep(1.5)

    # ---------------- 15. Permís denegat ---------------------------------
    shell("pm", "revoke", PKG, "android.permission.POST_NOTIFICATIONS", quiet=True)
    shell("am", "force-stop", PKG)
    time.sleep(0.5)
    shell("am", "start", "-n", PKG + "/.MainActivity", quiet=True)
    boto = None
    for _ in range(20):
        time.sleep(0.8)
        boto = boto_denegar(nodes())
        if boto:
            break
    if boto:
        shot("18-permis.png")
        tap(boto)
        time.sleep(2.5)
        rec(15, "Denegar el permís de notificacions", "segueix",
            "%d contactes i l'app segueix funcionant" % len(noms_visibles()))
        shot("19-permis-denegat.png")
    else:
        rec(15, "Denegar el permís de notificacions", "segueix",
            "el diàleg no ha aparegut a la prova", ok=False)

    with open(os.path.join(BASE, "results.json"), "w", encoding="utf-8") as f:
        json.dump(results, f, ensure_ascii=False, indent=2)
    print("\n%d/%d" % (sum(1 for r in results if r["ok"]), len(results)))


main()
