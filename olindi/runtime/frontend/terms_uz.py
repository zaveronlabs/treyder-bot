
from __future__ import annotations

import json
import re
import sys
import threading
from pathlib import Path

from terms import LEXICON as BASE_LEXICON

REVIEWED_LEXICON = Path(__file__).resolve().parent / "terms_reviewed.json"
BRACE = re.compile(r"\{([^{}]{1,40})\}")
LIST_TERMS = {
    "Bluetooth": "Blutuz", "USB": "yu-es-bi", "GPS": "ji-pi-es", "VPN": "vi-pi-en", "PIN": "pin", "IP": "ay-pi",
    "URL": "yu-ar-el", "API": "ey-pi-ay", "ChatGPT": "Chat-ji-pi-ti", "GPT": "ji-pi-ti", "Telegram": "Telegram",
    "Instagram": "Instagram", "Facebook": "Feysbuk", "TikTok": "Tik-tok", "Android": "Android", "iOS": "ay-o-es",
    "Windows": "Vindovs", "Excel": "Eksel", "Word": "Vord", "PowerPoint": "Pauerpoint", "Gmail": "Jimeyl",
    "email": "imeyl", "e-mail": "imeyl", "Yandex": "Yandeks", "Yandex Go": "Yandeks Go", "Uzum": "Uzum",
    "Humo": "Humo", "Uzcard": "Uzkard", "Visa": "Viza", "Mastercard": "Masterkard", "SIM": "sim", "4G": "to'rt-ji",
    "5G": "besh-ji", "LTE": "el-te-e", "HDMI": "eych-di-em-ay", "SSD": "es-es-di", "RAM": "ram", "CPU": "si-pi-yu",
    "TV": "ti-vi", "Smart TV": "Smart ti-vi", "Netflix": "Netfliks", "Spotify": "Spotifay", "Python": "Payton",
    "HTML": "eych-ti-em-el", "JavaScript": "Javaskript", "Samsung": "Samsung", "Xiaomi": "Shaomi", "Apple": "Epl",
    "MacBook": "Makbuk", "AirPods": "Eyrpods", "Duolingo": "Duolingo", "Canva": "Kanva", "Google Drive": "Gugl Drayv",
    "Google Maps": "Gugl Meps", "iCloud": "Ayklaud", "OTP": "o-ti-pi", "SMS-kod": "es-em-es kod", "Wi-Fi": "vay-fay",
    "QR": "kyu-ar", "PDF": "pe-de-ef", "ID": "ay-di",
}
_LOCK = threading.Lock()


def lexicon() -> dict[str, str]:
    table = {k: v[0] for k, v in BASE_LEXICON.items()}
    table.update(LIST_TERMS)
    return table


def _llm_table() -> dict:
    return json.loads(REVIEWED_LEXICON.read_text()) if REVIEWED_LEXICON.exists() else {}


def spoken(text: str, proposed: dict[str, str], context: str = "") -> tuple[str, list[dict]]:
    known = lexicon()
    folded = {k.lower(): v for k, v in known.items()}
    found = []

    def sub(m):
        term = m.group(1).strip()
        if term.lower() in folded:
            reading, source = folded[term.lower()], "lexicon"
        else:
            reading = (proposed.get(term) or proposed.get(term.lower()) or "").strip()
            if not reading or re.search(r"[^A-Za-z' \-]", reading):
                raise ValueError(f"no usable reading for term {term!r}: {reading!r}")
            source = "llm"
            key = term.lower()
            with _LOCK:
                table = _llm_table()
                if key not in table:
                    table[key] = {"term": term, "reading": reading, "first_context": context[:160], "count": 0}
                table[key]["count"] += 1
                REVIEWED_LEXICON.parent.mkdir(parents=True, exist_ok=True)
                REVIEWED_LEXICON.write_text(json.dumps(table, ensure_ascii=False, indent=1) + "\n")
            reading = table[key]["reading"]
        found.append({"term": term, "reading": reading, "source": source})
        return reading

    return BRACE.sub(sub, text), found


def original(text: str) -> str:
    return BRACE.sub(lambda m: m.group(1), text)
