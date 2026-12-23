#!/usr/bin/env python3
"""Standalone OctoClient control service.

Runs without Minecraft. Serves the same phone API and web UI as the mod,
writes the launcher loadout into the Minecraft profile config folders, starts
the Cloudflare tunnel, answers WLAN discovery and publishes selected cosmetics
for any IGN to the public OctoClient cosmetics API.
"""

from __future__ import annotations

import collections
import gzip
import hashlib
import io
import json
import os
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import zipfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

VERSION = "2.3"
USER_AGENT = "OctoClient/2.3"
PORT = 8765
DISCOVERY_PORT = 8766
NTFY_TOPIC = "octoclient-remote-9f2c7ab41d6e4c83"
DEFAULT_API_URL = "https://octoclient-api.octofiles.workers.dev"
JAR_URL_PATTERN = re.compile(r"https://[a-z0-9-]+(?:\.[a-z0-9-]+)*\.(?:trycloudflare\.com|loca\.lt)")
IGN_RE = re.compile(r"^[A-Za-z0-9_]{3,16}$")

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parent
JAR = PROJECT.parent / "octoclient-26.2-built-safe-cosmetics.jar"
PROFILES_DIR = Path("/home/doctofrog/.var/app/com.modrinth.ModrinthApp/data/ModrinthApp/profiles")
PROFILE_NAMES = ["Fabric 26.2 (5)", "Fabric 26.2 (6)"]
CONFIG_DIRS = [PROFILES_DIR / name / "config" for name in PROFILE_NAMES]
PRIMARY_CONFIG = CONFIG_DIRS[0]

RESOURCE_ROOT = "assets/octoclient/mobile/"
STATIC_FILES = {
    "/": "index.html",
    "/index.html": "index.html",
    "/app.css": "app.css",
    "/app.js": "app.js",
    "/manifest.webmanifest": "manifest.webmanifest",
    "/sw.js": "sw.js",
    "/logo.png": "logo.png",
    "/logo-256.png": "logo-256.png",
    "/icon-192.png": "icon-192.png",
    "/icon-512.png": "icon-512.png",
    "/icon-180.png": "icon-180.png",
    "/icon-maskable-512.png": "icon-maskable-512.png",
}
GROUP_ORDER = [
    "CAPE", "BANDANA", "WINGS", "HAT", "ACCESSORY", "AURA", "HALO", "COLORED_NAME", "NAME_TEXT",
    "SHIELD", "SPRAY", "PET", "PLAYER_PET", "MASK", "EYES", "MOUTH", "NOSE", "EARS", "NECK",
    "TAIL", "BACK", "BOOTS", "BELT", "BOW", "SWORD", "PROJECTILE", "ARM_BAND",
    "BLC_NAMETAG_ICON", "INSIDER_NAMETAG_ICON", "INSIDER_NAMETAG_BORDER",
]
GROUP_LABELS = {
    "CAPE": "Capes",
    "BANDANA": "Bandanas",
    "WINGS": "Wings",
    "HAT": "Hüte",
    "ACCESSORY": "Accessoires",
    "AURA": "Auren",
    "HALO": "Halo",
    "COLORED_NAME": "Namensfarbe",
    "NAME_TEXT": "Name Text",
    "SHIELD": "Schilde",
    "SPRAY": "Sprays",
    "PET": "Pets",
    "PLAYER_PET": "Spieler-Pets",
    "MASK": "Masken",
    "EYES": "Augen",
    "MOUTH": "Mund",
    "NOSE": "Nasen",
    "EARS": "Ohren",
    "NECK": "Hals",
    "TAIL": "Schwänze",
    "BACK": "Rücken",
    "BOOTS": "Schuhe",
    "BELT": "Gürtel",
    "BOW": "Bögen",
    "SWORD": "Schwerter",
    "PROJECTILE": "Projektile",
    "ARM_BAND": "Armbänder",
    "BLC_NAMETAG_ICON": "Nametag-Icons",
    "INSIDER_NAMETAG_ICON": "Insider-Icons",
    "INSIDER_NAMETAG_BORDER": "Insider-Rahmen",
}
SHORT_CODES = "AB=ARM_BAND,AU=AURA,BK=BACK,BN=BANDANA,BL=BELT,BC=BLC_NAMETAG_ICON,BT=BOOTS,BW=BOW,CP=CAPE,EA=EARS,EY=EYES,HT=HAT,IB=INSIDER_NAMETAG_BORDER,II=INSIDER_NAMETAG_ICON,MK=MASK,MO=MOUTH,NK=NECK,NS=NOSE,PT=PET,PP=PLAYER_PET,PJ=PROJECTILE,SH=SHIELD,SP=SPRAY,SD=SWORD,TL=TAIL,WG=WINGS"
TYPE_TO_CODE = {}
CODE_TO_TYPE = {}
for _pair in SHORT_CODES.split(","):
    if "=" in _pair:
        _code, _type = _pair.split("=", 1)
        TYPE_TO_CODE[_type] = _code
        CODE_TO_TYPE[_code] = _type

