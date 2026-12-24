
from __future__ import annotations

import json
import re
import sys
import unicodedata
from dataclasses import dataclass, field
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import tashkent_dialect
import textnorm
from terms import LEXICON as BASE_TERMS
from terms_uz import LIST_TERMS

REVIEWED_LEXICON = Path(__file__).resolve().parent / "terms_reviewed.json"
EXTRA_LEXICON = HERE / "lexicon_extra.tsv"
TAGS_OK = ("pause", "laugh", "breath")
ALT_TAGS = {"short pause": "pause", "long pause": "pause", "pause": "pause", "chuckle": "laugh", "laugh": "laugh",
               "laughs": "laugh", "giggle": "laugh", "breath": "breath", "inhale": "breath", "exhales": "breath",
               "smile": "laugh", "smiling": "laugh", "sigh": "breath"}
LETTERS_EN = {"A": "ey", "B": "bi", "C": "si", "D": "di", "E": "i", "F": "ef", "G": "ji", "H": "eych", "I": "ay", "J": "jey",
              "K": "key", "L": "el", "M": "em", "N": "en", "O": "o", "P": "pi", "Q": "kyu", "R": "ar", "S": "es", "T": "ti",
              "U": "yu", "V": "vi", "W": "dabl-yu", "X": "eks", "Y": "vay", "Z": "zed"}
ABBREV = {"mln": "million", "mlrd": "milliard", "h.k.": "hokazo", "va h.k.": "va hokazo", "tel.": "telefon", "sm": "santimetr"}
AREA = r"(?<=\d)\s?(?:m²|m2|kv\.?\s?m\b\.?|sq\.?\s?m\b)"
UNIT_SLASH = [(r"(?i)\bMbit/s\b|\bMb/s\b|\bMbps\b", "megabit sekund"), (r"(?i)\bGbit/s\b|\bGbps\b", "gigabit sekund"),
              (r"(?i)\bkm/(?:soat|h)\b", "kilometr soatiga"), (r"(?i)\bm/s\b", "metr sekundiga")]
CYR = {"а": "a", "б": "b", "в": "v", "г": "g", "ғ": "g'", "д": "d", "е": "e", "ё": "yo", "ж": "j", "з": "z", "и": "i",
       "й": "y", "к": "k", "қ": "q", "л": "l", "м": "m", "н": "n", "о": "o", "п": "p", "р": "r", "с": "s", "т": "t",
       "у": "u", "ў": "o'", "ф": "f", "х": "x", "ҳ": "h", "ц": "ts", "ч": "ch", "ш": "sh", "щ": "sh", "ъ": "'", "ь": "",
       "ы": "i", "э": "e", "ю": "yu", "я": "ya"}
CYR_VOWELS = set("аеёиоуыэюяў")
RESPELL = {"kuryer": "kurier"}
UZBEK_HOMOGRAPHS = {"band"}
PHONE_CC = r"(?<![\d+])(\+\s?)?998((?:[\s\-–()]*\d){9})(?!\d)"
PHONE_LOCAL = r"(?<![\d+])(?:(8)(?:[\s\-–]+|(?=\()))?(?:\((\d\d)\)\s*|(\d\d)[\s\-–]+)(\d{3})[\s\-–]?(\d\d)[\s\-–]?(\d\d)(?!\d)"
PHONE_SPACED = (r"(?<![\d+])(\+?998 )?(\d\d) (\d{3}) (\d\d) (\d\d)(?!\d)"
                r"(-?[A-Za-z']+| (?:dagi|dan|da|gacha|ga|ni|ning|larda|lardan|ta)(?![\w']))?")
NUMBER_WORDS = ("nol bir ikki uch to'rt besh olti yetti sakkiz to'qqiz o'n yigirma o'ttiz qirq ellik oltmish yetmish "
                "sakson to'qson yuz ming million milliard").split()
EMOJI = re.compile("[\U0001F000-\U0001FAFF☀-➿️‍]")
ALLOWED_FINAL = re.compile(r"[A-Za-z' \-.,!?;:…()\[\]]")


@dataclass
class Result:
    text: str
    stages: list = field(default_factory=list)
    changes: list = field(default_factory=list)
    warnings: list = field(default_factory=list)


