
import re

from text_to_phoneme.tools.convert_non_roman_numbers_to_text import number_to_ordinal_uz, number_to_words_uz

CASE_SUFFIXES = ("gacha", "lardan", "larda", "dagi", "dan", "da", "ga", "ning", "ni", "lar")
_SUFFIX_RE = "|".join(CASE_SUFFIXES)
_CURRENCY_AFTER = re.compile(r"\s*(so'm|sum|dollar|yevro|rubl|uzs|usd|eur)\b", re.IGNORECASE)


def say_number(value):
    return number_to_words_uz(int(value)) if int(value) else "nol"


def attach_suffix(words, suffix):
    if not suffix:
        return words
    suffix = suffix.lower()
    if suffix.startswith("g") and words[-1] in "kq":
        suffix = words[-1] + suffix[1:]
    return words + suffix


def connective_u(words):
    return words + ("yu" if words[-1] in "aeiou" else "u")


def say_time(hour, minute, second=None, after_soat=True):
    if hour == 0 and minute == 0 and not second:
        return "nol nol"
    words = say_number(hour)
    if minute:
        words += f" nol {say_number(minute)}" if minute < 10 else f" {say_number(minute)}"
    if second:
        words += f" {say_number(second)}"
    return words


def _after_soat(match):
    return bool(re.search(r"\bsoat\s*$", match.string[:match.start()], flags=re.IGNORECASE))


def _time_match_to_text(match, suffix_group):
    hour, minute = int(match.group("h")), int(match.group("m"))
    second = int(match.group("s")) if match.group("s") else None
    if hour > 24 or minute > 59 or (second is not None and second > 59):
        return match.group(0)
    return attach_suffix(say_time(hour, minute, second, _after_soat(match)), match.group(suffix_group) or "")


def convert_times(text):
    time = r"(?P<h{n}>\d{{1,2}}):(?P<m{n}>\d{{2}})"
    range_re = re.compile(rf"(?<![\d:]){time.format(n=1)}\s*[-–]\s*{time.format(n=2)}(?![\d:])")

    def replace_range(match):
        h1, m1, h2, m2 = (int(match.group(g)) for g in ("h1", "m1", "h2", "m2"))
        if max(h1, h2) > 24 or max(m1, m2) > 59:
            return match.group(0)
        soat = _after_soat(match)
        return f"{attach_suffix(say_time(h1, m1, after_soat=soat), 'dan')} " \
               f"{attach_suffix(say_time(h2, m2, after_soat=soat), 'gacha')}"

    text = range_re.sub(replace_range, text)
    single_re = re.compile(
        rf"(?<![\d:.])(?P<h>\d{{1,2}}):(?P<m>\d{{2}})(?::(?P<s>\d{{2}}))?(?![\d:])(?:[\s-]?(?P<suffix>{_SUFFIX_RE})\b)?",
        flags=re.IGNORECASE)
    return single_re.sub(lambda match: _time_match_to_text(match, "suffix"), text)


def convert_decimals(text):
    text = re.sub(r"(?<![\d.,])(\d+),(\d{1,2})(?![\d,]|\.\d)", r"\1.\2", text)

    def half(match):
        whole = int(match.group(1))
        return "yarim" if whole == 0 else f"{say_number(whole)} yarim"

    return re.sub(r"(?<![\d.,])(\d+)\.5(?![\d]|\.\d)", half, text)


def convert_ranges_and_codes(text):
    if "=" in text:
        return text
    range_re = re.compile(
        rf"(?<![\d.,:/-])(\d{{1,3}})\s?[-–]\s?(\d{{1,3}})(?![\d.,:/])(?:[\s-]?(?P<ord>inchi|nchi|chi)\b"
        rf"|[\s-]?(?P<suffix>{_SUFFIX_RE}|ta)\b|-(?=[A-Za-z']))?", flags=re.IGNORECASE)

    def replace_range(match):
        first, second = int(match.group(1)), int(match.group(2))
        if first >= second:
            return match.group(0)
        if match.group("ord") or match.group(0).endswith("-"):
            tail = " " if match.group(0).endswith("-") else ""
            return f"{number_to_ordinal_uz(str(first))}-{number_to_ordinal_uz(str(second))}{tail}"
        return f"{say_number(first)}-{attach_suffix(say_number(second), match.group('suffix') or '')}"

    text = range_re.sub(replace_range, text)
    text = re.sub(r"(?<=\d)\s?[-–/]\s?(?=\d)", ", ", text)
    text = re.sub(r"(?<=[A-Za-z])-(?=\d)", " ", text)
    return text


def convert_identifiers(text):
    def replace(match):
        digits = match.group(0)
        if _CURRENCY_AFTER.match(match.string, match.end()) or len(digits) > 12:
            return digits
        groups, rest = [digits[:3]], digits[3:]
        while rest:
            take = 3 if len(rest) == 3 else 2
            groups.append(rest[:take])
            rest = rest[take:]
        spoken = [" ".join(say_number(c) for c in g) if g.startswith("0") else say_number(g) for g in groups]
        space = " " if match.start() and match.string[match.start() - 1].isalpha() else ""
        return space + ", ".join(spoken)

    return re.sub(r"(?<![+\d])\d{7,}(?!\d)", replace, text)