LOCK = threading.Lock()
STATE = {
    "ign": "",
    "selection": [],
    "restart_required": False,
}
PUBLIC_URL = ""
ACCESS_KEY = ""
TUNNEL_PROCESS = None
JAR_CACHE: dict[str, bytes] = {}
CATALOG: list[dict] = []
CATALOG_BY_KEY: dict[str, dict] = {}
LAST_SHARED_UUID = ""
CATALOG_REV = ""
OWNED: set[str] = set()
BASE_LOADOUT = ""
OWNED_NAME = ""
OWNED_IGN = ""
LOGS: collections.deque = collections.deque(maxlen=160)
UUID_CACHE: dict[str, tuple[str, str]] = {}
KNOWN_NAMES: dict[str, str] = {}
API_PLAYERS: list[dict] = []
API_STATUS = {"ok": None, "entries": 0, "lastAt": 0, "error": ""}


def log(message: str) -> None:
    LOGS.append({"t": int(time.time() * 1000), "msg": message})
    print(f"[OctoClient-Control] {message}", flush=True)


def read_jar_entry(name: str) -> bytes | None:
    if name in JAR_CACHE:
        return JAR_CACHE[name]
    try:
        with zipfile.ZipFile(JAR) as archive:
            data = archive.read(name)
        JAR_CACHE[name] = data
        return data
    except (OSError, KeyError, zipfile.BadZipFile):
        return None


def external_root() -> Path:
    return PRIMARY_CONFIG / "octoclient-mobile-cosmetics"


def find_external_file(relative: str) -> Path | None:
    for config in CONFIG_DIRS:
        candidate = config / "octoclient-mobile-cosmetics" / relative
        if candidate.is_file():
            return candidate
    return None


def external_installed() -> bool:
    return find_external_file("cosmetics/catalog.json") is not None


def load_catalog() -> None:
    global CATALOG, CATALOG_BY_KEY
    raw = read_jar_entry("assets/octoclient/cosmetics/catalog.json")
    parsed = []
    if raw:
        try:
            parsed = json.loads(raw.decode("utf-8")).get("items", [])
        except (ValueError, UnicodeDecodeError):
            parsed = []
    entries = []
    by_key = {}
    for item in parsed:
        entry = {
            "type": str(item.get("type", "")),
            "id": int(item.get("id", 0)),
            "name": str(item.get("name", "")),
            "texture": str(item.get("texture", "")),
        }
        key = f"{entry['type']}:{entry['id']}"
        if key not in by_key:
            by_key[key] = entry
            entries.append(entry)

    external_catalog = find_external_file("cosmetics/catalog.json")
    if external_catalog is not None:
        try:
            items = json.loads(external_catalog.read_text(encoding="utf-8")).get("items", [])
            for item in items:
                entry = {
                    "type": str(item.get("type", "")),
                    "id": int(item.get("id", 0)),
                    "name": str(item.get("name", "")),
                    "texture": str(item.get("texture", "")),
                }
                key = f"{entry['type']}:{entry['id']}"
                if key not in by_key:
                    by_key[key] = entry
                    entries.append(entry)
            log(f"Full-Katalog geladen: {len(entries)} Einträge")
        except (ValueError, UnicodeDecodeError, OSError) as error:
            log(f"Full-Katalog nicht lesbar: {error}")

    CATALOG = entries
    CATALOG_BY_KEY = by_key
    global CATALOG_REV
    CATALOG_REV = hashlib.sha1(
        "|".join(f"{e['type']}:{e['id']}:{e['name']}:{e['texture']}" for e in entries).encode("utf-8")
    ).hexdigest()[:12]


def loadout_path(config: Path) -> Path:
    return config / "octoclient_launcher_loadout.json"


def load_state() -> None:
    path = loadout_path(PRIMARY_CONFIG)
    if not path.is_file():
        for config in CONFIG_DIRS[1:]:
            candidate = loadout_path(config)
            if candidate.is_file():
                path = candidate
                break
    if not path.is_file():
        return
    try:
        root = json.loads(path.read_text(encoding="utf-8"))
        selection = [str(token) for token in root.get("selection", []) if isinstance(token, str)]
        ign = str(root.get("ign", "") or "").strip()
        with LOCK:
            STATE["selection"] = selection
            STATE["ign"] = ign
    except (ValueError, OSError) as error:
        log(f"Loadout nicht lesbar: {error}")


def write_state_files() -> None:
    root = {"version": 1, "selection": list(STATE["selection"])}
    if STATE["ign"]:
        root["ign"] = STATE["ign"]
    text = json.dumps(root, ensure_ascii=False, indent=2)
    for config in CONFIG_DIRS:
        try:
            config.mkdir(parents=True, exist_ok=True)
            target = loadout_path(config)
            temp = target.with_name(target.name + ".daemon.tmp")
            temp.write_text(text, encoding="utf-8")
            os.replace(temp, target)
        except OSError as error:
            log(f"Loadout konnte nicht geschrieben werden ({config}): {error}")