def _lexicon() -> tuple[dict[str, str], dict[str, str]]:
    table = {k: v[0] for k, v in BASE_TERMS.items()}
    table.update(LIST_TERMS)
    if REVIEWED_LEXICON.exists():
        for key, v in json.loads(REVIEWED_LEXICON.read_text()).items():
            table.setdefault(v.get("term", key), v["reading"])
    extra = {}
    if EXTRA_LEXICON.exists():
        for line in EXTRA_LEXICON.read_text().splitlines():
            if line.strip() and not line.startswith("#"):
                term, reading = line.split("\t")[:2]
                extra[term.strip()] = reading.strip()
    table.update(extra)
    return table, extra


LEXICON, _EXTRA = _lexicon()
_FOLDED = {}
for _k, _v in LEXICON.items():
    _FOLDED.setdefault(_k.lower(), _v)
_FOLDED.update({k.lower(): v for k, v in _EXTRA.items()})
_SUFFIX_APOSTROPHE = r"(?:'(?=[a-z])|(?![A-Za-z']))"
_BARE = [k for k in LEXICON if k.lower() not in UZBEK_HOMOGRAPHS]
_TERM_RE = re.compile(r"(?<![A-Za-z'\[])(" + "|".join(sorted(map(re.escape, _BARE), key=len, reverse=True)) + r")" + _SUFFIX_APOSTROPHE)
_TERM_RE_I = re.compile(r"(?<![A-Za-z'\-\[])(" + "|".join(sorted((re.escape(k) for k in _BARE if not k.isupper() and len(k) > 2),
                                                                key=len, reverse=True)) + r")(?:'(?=[a-z])|(?![A-Za-z\-']))", re.I)


def _sub(res: Result, stage: str, rule: str, pattern, repl, text: str, flags=0) -> str:
    def f(m):
        out = repl(m) if callable(repl) else m.expand(repl)
        if out != m.group(0):
            res.changes.append((stage, rule, m.group(0), out))
        return out
    return re.sub(pattern, f, text, flags=flags)


