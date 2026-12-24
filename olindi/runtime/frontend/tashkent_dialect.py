
from __future__ import annotations

import re
import sys

VOWELS = set("aeiouAEIOU")
WORD = re.compile(r"[A-Za-zʻʼ'’]+(?:-[A-Za-z]+)?")
PROGRESSIVE_END = {"man": "vomman", "san": "vossan", "ti": "votti", "miz": "vommiz", "siz": "vossiz",
                   "sizlar": "vossizlar", "tilar": "vottila"}
L_DROP_STEMS = {"kel", "qil", "bo'l", "ol"}
WORDS = {"hozir": "hozi", "menga": "manga", "senga": "sanga", "qanday": "qanaqa",
         "shunday": "shunaqa", "bunday": "bunaqa", "unday": "unaqa",
         "men": "man", "meni": "mani", "mening": "mani", "mendan": "mandan", "menda": "manda",
         "menimcha": "manimcha", "sen": "san", "seni": "sani", "sening": "sani", "sendan": "sandan",
         "kerak": "kere", "kelgan": "kegan", "ular": "ula", "qayerda": "qayoda",
         "allo": "alyo", "bizning": "bizi", "qo'ng'iroq": "qo'ng'iro", "aytavering": "etuvring",
         "kechirasiz": "kechiras"}
PHRASES = [(r"\bshuning uchun\b", "shunga"), (r"\bnima uchun\b", "nimaga"), (r"\bqanday yordam\b", "qando yordam")]
SHORT_STEMS = {"kel", "qil", "bo'l", "ol", "bor", "yoz", "kut", "ber", "tur", "ket", "ko'r", "top", "ayt", "et", "bil",
               "qayt", "yur", "kir", "chiq", "tush", "o'tir", "yet", "ich", "sot", "ayt", "tekshir", "eshit", "kuz"}
AS_STEMS = ("qil", "bil", "kel", "ol", "ber", "kut", "tur", "ko'r", "yoz", "top", "ket", "bor", "et")
NUMBER_WORDS = ("nol bir ikki uch to'rt to'r besh olti yetti sakkiz to'qqiz o'n yigirma o'ttiz qirq ellik oltmish yetmish "
                "sakson to'qson yuz ming million milliard").split()
TENS = ("yigirma", "o'ttiz", "qirq", "ellik", "oltmish", "yetmish", "sakson", "to'qson")
RUSSIAN_PHRASES = [(r"\bmuddatli to'lov", "rassrochka"), (r"\byetkazib berish", "dostavka")]
RUSSIAN_STEMS = {"chegirma": "skidka", "manzil": "adres", "havola": "ssilka", "ariza": "zayavka", "to'lov": "oplata"}
KEEP_UZBEK = [(r"to'lov", r"havola|bo'lim"), ]
KEEP_BEFORE = {"kerak": "edi"}
CONVERB_NEXT = ("kel", "bor", "ket", "ko'r", "chiq")


def ends_vowel(stem: str) -> bool:
    return stem[-1:] in VOWELS


def adapt_suffix(suffix: str, from_vowel: bool, to_vowel: bool) -> str:
    if from_vowel == to_vowel or not suffix:
        return suffix
    if from_vowel and not to_vowel:
        for a, b in (("ngiz", "ingiz"), ("ng", "ing"), ("si", "i"), ("m", "im")):
            if suffix.startswith(a) and not suffix.startswith("ni"):
                return b + suffix[len(a):]
        return suffix
    for a, b in (("ingiz", "ngiz"), ("ing", "ng"), ("im", "m"), ("i", "si")):
        if suffix.startswith(a):
            return b + suffix[len(a):]
    return suffix


def l_drop(stem: str) -> str:
    return stem[:-1] if stem.lower() in L_DROP_STEMS else stem