def build_state() -> dict:
    with LOCK:
        selection = list(STATE["selection"])
        ign = STATE["ign"]
        owned = sorted(OWNED)
        owned_name = OWNED_NAME
    selected = set(selection)
    grouped: dict[str, list[dict]] = {}
    order: list[str] = []
    for entry in CATALOG:
        typ = entry["type"]
        if typ not in grouped:
            grouped[typ] = []
            order.append(typ)
        token = f"{typ}:{entry['id']}"
        grouped[typ].append(
            {
                "token": token,
                "name": entry["name"],
                "active": token in selected,
                "catalog": True,
            }
        )
    def rank(group: str) -> int:
        return GROUP_ORDER.index(group) if group in GROUP_ORDER else len(GROUP_ORDER)

    ordered_groups = sorted(order, key=lambda g: rank(g))
    groups = []
    total = 0
    active = 0
    for group_id in ordered_groups:
        items = sorted(grouped[group_id], key=lambda item: item["name"].lower())
        total += len(items)
        active += sum(1 for item in items if item["active"])
        groups.append(
            {
                "id": group_id,
                "label": GROUP_LABELS.get(group_id, group_id),
                "items": items,
            }
        )
    urls = [f"http://localhost:{PORT}"]
    return {
        "ok": True,
        "app": "OctoClient Dev",
        "port": PORT,
        "updated": int(time.time() * 1000),
        "active": active,
        "total": total,
        "externalInstalled": external_installed(),
        "restartRequired": bool(STATE["restart_required"]) and not external_installed(),
        "ign": ign,
        "playerName": owned_name,
        "ignMatches": bool(ign) and bool(owned_name) and ign.lower() == owned_name.lower(),
        "owned": owned,
        "ownedName": owned_name,
        "catalogRev": CATALOG_REV,
        "groups": groups,
        "urls": urls,
        "standalone": True,
    }


# ---------- Public cosmetics API ----------

def api_config() -> dict:
    path = PRIMARY_CONFIG / "octoclient_api.json"
    try:
        if path.is_file():
            return json.loads(path.read_text(encoding="utf-8"))
    except (ValueError, OSError):
        pass
    return {}


def shared_api_url() -> str:
    url = str(api_config().get("url", "") or "").strip()
    return url.rstrip("/") or DEFAULT_API_URL


def shared_api_token() -> str:
    return str(api_config().get("token", "") or "").strip()


def http_json(method: str, url: str, payload: dict | None = None, timeout: float = 10.0) -> tuple[int, dict]:
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    request = urllib.request.Request(url, data=data, method=method)
    request.add_header("User-Agent", USER_AGENT)
    request.add_header("Accept", "application/json")
    if data is not None:
        request.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            body = response.read().decode("utf-8", "replace")
            try:
                parsed = json.loads(body) if body else {}
            except ValueError:
                parsed = {"raw": body[:200]}
            return response.status, parsed if isinstance(parsed, dict) else {"data": parsed}
    except urllib.error.HTTPError as error:
        try:
            body = error.read().decode("utf-8", "replace")
        except Exception:  # noqa: BLE001
            body = ""
        return error.code, {"error": body[:200]}
    except (urllib.error.URLError, OSError) as error:
        return 0, {"error": str(error)}


def resolve_uuid(ign: str) -> tuple[str, str] | None:
    key = ign.strip().lower()
    cached = UUID_CACHE.get(key)
    if cached:
        return cached
    url = "https://api.mojang.com/users/profiles/minecraft/" + urllib.parse.quote(ign)
    status, data = http_json("GET", url, timeout=8.0)
    if status == 200:
        raw = str(data.get("id", ""))
        name = str(data.get("name", ign))
        if len(raw) == 32:
            raw = f"{raw[0:8]}-{raw[8:12]}-{raw[12:16]}-{raw[16:20]}-{raw[20:]}"
        if raw:
            UUID_CACHE[key] = (raw, name)
            remember_name(raw, name)
            return raw, name
    return None


def names_path() -> Path:
    return PRIMARY_CONFIG / "octoclient_mobile_names.json"


def load_names() -> None:
    try:
        path = names_path()
        if path.is_file():
            data = json.loads(path.read_text(encoding="utf-8"))
            if isinstance(data, dict):
                KNOWN_NAMES.update({str(k): str(v) for k, v in data.items()})
    except (ValueError, OSError):
        pass


def remember_name(uuid: str, name: str) -> None:
    if not uuid or not name or KNOWN_NAMES.get(uuid) == name:
        return
    KNOWN_NAMES[uuid] = name
    try:
        path = names_path()
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(KNOWN_NAMES, ensure_ascii=False), encoding="utf-8")
    except OSError:
        pass


def loadout_field(loadout: str) -> str:
    if not loadout:
        return ""
    fields = loadout.split("|")
    return fields[13] if len(fields) > 13 else ""


def decode_catalog_selection(field: str) -> list[str]:
    tokens: list[str] = []
    field = (field or "").strip()
    if not field:
        return tokens
    if field.startswith("~"):
        for part in field[1:].split(","):
            part = part.strip()
            if len(part) > 2 and part[:2] in CODE_TO_TYPE:
                tokens.append(f"{CODE_TO_TYPE[part[:2]]}:{part[2:]}")
    else:
        for part in field.split(","):
            part = part.strip()
            if ":" in part:
                tokens.append(part)
    return [token for token in tokens if token in CATALOG_BY_KEY]


def merge_loadout(existing: str, tokens: list[str]) -> str:
    catalog_selection = encode_catalog_selection(tokens)
    fields = existing.split("|") if existing else []
    if len(fields) < 14:
        fields = ["", "", "0", "0", "0", "0", "0", "0", "Ring", "", "", "", "", catalog_selection]
    else:
        fields[13] = catalog_selection
    while len(fields) < 21:
        fields.append("")
    if not fields[14]:
        fields[14:21] = ["0", "1", "0", "16777215", "Bounce", "0.18", ""]
    fields = [str(part).replace("\n", " ").replace("\r", " ")[:120] for part in fields[:32]]
    return "|".join(fields)