def clean(text: str, res: Result) -> str:
    from text_to_phoneme.tools.convert_phone_numbers_to_text import UZBEK_OPERATOR_CODES
    from text_to_phoneme.uzbek_orthography import normalize_uzbek_apostrophes

    s = unicodedata.normalize("NFC", text)
    s2 = normalize_uzbek_apostrophes(s).replace("ʻ", "'").replace("‘", "'").replace("’", "'").replace("`", "'")
    if s2 != s:
        res.changes.append(("clean", "apostrophes", "ʻ ’ ‘ `", "'"))
    s = s2
    s = _sub(res, "clean", "markdown", r"\*\*|__|`|^#{1,6}\s*", "", s, re.M)
    items = [re.match(r"\s*(?:[-*•–]|\d{1,2}[.)])\s+", line) for line in s.split("\n")]
    if sum(1 for m in items if m) >= 2:
        lines = []
        for line, m in zip(s.split("\n"), items):
            if m:
                item = line[m.end():].strip()
                lines.append(("[pause] " if lines else "") + item + ("" if item[-1:] in ".!?…" else "."))
            elif line.strip():
                lines.append(line.strip())
        joined = " ".join(lines)
        res.changes.append(("clean", "list items with a pause", s, joined))
        s = joined
    s = _sub(res, "clean", "list marker", r"(?m)^\s*(?:[-*•–]|\d{1,2}[.)])\s+", "", s)
    s = _sub(res, "clean", "emoji", EMOJI, "", s)
    s = _sub(res, "clean", "quotes", r"[«»“”„\"]", "", s)
    s = _sub(res, "clean", "number sign after raqam", r"(?i)(raqam\w*)\s*[#№]\s?(?=\d)", r"\1 ", s)
    s = _sub(res, "clean", "number sign", r"[#№]\s?(?=\d+[-\s]*raqam)", "", s)
    s = _sub(res, "clean", "number sign", r"(?i)(?<![A-Za-z'])(?!(?:siz|biz|men|sen|u|ular|bu|shu|o'sha)\s)([A-Za-z']+)\s*[#№]\s?(?=\d)",
             r"\1 raqami ", s)
    s = _sub(res, "clean", "number sign", r"[#№]\s?(?=\d)", "raqam ", s)
    def phone(m, out: str) -> str:
        return (" " if m.start() and not m.string[m.start() - 1].isspace() else "") + out

    def cc_phone(m):
        d = re.sub(r"\D", "", m.group(2))
        return phone(m, ("+" if m.group(1) else "") + f"998 {d[:2]} {d[2:5]} {d[5:7]} {d[7:]}")

    def local_phone(m):
        op = m.group(2) or m.group(3)
        if op not in UZBEK_OPERATOR_CODES or re.match(r"\s*(?:so'm|sum|dollar)", m.string[m.end():], re.I):
            return m.group(0)
        return phone(m, ("8, " if m.group(1) else "") + " ".join((op, *m.group(4, 5, 6))))
    s = _sub(res, "clean", "phone number", PHONE_CC, cc_phone, s)
    s = _sub(res, "clean", "phone number", PHONE_LOCAL, local_phone, s)
    s = _sub(res, "clean", "square metres", AREA, " kvadrat metr", s, re.I)
    for pattern, repl in UNIT_SLASH:
        s = _sub(res, "clean", "unit with slash", pattern, repl, s)
    s = _sub(res, "clean", "abbreviation", r"(?<![A-Za-z'])(" + "|".join(map(re.escape, ABBREV)) + r")(?![A-Za-z'])",
             lambda m: ABBREV[m.group(1)], s)
    s = _sub(res, "clean", "dash between words", r"(?<=[A-Za-z'])[–—](?=[A-Za-z])", "-", s)
    s = _sub(res, "clean", "quoted word", r"(?<![A-Za-z])'([^'\n]{1,60}?)'(?![A-Za-z])", r"\1", s)
    s = _sub(res, "clean", "parentheses", r"\s*\(([^()]{1,120})\)\s*", r", \1, ", s)
    s = _sub(res, "clean", "ampersand", r"\s&\s", " va ", s)
    s = _sub(res, "clean", "dash", r"\s+[—–-]\s+", ", ", s)
    s = _sub(res, "clean", "ellipsis", r"\.{3,}", "…", s)
    s = _sub(res, "clean", "repeated punctuation", r"([!?.,])\1+", r"\1", s)
    s = _sub(res, "clean", "e-mail", r"\b([A-Za-z0-9._-]+)@([A-Za-z0-9-]+)\.([a-z]{2,4})\b",
             lambda m: f"{m.group(1).replace('.', ' nuqta ')} kuchukcha {m.group(2)} nuqta {m.group(3)}", s)
    s = _sub(res, "clean", "web address", r"\b(?:https?://)?(?:www\.)?([A-Za-z0-9-]+)\.(uz|com|ru|org|net|io|ai|me)\b(/\S*)?",
             lambda m: f"{m.group(1)} nuqta {m.group(2)}", s)
    s = _sub(res, "clean", "word/word", r"(?<=[A-Za-z'])/(?=[A-Za-z])", " yoki ", s)
    s = _sub(res, "clean", "colon", r":\s+", ", ", s)
    s = _sub(res, "clean", "question particle", r"(?<=[a-z]),\s*mi\b", "mi", s)
    s = _sub(res, "clean", "suffix written apart", r"(?<=[A-Za-z'])\s+gacha\b", "gacha", s)
    return " ".join(s.split())


def tags(text: str, res: Result) -> str:
    def alt_tag(m):
        name = m.group(1).strip().lower()
        return f"[{ALT_TAGS[name]}]" if name in ALT_TAGS else ""
    s = _sub(res, "tags", "alt tag", r"<([a-z][a-z ]{1,20})>", alt_tag, text)
    s = _sub(res, "tags", "bracket tag", r"\[([a-z ]{1,20})\]",
             lambda m: m.group(0) if m.group(1) in TAGS_OK else f"[{ALT_TAGS[m.group(1)]}]" if m.group(1) in ALT_TAGS else "", s)
    s = _sub(res, "tags", "repeated tag", r"(\[(?:pause|laugh|breath)\])(?:\s*\[(?:pause|laugh|breath)\])+", r"\1", s)
    s = _sub(res, "tags", "tag at the end", r"\s*\[(?:pause|breath)\]\s*([.!?…]?)\s*$", r"\1", s)
    return " ".join(s.split())