def convert_word(word: str, russian: bool) -> tuple[str, list[str]]:
    w, rules = word, []
    low = w.lower()
    if low in WORDS:
        return keep_case(word, WORDS[low]), ["words"]
    if low in NUMBER_WORDS:
        return word, []
    if russian:
        for stem, rus in RUSSIAN_STEMS.items():
            if low.startswith(stem):
                suffix = low[len(stem):]
                w = rus + adapt_suffix(suffix, ends_vowel(stem), ends_vowel(rus))
                low, rules = w, rules + ["russian"]
                break
    if low.startswith("ayt") and not low.startswith("ayts"):
        low = "et" + low[3:]
        rules.append("ayt->et")
    m = re.fullmatch(r"(.+?)(?:yap|moqda)(man|san|ti|miz|siz|sizlar|tilar)?(mi)?", low)
    if m and len(m.group(1)) >= 2 and not low.endswith("yapti-yu") and not m.group(1).endswith("ma"):
        stem, end, q = m.group(1), m.group(2) or "ti", m.group(3) or ""
        if end in PROGRESSIVE_END:
            low = l_drop(stem) + PROGRESSIVE_END[end] + q
            rules.append("verb")
    m = re.fullmatch(r"(.+?)yotgan(.*)", low)
    if m and "verb" not in rules and not re.search(r"ma(?:yotgan|yap)", low):
        stem = m.group(1)
        if stem.endswith("a") and stem[:-1] in SHORT_STEMS:
            stem = stem[:-1]
        low = l_drop(stem) + "votgan" + m.group(2)
        rules.append("verb")
    m = re.fullmatch(r"(.+l)ay(di|miz)(mi)?", low)
    if m and "verb" not in rules:
        low = m.group(1) + "i" + m.group(2) + (m.group(3) or "")
        rules.append("verb")
    m = re.fullmatch(r"(" + "|".join(AS_STEMS) + r")asiz", low)
    if m:
        low = m.group(1) + "as"
        rules.append("verb")
    if re.search(r"dingiz(mi|lar)?$", low):
        low = re.sub(r"dingiz((?:mi|lar)?)$", r"diz\1", low)
        rules.append("past2pl")
    m = re.fullmatch(r"(.+?[^aeiou'])ingiz(.*)", low)
    if m and low not in ("ingliz",) and "past2pl" not in rules:
        low = m.group(1) + "iz" + m.group(2)
        rules.append("poss2pl")
    m = re.fullmatch(r"(.{2,}?[^s])angiz(.*)", low)
    if m and "past2pl" not in rules and "poss2pl" not in rules:
        low = m.group(1) + "ez" + m.group(2)
        rules.append("poss2pl")
    m = re.fullmatch(r"(bo'l|qil)(s|m|g)(.*)", low) or re.fullmatch(r"(kel)(g)(.*)", low)
    if m:
        low = m.group(1)[:-1] + m.group(2) + m.group(3)
        rules.append("l-drop")
    if low != word.lower() or rules:
        return keep_case(word, low), rules
    return word, []


def keep_case(src: str, out: str) -> str:
    return out[:1].upper() + out[1:] if src[:1].isupper() else out