def encode_catalog_selection(tokens: list[str]) -> str:
    by_type: dict[str, str] = {}
    for token in tokens:
        entry = CATALOG_BY_KEY.get(token)
        if entry and entry["type"] not in by_type:
            by_type[entry["type"]] = token
    if not by_type:
        return ""
    plain = ",".join(by_type[key] for key in sorted(by_type))
    if len(plain) <= 120:
        return plain
    parts = []
    for typ in sorted(by_type):
        code = TYPE_TO_CODE.get(typ)
        if code:
            ident = by_type[typ].split(":", 1)[1]
            parts.append(f"{code}{ident}")
    return "~" + ",".join(parts)


def shared_loadout_string(tokens: list[str]) -> str:
    catalog_selection = encode_catalog_selection(tokens)
    canonical = "|".join(
        [
            "", "", "0", "0", "0", "0", "0", "0", "Ring", "", "", "", "",
            catalog_selection, "0", "1", "0", "16777215", "Bounce", "0.18", "",
        ]
    )
    fields = canonical.split("|")
    if len(canonical) <= 512 and all(len(field) <= 120 for field in fields):
        return canonical
    return "|".join(["", "", "0", "0", "0", "0", "0", "0", "Ring", ""])


def shared_request(method: str, path: str, payload: dict | None = None) -> bool:
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    request = urllib.request.Request(shared_api_url() + path, data=data, method=method)
    request.add_header("User-Agent", USER_AGENT)
    request.add_header("Accept", "application/json")
    if data is not None:
        request.add_header("Content-Type", "application/json")
    token = shared_api_token()
    if token:
        request.add_header("Authorization", f"Bearer {token}")
    try:
        with urllib.request.urlopen(request, timeout=10) as response:
            status = response.status
            ok = 200 <= status < 300
            log(f"API {method} {path.split('?')[0]} → {status}")
            return ok
    except urllib.error.HTTPError as error:
        log(f"API {method} {path.split('?')[0]} → {error.code} Fehler")
        return False
    except (urllib.error.URLError, OSError) as error:
        log(f"API {method} {path.split('?')[0]} fehlgeschlagen: {error}")
        return False


def shared_state_path() -> Path:
    return PRIMARY_CONFIG / "octoclient_mobile_shared.json"


def publish_shared_async() -> None:
    with LOCK:
        ign = STATE["ign"]
        tokens = list(STATE["selection"])
    threading.Thread(target=publish_shared, args=(ign, tokens), daemon=True).start()


def fetch_existing_loadout(ign: str, update_state: bool = True) -> tuple[str, str, str, list[str]] | None:
    global OWNED, BASE_LOADOUT, OWNED_NAME, OWNED_IGN
    profile = resolve_uuid(ign)
    if not profile:
        return None
    uuid, name = profile
    status, data = http_json("GET", f"{shared_api_url()}/v1/loadouts?uuid={urllib.parse.quote(uuid)}", timeout=10.0)
    if status == 0 or status // 100 != 2:
        log(f"API GET bestehendes Loadout fehlgeschlagen: {status or data.get('error')}")
        return None
    loadout = ""
    loadouts = data.get("loadouts") if isinstance(data, dict) else None
    if isinstance(loadouts, dict):
        loadout = str(loadouts.get(uuid, "") or "")
    tokens = decode_catalog_selection(loadout_field(loadout))
    if update_state:
        with LOCK:
            OWNED = set(tokens)
            BASE_LOADOUT = loadout
            OWNED_NAME = name
            OWNED_IGN = ign
        log(f"{name} hat bereits {len(tokens)} Cosmetic(s) – diese sind gesperrt")
    return uuid, name, loadout, tokens


def on_ign_changed(ign: str) -> None:
    fetched = fetch_existing_loadout(ign)
    if fetched is None:
        return
    with LOCK:
        owned = set(OWNED)
        selection = [token for token in STATE["selection"] if token not in owned]
        if selection != STATE["selection"]:
            STATE["selection"] = selection
            write_state_files()
        tokens = list(selection)
    publish_shared(ign, tokens)


def publish_shared(ign: str, tokens: list[str]) -> None:
    global LAST_SHARED_UUID, OWNED, BASE_LOADOUT, OWNED_NAME, OWNED_IGN
    try:
        ign = (ign or "").strip()
        if not ign:
            return
        profile = resolve_uuid(ign)
        if not profile:
            log(f"Shared API: IGN nicht gefunden: {ign}")
            return
        uuid, name = profile
        with LOCK:
            need_fetch = OWNED_IGN != ign
            base = BASE_LOADOUT
            owned = set(OWNED)
        if need_fetch:
            fetched = fetch_existing_loadout(ign)
            if fetched is None:
                log("Shared API: Bestehendes Loadout nicht abrufbar – nichts überschrieben")
                return
            uuid, name, base, owned_tokens = fetched
            owned = set(owned_tokens)
        by_type: dict[str, str] = {}
        for token in sorted(owned):
            entry = CATALOG_BY_KEY.get(token)
            if entry:
                by_type[entry["type"]] = token
        selected = [token for token in tokens if token not in owned]
        for token in selected:
            entry = CATALOG_BY_KEY.get(token)
            if entry:
                by_type[entry["type"]] = token
        merged = list(by_type.values())
        path = shared_state_path()
        if not merged and not base:
            stored = ""
            if path.is_file():
                try:
                    stored = str(json.loads(path.read_text(encoding="utf-8")).get("uuid", ""))
                except (ValueError, OSError):
                    stored = ""
            remove_uuid = LAST_SHARED_UUID or stored
            if remove_uuid and shared_request("DELETE", f"/v1/loadouts/{remove_uuid}"):
                LAST_SHARED_UUID = ""
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(json.dumps({"uuid": ""}), encoding="utf-8")
                log(f"Shared API: Loadout entfernt für {remove_uuid}")
            return
        loadout = merge_loadout(base, merged)
        payload = {"uuid": uuid, "name": name, "loadout": loadout}
        if shared_request("POST", "/v1/loadouts", payload):
            LAST_SHARED_UUID = uuid
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(json.dumps({"uuid": uuid}), encoding="utf-8")
            remember_name(uuid, name)
            log(f"Loadout für {name} veröffentlicht ({len(merged)} Cosmetic(s))")
    except Exception as error:  # noqa: BLE001
        log(f"Shared API Fehler: {error}")