def script(text: str, res: Result) -> str:
    def tr(m):
        word, out = m.group(0), []
        for i, c in enumerate(word):
            low, prev, nxt = c.lower(), word[i - 1].lower() if i else "", word[i + 1].lower() if i + 1 < len(word) else ""
            if low == "е" and (not prev or prev in CYR_VOWELS or prev in "ъь"):
                t = "ye"
            elif low == "ъ" and nxt in "еёюя" and prev and prev not in CYR_VOWELS:
                t = ""
            else:
                t = CYR.get(low, c)
            out.append(t.capitalize() if c.isupper() else t)
        return "".join(out)
    s = _sub(res, "script", "cyrillic", r"[Ѐ-ӿ]+", tr, text)
    if s != text:
        res.warnings.append("кириллица переведена в латиницу")
    return s


def terms(text: str, res: Result) -> str:
    s = _sub(res, "terms", "braces", r"\{([^{}]{1,40})\}",
             lambda m: _FOLDED.get(m.group(1).lower(), m.group(1)), text)
    s = _sub(res, "terms", "lexicon", _TERM_RE, lambda m: LEXICON.get(m.group(1), _FOLDED.get(m.group(1).lower())), s)
    s = _sub(res, "terms", "lexicon (any case)", _TERM_RE_I, lambda m: _FOLDED[m.group(1).lower()], s)
    s = _sub(res, "terms", "respelt stem", r"(?i)\b(" + "|".join(RESPELL) + r")(?=[a-z]*\b)",
             lambda m: RESPELL[m.group(1).lower()].capitalize() if m.group(1)[0].isupper() else RESPELL[m.group(1).lower()], s)

    def spell(m):
        word = m.group(0)
        res.warnings.append(f"неизвестное сокращение {word} прочитано по буквам")
        return "-".join(LETTERS_EN[c] for c in word)
    s = _sub(res, "terms", "unknown acronym spelt", r"(?<![A-Za-z'])[A-Z]{2,6}(?![A-Za-z'])", spell, s)
    for word in re.findall(r"[A-Za-z']+", re.sub(r"\[\w+\]", " ", s)):
        if re.search(r"w|c(?!h)|th", word.lower()) and word.lower() not in ("ch",):
            res.warnings.append(f"слово {word} похоже на иностранное и может прочитаться неверно")
    return s


def _phone_key(k: int) -> str:
    return "zqphone" + "".join(chr(97 + int(c)) for c in str(k)) + "qz"


def phone_group(d: str) -> str:
    from text_to_phoneme.tools.convert_phone_numbers_to_text import _convert_chunk_to_text
    return "nol " + phone_group(d[1:]) if len(d) > 1 and d[0] == "0" else _convert_chunk_to_text(d)