def convert(text: str, russian: bool = True) -> tuple[str, list[tuple[str, str, list[str]]]]:
    changes = []

    def phrase(pattern: str, repl: str, rule: str, s: str) -> str:
        def sub(m):
            out = keep_case(m.group(0), repl)
            changes.append((m.group(0), out, [rule]))
            return out
        return re.sub(pattern, sub, s, flags=re.IGNORECASE)

    s = text
    for pattern, repl in PHRASES:
        s = phrase(pattern, repl, "words", s)
    if russian:
        for pattern, repl in RUSSIAN_PHRASES:
            s = phrase(pattern, repl, "russian", s)
    def edi(m):
        first, rest = m.group(1), m.group(2)
        out = first + ("y" + rest[1:] if first.lower().endswith("chi") else rest[1:])
        changes.append((m.group(0), out, ["edi"]))
        return out
    s = re.sub(r"(?<![\w'’ʻʼ])([\w'’ʻʼ]*(?:gan|moqchi))\s+(edi\w*)\b", edi, s, flags=re.IGNORECASE)
    def olib(m):
        out = keep_case(m.group(1), "ob" if m.group(2).lower().startswith("bor") else "op") + m.group(2)
        changes.append((m.group(0), out, ["converb"]))
        return out
    s = re.sub(r"\b(olib)\s+((?:" + "|".join(CONVERB_NEXT) + r")\w*)", olib, s, flags=re.IGNORECASE)
    def yubor(m):
        word = m.group(1)
        stem = word[:-2] if word.lower().endswith("ib") else word[:-1]
        out = stem + "vor" + m.group(2)
        changes.append((m.group(0), out, ["converb"]))
        return out
    s = re.sub(r"\b(\w+?i?b)\s+yubor(\w*)", yubor, s, flags=re.IGNORECASE)
    for a, b in (("qilib", "qip"), ("bo'lib", "bo'p"), ("kelib", "kep")):
        s = phrase(r"\b" + a + r"\b", b, "converb", s)
    def olma(m):
        out = m.group(1) + "oma" + m.group(2)
        changes.append((m.group(0), out, ["verb"]))
        return out
    s = re.sub(r"\b(\w+?)a olma(\w*)", olma, s, flags=re.IGNORECASE)
    s = numbers(s, changes)

    def word_sub(m):
        if russian:
            before, after = m.string[:m.start()], m.string[m.end():]
            for stem, nxt in KEEP_UZBEK:
                if (re.match(stem, m.group(0), re.I) and re.match(r"\s+(?:" + nxt + ")", after, re.I)) or \
                   (re.match(nxt, m.group(0), re.I) and re.search(stem + r"\s+$", before, re.I)):
                    return m.group(0)
        low = m.group(0).lower()
        if low in KEEP_BEFORE and re.match(r"\s+" + KEEP_BEFORE[low] + r"\b", m.string[m.end():], re.I):
            return m.group(0)
        new, rules = convert_word(m.group(0), russian)
        if rules:
            changes.append((m.group(0), new, rules))
        return new
    s = WORD.sub(word_sub, s)
    return s, changes


def numbers(s: str, changes: list) -> str:
    def run(m):
        words = m.group(0).split()
        follow = re.match(r"\s+([\w']+)", m.string[m.end():])
        follow = follow.group(1) if follow and any(follow.group(1).lower().startswith(w) for w in NUMBER_WORDS) else ""
        out = []
        for i, w in enumerate(words):
            nxt = words[i + 1] if i + 1 < len(words) else follow
            low = w.lower()
            if low == "to'rt":
                w = keep_case(w, "to'ru" if nxt[:1].lower() in "aeiou" and nxt else "to'r")
            elif low == "qirq" and nxt[:1].lower() in "aeiou" and nxt:
                w = keep_case(w, "qir")
            elif low == "yuz" and i and words[i - 1].lower() == "bir" and nxt.lower() in TENS \
                    and not any(x.lower() in ("ming", "million", "milliard") for x in words[i + 1:]):
                w = keep_case(w, "yuzu")
            out.append(w)
        new = " ".join(out)
        if new != m.group(0):
            changes.append((m.group(0), new, ["numbers"]))
        return new
    alt = "|".join(re.escape(w) for w in sorted(NUMBER_WORDS, key=len, reverse=True))
    return re.sub(r"(?<![\w'])(?:" + alt + r")(?:\s+(?:" + alt + r"))*(?![\w'])", run, s, flags=re.IGNORECASE)


def russian_only(text: str) -> str:
    s = text
    for pattern, repl in RUSSIAN_PHRASES:
        s = re.sub(pattern, lambda m: keep_case(m.group(0), repl), s, flags=re.IGNORECASE)

    def sub(m):
        word, low = m.group(0), m.group(0).lower()
        for stem, rus in RUSSIAN_STEMS.items():
            if low.startswith(stem):
                return keep_case(word, rus + adapt_suffix(low[len(stem):], ends_vowel(stem), ends_vowel(rus)))
        return word
    return WORD.sub(sub, s)