# ---------- Tunnel / discovery ----------

def load_access_key() -> None:
    global ACCESS_KEY
    path = PRIMARY_CONFIG / "octoclient_mobile_key.txt"
    try:
        if path.is_file():
            ACCESS_KEY = path.read_text(encoding="utf-8").strip()
        if not ACCESS_KEY:
            ACCESS_KEY = os.urandom(12).hex()
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(ACCESS_KEY + "\n", encoding="utf-8")
    except OSError as error:
        log(f"Key Fehler: {error}")


def tunnel_enabled() -> bool:
    path = PRIMARY_CONFIG / "octoclient_tunnel.json"
    try:
        if not path.is_file():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(json.dumps({"enabled": True}), encoding="utf-8")
            return True
        return bool(json.loads(path.read_text(encoding="utf-8")).get("enabled", True))
    except (ValueError, OSError):
        return True


def find_cloudflared() -> Path | None:
    for config in CONFIG_DIRS:
        local = config / "octoclient-cloudflared"
        if local.is_file() and os.access(local, os.X_OK):
            return local
    found = shutil.which("cloudflared")
    return Path(found) if found else None


def announce_tunnel() -> None:
    if not PUBLIC_URL:
        return
    body = f"octo-v1|{PUBLIC_URL}|{ACCESS_KEY}".encode("utf-8")
    request = urllib.request.Request(f"https://ntfy.sh/{NTFY_TOPIC}", data=body, method="POST")
    request.add_header("User-Agent", USER_AGENT)
    request.add_header("Content-Type", "text/plain")
    try:
        with urllib.request.urlopen(request, timeout=8):
            pass
    except (urllib.error.URLError, OSError) as error:
        log(f"Tunnel announce fehlgeschlagen: {error}")


def find_npx() -> Path | None:
    for candidate in [shutil.which("npx") or "", os.path.expanduser("~/.local/bin/npx"), "/home/doctofrog/.local/bin/npx"]:
        if candidate and Path(candidate).is_file() and os.access(candidate, os.X_OK):
            return Path(candidate)
    return None


def tunnel_loop() -> None:
    global PUBLIC_URL, TUNNEL_PROCESS
    if not tunnel_enabled():
        log("Tunnel in config/octoclient_tunnel.json deaktiviert")
        return
    npx = find_npx()
    binary = find_cloudflared()
    while True:
        command = None
        if npx is not None:
            command = [str(npx), "-y", "localtunnel", "--port", str(PORT)]
        elif binary is not None:
            command = [str(binary), "tunnel", "--no-autoupdate", "--url", f"http://127.0.0.1:{PORT}"]
        if command is None:
            log("Kein Tunnel-Werkzeug gefunden (npx localtunnel oder cloudflared)")
            return
        try:
            process = subprocess.Popen(
                command,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                text=True,
                bufsize=1,
                env={**os.environ, "PATH": os.environ.get("PATH", "") + ":/home/doctofrog/.local/bin"},
            )
            TUNNEL_PROCESS = process
        except OSError as error:
            log(f"Tunnel konnte nicht starten: {error}")
            time.sleep(10)
            continue
        saw_url = False
        for line in process.stdout:
            if not saw_url:
                match = JAR_URL_PATTERN.search(line)
                if match:
                    PUBLIC_URL = match.group(0)
                    saw_url = True
                    log(f"Tunnel aktiv: {PUBLIC_URL}")
                    announce_tunnel()
        PUBLIC_URL = ""
        log("Tunnel-Prozess beendet - Neustart in 5s")
        time.sleep(5)


def tunnel_thread() -> None:
    threading.Thread(target=tunnel_loop, daemon=True).start()


def announce_thread() -> None:
    while True:
        time.sleep(45)
        if PUBLIC_URL:
            announce_tunnel()


def discovery_thread() -> None:
    try:
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        sock.bind(("0.0.0.0", DISCOVERY_PORT))
    except OSError as error:
        log(f"UDP-Autoerkennung nicht verfügbar: {error}")
        return
    log(f"UDP-Autoerkennung aktiv auf {DISCOVERY_PORT}")
    while True:
        try:
            data, address = sock.recvfrom(256)
            if data.strip() == b"OCTOCLIENT_DISCOVER":
                sock.sendto(f"OCTOCLIENT_DEV:{PORT}".encode("ascii"), address)
        except OSError:
            time.sleep(0.2)