def numbers(text: str, res: Result) -> str:
    from text_to_phoneme.tools.convert_phone_numbers_to_text import UZBEK_COUNTRY_CODE, UZBEK_PLUS
    from textnorm import verbalize

    from textnorm import attach, say_number

    def dims(m):
        a, b = int(m.group(1)), int(m.group(2))
        unit = {"m": " metr", "sm": " santimetr", "santimetr": " santimetr", "mm": " millimetr", "km": " kilometr"}.get(m.group(3) or "", "")
        out = f"{attach(say_number(a), 'ga')} {say_number(b)}{unit}"
        res.changes.append(("numbers", "dimensions AxB", m.group(0), out))
        return out
    text = re.sub(r"\b(\d{1,4})\s?[x×]\s?(\d{1,4})(?:\s?(m|sm|santimetr|mm|km)\b)?", dims, text)

    def pair(d: str) -> str:
        return say_number(int(d)) if d[0] != "0" else "nol " + ("nol" if d[1] == "0" else say_number(int(d[1])))

    def card(m):
        out = ", ".join(pair(g[:2]) + " " + pair(g[2:]) for g in m.groups())
        res.changes.append(("numbers", "card number by groups", m.group(0), out))
        return out
    text = re.sub(r"\b(\d{4})[ -](\d{4})[ -](\d{4})[ -](\d{4})\b", card, text)
    out = []
    for sentence in re.split(r"(?<=[.!?…])\s+", text):
        if not re.search(r"\d|%|\$|\+\d", sentence):
            out.append(_bir_yuz(sentence))
            continue
        parts = re.split(r"(\[(?:pause|laugh|breath)\])", sentence)
        def say(p: str) -> str:
            phones = []

            def hide(m):
                cc = [f"{UZBEK_PLUS} {UZBEK_COUNTRY_CODE}" if m.group(1)[0] == "+" else UZBEK_COUNTRY_CODE] if m.group(1) else []
                said = ", ".join(cc + [phone_group(g) for g in m.group(2, 3, 4, 5)])
                suffix = m.group(6) or ""
                phones.append((m.group(0), attach(said, suffix[1:]) if suffix[:1] == " " else said + suffix))
                return _phone_key(len(phones) - 1)
            out = verbalize(re.sub(PHONE_SPACED, hide, p.strip()))
            out = out[:1].lower() + out[1:] if p.strip()[:1].islower() else out
            for k, (written, said) in enumerate(phones):
                out, n = re.subn(_phone_key(k), lambda m: said[:1].upper() + said[1:] if m.group(0)[0] == "Z" else said, out, flags=re.I)
                if n != 1:
                    raise ValueError(f"phone placeholder lost in normalization: {out!r}")
                res.changes.append(("numbers", "phone number by groups", written, said))
            return out
        try:
            spoken = "".join(p if re.fullmatch(r"\[\w+\]", p) or not p.strip() else (" " + say(p) + " ") for p in parts)
            spoken = " ".join(spoken.split())
            for old, new in (("sentyabr", "sentabr"), ("oktyabr", "oktabr")):
                spoken = spoken.replace(old, new)
            spoken = _bir_yuz(spoken)
            if spoken != sentence:
                res.changes.append(("numbers", "verbalise", sentence, spoken))
            out.append(spoken)
        except ValueError as error:
            res.warnings.append(f"числа не прочитаны: {error}")
            out.append(sentence)
    return " ".join(out)


def _bir_yuz(text: str) -> str:
    words = text.split(" ")
    for i, w in enumerate(words[:-1]):
        prev = words[i - 1].lower() if i and words[i - 1][-1:].isalpha() else ""
        nxt = re.sub(r"[^\w']", "", words[i + 1]).lower()
        if w.lower() == "yuz" and prev not in NUMBER_WORDS and any(nxt.startswith(x) for x in NUMBER_WORDS[1:18]):
            words[i] = ("Bir" if w[0] == "Y" else "bir") + " yuz"
    return " ".join(words)


def dialect(text: str, res: Result, register: str) -> str:
    if register != "conversational":
        return text
    parts = re.split(r"(\[(?:pause|laugh|breath)\])", text)
    out = []
    for p in parts:
        if re.fullmatch(r"\[\w+\]", p) or not p.strip():
            out.append(p)
            continue
        converted, changes = tashkent_dialect.convert(p, russian=False)
        for a, b, rules in changes:
            res.changes.append(("dialect", ", ".join(rules), a, b))
        out.append(converted)
    return " ".join(" ".join(out).split())


def final(text: str, res: Result) -> str:
    s = re.sub(r"\s+([.,!?;:…])", r"\1", text)
    s = re.sub(r"([.,!?;:…])(?=[A-Za-z])", r"\1 ", s)
    s = re.sub(r"\(\s*", "(", s)
    s = s.strip(" ,;:")
    s = re.sub(r"([.!?…]\s+(?:\[\w+\]\s+)?)([a-z])", lambda m: m.group(1) + m.group(2).upper(), s)
    s = re.sub(r",\s*,", ",", s)
    if s and s[0].islower():
        s = s[0].upper() + s[1:]
    if s and s[-1] not in ".!?…":
        s += "."
    bad = sorted({c for c in s if not ALLOWED_FINAL.match(c)})
    if re.search(r"\d", s):
        res.warnings.append("в тексте остались цифры")
    if bad:
        res.warnings.append("символы вне узбекской латиницы: " + " ".join(bad))
    return s


def normalize(text: str, register: str = "conversational") -> Result:
    res = Result(text=text)
    s = text
    for name, fn in (("clean", clean), ("tags", tags), ("script", script), ("terms", terms), ("numbers", numbers)):
        s = fn(s, res)
        res.stages.append((name, s))
    s = dialect(s, res, register)
    res.stages.append(("dialect", s))
    s = final(s, res)
    res.stages.append(("final", s))
    res.text = s
    return res