# ---------- HTTP handling ----------

def is_local_host(host_header: str | None) -> bool:
    if not host_header or not host_header.strip():
        return True
    host = host_header.strip().lower()
    if host.startswith("["):
        end = host.find("]")
        host = host[1:end] if end > 0 else host
    elif ":" in host:
        host = host.rsplit(":", 1)[0]
    if host in ("localhost", "127.0.0.1", "::1", "0:0:0:0:0:0:0:1"):
        return True
    if host.startswith(("192.168.", "10.", "169.254.")) or host.endswith(".local"):
        return True
    if host.startswith("172."):
        parts = host.split(".")
        if len(parts) == 4 and parts[1].isdigit() and 16 <= int(parts[1]) <= 31:
            return True
    return False


def static_resource(path: str) -> str | None:
    return STATIC_FILES.get(path)


def content_type(name: str) -> str:
    if name.endswith(".html"):
        return "text/html; charset=utf-8"
    if name.endswith(".css"):
        return "text/css; charset=utf-8"
    if name.endswith(".js"):
        return "application/javascript; charset=utf-8"
    if name.endswith(".webmanifest"):
        return "application/manifest+json; charset=utf-8"
    if name.endswith(".png"):
        return "image/png"
    return "application/octet-stream"


def preview_bytes(token: str) -> bytes | None:
    entry = CATALOG_BY_KEY.get(token)
    if not entry or not entry["texture"]:
        return None
    texture = entry["texture"].lstrip("/")
    external = find_external_file("textures/cosmetics/" + texture)
    if external is not None:
        try:
            return external.read_bytes()
        except OSError:
            return None
    data = read_jar_entry("assets/octoclient/textures/cosmetics/" + texture)
    if data:
        return data
    return None


def handle_toggle(token: str) -> dict:
    entry = CATALOG_BY_KEY.get(token)
    if not entry:
        return {"ok": False, "error": "unknown cosmetic"}
    with LOCK:
        if token in OWNED:
            log(f"Gesperrt: {entry['name']} hat der User schon")
            return {"ok": False, "error": "owned", "name": entry["name"]}
    group = entry["type"]
    with LOCK:
        selection = list(STATE["selection"])
        same_group = [item for item in selection if item.split(":", 1)[0] == group]
        if token in selection:
            selection = [item for item in selection if item != token]
        else:
            selection = [item for item in selection if item not in same_group]
            selection.append(token)
        STATE["selection"] = selection
        write_state_files()
        tokens = list(selection)
        ign = STATE["ign"]
    publish_shared_async()
    log(f"Loadout gesetzt ({len(tokens)}): {', '.join(tokens)} (IGN: {ign or '-'})")
    return {"ok": True, "selection": tokens}


def handle_all() -> dict:
    with LOCK:
        selection = list(STATE["selection"])
        chosen_groups = {item.split(":", 1)[0] for item in selection}
        owned_groups = {item.split(":", 1)[0] for item in OWNED}
        groups: dict[str, str] = {}
        for entry in CATALOG:
            token = f"{entry['type']}:{entry['id']}"
            if entry["type"] in owned_groups:
                continue
            if entry["type"] not in chosen_groups and entry["type"] not in groups:
                groups[entry["type"]] = token
        selection.extend(groups.values())
        STATE["selection"] = selection
        write_state_files()
        tokens = list(selection)
    publish_shared_async()
    log(f"Alle Gruppen aktiviert ({len(tokens)})")
    return {"ok": True, "selection": tokens}


def handle_clear() -> dict:
    with LOCK:
        STATE["selection"] = []
        write_state_files()
    publish_shared_async()
    log("Alles ausgezogen")
    return {"ok": True, "selection": []}


def handle_ign(ign: str) -> dict:
    ign = ign.strip()
    if not IGN_RE.match(ign):
        return {"ok": False, "error": "Ungueltige IGN (3-16 Zeichen: Buchstaben, Zahlen, _)"}
    with LOCK:
        STATE["ign"] = ign
        write_state_files()
    log(f"IGN gesetzt auf {ign}")
    threading.Thread(target=on_ign_changed, args=(ign,), daemon=True).start()
    return {"ok": True, "ign": ign, "playerName": "", "ignMatches": False}


def handle_upload(stream, length: int | None) -> dict:
    staging = PRIMARY_CONFIG / "octoclient-mobile-cosmetics-staging"
    files = 0
    total = 0
    try:
        if staging.exists():
            shutil.rmtree(staging, ignore_errors=True)
        staging.mkdir(parents=True, exist_ok=True)
        with tempfile.NamedTemporaryFile(delete=False, dir=str(PRIMARY_CONFIG), suffix=".upload.zip") as spool:
            spool_path = Path(spool.name)
            remaining = length
            while True:
                chunk = stream.read(65536)
                if not chunk:
                    break
                spool.write(chunk)
                if remaining is not None:
                    remaining -= len(chunk)
                    if remaining <= 0:
                        break
        try:
            with zipfile.ZipFile(spool_path) as archive:
                for info in archive.infolist():
                    if info.is_dir():
                        continue
                    name = info.filename.replace("\\", "/")
                    if ".." in name or not name.startswith("assets/octoclient/"):
                        continue
                    relative = name[len("assets/octoclient/"):]
                    if not relative.startswith(("cosmetics/", "textures/", "cosmetic/")):
                        continue
                    target = (staging / relative).resolve()
                    if not str(target).startswith(str(staging.resolve())):
                        continue
                    target.parent.mkdir(parents=True, exist_ok=True)
                    with archive.open(info) as source, open(target, "wb") as sink:
                        shutil.copyfileobj(source, sink, length=65536)
                        total += info.file_size
                    files += 1
        finally:
            spool_path.unlink(missing_ok=True)

        if files == 0 or not (staging / "cosmetics" / "catalog.json").is_file():
            shutil.rmtree(staging, ignore_errors=True)
            return {"ok": False, "error": "Kein gueltiges Cosmetics-Paket"}

        for config in CONFIG_DIRS:
            destination = config / "octoclient-mobile-cosmetics"
            destination.mkdir(parents=True, exist_ok=True)
            for source in staging.rglob("*"):
                if source.is_dir():
                    continue
                target = destination / source.relative_to(staging)
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.move(str(source), str(target))
        shutil.rmtree(staging, ignore_errors=True)
        STATE["restart_required"] = True
        load_catalog()
        log(f"Phone-Cosmetics: {files} Dateien ({round(total / 1048576.0)} MB) übertragen")
        return {"ok": True, "installed": True, "restartRequired": False, "files": files, "bytes": total}
    except Exception as error:  # noqa: BLE001
        shutil.rmtree(staging, ignore_errors=True)
        return {"ok": False, "error": str(error) or "upload failed"}


class Handler(BaseHTTPRequestHandler):
    server_version = "OctoClientControl/" + VERSION
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):  # noqa: A003
        return

    def send_bytes(self, status: int, content: str, body: bytes, extra: dict[str, str] | None = None) -> None:
        self.send_response(status)
        self.send_header("Content-Type", content)
        self.send_header("Cache-Control", "no-cache")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Access-Control-Allow-Origin", "*")
        if extra:
            for key, value in extra.items():
                self.send_header(key, value)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        try:
            self.wfile.write(body)
        except (BrokenPipeError, ConnectionResetError):
            pass

    def send_json(self, obj: dict) -> None:
        self.send_bytes(200, "application/json; charset=utf-8", json.dumps(obj, ensure_ascii=False).encode("utf-8"))

    def do_OPTIONS(self):  # noqa: N802
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.send_header("Content-Length", "0")
        self.end_headers()

    def do_GET(self):  # noqa: N802
        parsed = urllib.parse.urlsplit(self.path)
        path = parsed.path or "/"
        query = urllib.parse.parse_qs(parsed.query)
        if path.startswith("/api/") and not is_local_host(self.headers.get("Host")):
            if not check_key(query.get("key", [""])[0]):
                self.send_json({"ok": False, "error": "unauthorized"})
                return
        if path == "/api/state":
            etag = state_etag()
            if (self.headers.get("If-None-Match") or "").strip() == etag:
                self.send_response(304)
                self.send_header("ETag", etag)
                self.send_header("Cache-Control", "no-cache")
                self.send_header("Content-Length", "0")
                self.end_headers()
                return
            body = json.dumps(build_state(), ensure_ascii=False).encode("utf-8")
            extra = {"ETag": etag}
            if "gzip" in (self.headers.get("Accept-Encoding") or "").lower() and len(body) > 1024:
                body = gzip.compress(body, 5)
                extra["Content-Encoding"] = "gzip"
            self.send_bytes(200, "application/json; charset=utf-8", body, extra)
            return
        if path == "/api/activity":
            self.send_json(build_activity())
            return
        if path == "/api/preview":
            token = query.get("token", [""])[0]
            data = preview_bytes(token)
            if data is None:
                self.send_bytes(404, "text/plain; charset=utf-8", b"No preview")
            else:
                self.send_bytes(200, "image/png", data, {"Cache-Control": "public, max-age=3600"})
            return
        if path == "/api/cosmetics/status":
            self.send_json(
                {
                    "ok": True,
                    "installed": external_installed(),
                    "restartRequired": bool(STATE["restart_required"]) and not external_installed(),
                    "root": str(external_root()),
                }
            )
            return
        resource = static_resource(path)
        if resource:
            data = read_jar_entry(RESOURCE_ROOT + resource)
            if data is not None:
                self.send_bytes(200, content_type(resource), data)
                return
        self.send_bytes(404, "text/plain; charset=utf-8", b"Not found")

    def do_POST(self):  # noqa: N802
        parsed = urllib.parse.urlsplit(self.path)
        path = parsed.path or "/"
        query = urllib.parse.parse_qs(parsed.query)
        if path.startswith("/api/") and not is_local_host(self.headers.get("Host")):
            if not check_key(query.get("key", [""])[0]):
                self.send_json({"ok": False, "error": "unauthorized"})
                return
        length_header = self.headers.get("Content-Length")
        length = int(length_header) if length_header and length_header.isdigit() else None
        if path == "/api/cosmetics/upload":
            self.send_json(handle_upload(self.rfile, length))
            return
        raw = self.rfile.read(length) if length is not None else b""
        try:
            body = json.loads(raw.decode("utf-8")) if raw else {}
        except (ValueError, UnicodeDecodeError):
            body = {}
        if path == "/api/ign":
            self.send_json(handle_ign(str(body.get("ign", ""))))
        elif path == "/api/toggle":
            self.send_json(handle_toggle(str(body.get("token", ""))))
        elif path == "/api/all":
            self.send_json(handle_all())
        elif path == "/api/clear":
            self.send_json(handle_clear())
        else:
            self.send_json({"ok": False, "error": "not found"})


def check_key(key: str) -> bool:
    return not ACCESS_KEY or ACCESS_KEY == (key or "").strip()


def state_etag() -> str:
    with LOCK:
        raw = json.dumps(
            [
                STATE["ign"],
                sorted(STATE["selection"]),
                sorted(OWNED),
                OWNED_NAME,
                CATALOG_REV,
                bool(STATE["restart_required"]),
                external_installed(),
            ],
            ensure_ascii=False,
        )
    return '"' + hashlib.sha1(raw.encode("utf-8")).hexdigest()[:16] + '"'


def read_presence() -> dict:
    best: dict = {}
    best_at = 0
    for config in CONFIG_DIRS:
        path = config / "octoclient_presence.json"
        try:
            if path.is_file():
                data = json.loads(path.read_text(encoding="utf-8"))
                if isinstance(data, dict) and int(data.get("at", 0) or 0) >= best_at:
                    best = data
                    best_at = int(data.get("at", 0) or 0)
        except (ValueError, OSError):
            pass
    return best


def refresh_api_view() -> None:
    global API_PLAYERS, API_STATUS
    with LOCK:
        target_ign = STATE["ign"]
    uuids = list(KNOWN_NAMES.keys())
    if target_ign:
        profile = resolve_uuid(target_ign)
        if profile and profile[0] not in uuids:
            uuids.append(profile[0])
    if not uuids:
        previous = API_STATUS.get("entries")
        API_PLAYERS = []
        API_STATUS = {"ok": True, "entries": 0, "lastAt": int(time.time() * 1000), "error": ""}
        if previous:
            log("API: 0 Loadout(s) aktiv")
        return
    query = "&".join("uuid=" + urllib.parse.quote(uuid) for uuid in uuids[:100])
    status, data = http_json("GET", f"{shared_api_url()}/v1/loadouts?{query}", timeout=8.0)
    if status // 100 != 2 or not isinstance(data.get("loadouts"), dict):
        API_STATUS = {"ok": False, "entries": API_STATUS.get("entries", 0), "lastAt": int(time.time() * 1000), "error": str(data.get("error", status))[:120]}
        return
    loadouts = data["loadouts"]
    players = []
    for uuid in loadouts:
        name = KNOWN_NAMES.get(uuid, "")
        players.append({"uuid": uuid, "name": name or ("Spieler " + uuid[:8])})
    players.sort(key=lambda p: p["name"].lower())
    previous = API_STATUS.get("entries")
    API_PLAYERS = players
    API_STATUS = {"ok": True, "entries": len(players), "lastAt": int(time.time() * 1000), "error": ""}
    if previous is not None and previous != len(players):
        log(f"API: {len(players)} Loadout(s) aktiv")


def api_monitor_loop() -> None:
    while True:
        try:
            refresh_api_view()
        except Exception as error:  # noqa: BLE001
            API_STATUS["ok"] = False
            API_STATUS["error"] = str(error)[:120]
        time.sleep(12)


def build_activity() -> dict:
    with LOCK:
        logs = list(LOGS)[-80:]
        ign = STATE["ign"]
        owned_name = OWNED_NAME
        status = dict(API_STATUS)
        players = [dict(p) for p in API_PLAYERS]
    presence = read_presence()
    now_ms = int(time.time() * 1000)
    presence_at = int(presence.get("at", 0) or 0)
    local_running = bool(presence.get("running")) and (now_ms - presence_at < 45000)
    target_lower = ign.lower()
    for player in players:
        player["target"] = bool(target_lower) and (
            player["name"].lower() == target_lower or player["name"].lower() == owned_name.lower()
        )
    return {
        "ok": True,
        "time": now_ms,
        "logs": logs,
        "local": {
            "name": owned_name or ign,
            "ign": ign,
            "running": local_running,
            "server": str(presence.get("server", "") or "") if local_running else "",
            "at": presence_at,
        },
        "api": {
            **status,
            "url": shared_api_url(),
            "players": players,
        },
    }


def main() -> int:
    PRIMARY_CONFIG.mkdir(parents=True, exist_ok=True)
    load_access_key()
    load_names()
    load_catalog()
    load_state()
    if STATE["ign"] or STATE["selection"]:
        write_state_files()
    try:
        server = ThreadingHTTPServer(("0.0.0.0", PORT), Handler)
    except OSError as error:
        log(f"Port {PORT} belegt ({error}) - Dienst läuft bereits?")
        return 1
    server.daemon_threads = True
    threading.Thread(target=discovery_thread, daemon=True).start()
    threading.Thread(target=tunnel_thread, daemon=True).start()
    threading.Thread(target=announce_thread, daemon=True).start()
    threading.Thread(target=api_monitor_loop, daemon=True).start()
    if STATE["ign"]:
        threading.Thread(target=on_ign_changed, args=(STATE["ign"],), daemon=True).start()
    log(f"Steuerungsdienst läuft auf http://0.0.0.0:{PORT} (ohne Minecraft)")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    return 0


if __name__ == "__main__":
    sys.exit(main())
