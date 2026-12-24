import re
from datetime import datetime

UZBEK_UNITS_DATE = {0: "", 1: "bir", 2: "ikki", 3: "uch", 4: "toʻrt", 5: "besh", 6: "olti", 7: "yetti", 8: "sakkiz",
                    9: "toʻqqiz"}
UZBEK_TENS_DATE = {1: "oʻn", 2: "yigirma", 3: "oʻttiz", 4: "qirq", 5: "ellik", 6: "oltmish", 7: "yetmish", 8: "sakson",
                   9: "toʻqson"}
UZBEK_MONTHS_OUTPUT = {1: "yanvar", 2: "fevral", 3: "mart", 4: "aprel", 5: "may", 6: "iyun", 7: "iyul", 8: "avgust",
                       9: "sentyabr", 10: "oktyabr", 11: "noyabr", 12: "dekabr"}
UZBEK_DAY_ORDINALS = {1: "birinchi", 2: "ikkinchi", 3: "uchinchi", 4: "toʻrtinchi", 5: "beshinchi", 6: "oltinchi",
                      7: "yettinchi", 8: "sakkizinchi", 9: "toʻqqizinchi", 10: "oʻninchi", 11: "oʻn birinchi",
                      12: "oʻn ikkinchi", 13: "oʻn uchinchi", 14: "oʻn toʻrtinchi", 15: "oʻn beshinchi",
                      16: "oʻn oltinchi", 17: "oʻn yettinchi", 18: "oʻn sakkizinchi", 19: "oʻn toʻqqizinchi",
                      20: "yigirmanchi", 21: "yigirma birinchi", 22: "yigirma ikkinchi", 23: "yigirma uchinchi",
                      24: "yigirma toʻrtinchi", 25: "yigirma beshinchi", 26: "yigirma oltinchi",
                      27: "yigirma yettinchi", 28: "yigirma sakkizinchi", 29: "yigirma toʻqqizinchi", 30: "oʻttizinchi",
                      31: "oʻttiz birinchi"}
UZBEK_YEAR_PART_ORDINALS = {"bir": "birinchi", "ikki": "ikkinchi", "uch": "uchinchi", "toʻrt": "toʻrtinchi",
                            "besh": "beshinchi", "olti": "oltinchi", "yetti": "yettinchi", "sakkiz": "sakkizinchi",
                            "toʻqqiz": "toʻqqizinchi", "oʻn": "oʻninchi", "yigirma": "yigirmanchi",
                            "oʻttiz": "oʻttizinchi", "qirq": "qirqinchi", "ellik": "ellikinchi",
                            "oltmish": "oltmishinchi", "yetmish": "yetmishinchi", "sakson": "saksoninchi",
                            "toʻqson": "toʻqsoninchi", "yuz": "yuzinchi", "ming": "minginchi"}
UZBEK_MONTH_NAMES_INPUT_MAP = {"yanvar": 1, "fevral": 2, "mart": 3, "aprel": 4, "may": 5, "iyun": 6, "iyul": 7,
                               "avgust": 8, "sentyabr": 9, "oktyabr": 10, "noyabr": 11, "dekabr": 12}
UZBEK_MONTH_ABBREVIATIONS_INPUT_MAP = {"yan": 1, "fev": 2, "mar": 3, "apr": 4, "iyn": 6, "iyl": 7, "avg": 8, "sen": 9,
                                       "okt": 10, "noy": 11, "dek": 12, "may": 5}

UZBEK_COMMON_ATTACHING_SUFFIXES = sorted(["ning", "ga", "da", "dan", "ni", "cha"], key=len, reverse=True)

all_unique_uz_months = sorted(
    list(set(list(UZBEK_MONTH_NAMES_INPUT_MAP.keys()) + list(UZBEK_MONTH_ABBREVIATIONS_INPUT_MAP.keys()))), key=len,
    reverse=True)
_ALL_UZ_MONTH_OPTIONS_FOR_REGEX = [name + r"\.?" for name in all_unique_uz_months]
_UZ_MONTHS_MASTER_REGEX_PART = r"(?:" + "|".join(_ALL_UZ_MONTH_OPTIONS_FOR_REGEX) + r")"
DATE_FORMATS_TO_TRY = ["%d/%m/%Y", "%d-%m-%Y", "%d.%m.%Y", "%d/%m/%y", "%d-%m-%y", "%d.%m.%y", "%m/%d/%Y", "%m-%d-%Y",
                       "%m.%d.%Y", "%m/%d/%y", "%m-%d-%y", "%m.%d.%y", "%Y/%m/%d", "%Y-%m-%d", "%Y.%m.%d", "%d %b %Y",
                       "%d %B %Y", "%d %b %y", "%d %B %y", "%b %d, %Y", "%B %d, %Y", "%b %d %Y", "%B %d %Y",
                       "%b %d, %y", "%B %d, %y", "%b %d %y", "%B %d %y", "%Y %b %d", "%Y %B %d", "%d-%m-%Y_custom"]
_EN_MONTHS_SHORT_LIST = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]

UZBEK_UNITS_TIME = ["", "bir", "ikki", "uch", "to'rt", "besh", "olti", "yetti", "sakkiz", "to'qqiz"]
UZBEK_TENS_TIME = ["", "o'n", "yigirma", "o'ttiz", "qirq", "ellik", "oltmish", "yetmish", "sakson", "to'qson"]
VOWELS_UZBEK = ['a', 'e', 'i', 'o', 'u', 'oʻ']


def number_to_uzbek_text_time(n: int) -> str:
    if not 0 <= n <= 59:
        raise ValueError("Number for time conversion out of range (0-59)")
    if n == 0:
        return "nol"
    elif n < 10:
        return UZBEK_UNITS_TIME[n]
    elif n < 20:
        return UZBEK_TENS_TIME[1] + (" " + UZBEK_UNITS_TIME[n % 10] if n % 10 != 0 else "")
    else:
        tens_digit = n // 10
        units_digit = n % 10
        if units_digit == 0:
            return UZBEK_TENS_TIME[tens_digit]
        else:
            return UZBEK_TENS_TIME[tens_digit] + " " + UZBEK_UNITS_TIME[units_digit]


def time_to_uzbek_text(time_str: str) -> str:
    if not re.fullmatch(r'\d{2}:\d{2}', time_str):
        return time_str
    parts = time_str.split(':')
    hours_str, minutes_str = parts[0], parts[1]
    try:
        hours = int(hours_str)
        minutes = int(minutes_str)
    except ValueError:
        return time_str
    if not (0 <= hours <= 23 and 0 <= minutes <= 59): return time_str

    hours_text = number_to_uzbek_text_time(hours)

    connector = "u"
    if hours_text and hours_text[-1].lower() in VOWELS_UZBEK:
        connector = "yu"
    elif hours_text and hours_text[-2:].lower() == "o'":
        if hours_text == "to'rt":
            connector = "u"

    if minutes == 0:
        minutes_text = "nol nol"
    else:
        minutes_text = number_to_uzbek_text_time(minutes)

    return f"{hours_text} {connector} {minutes_text}"


def _num_to_uzbek_words_lt_1000(n):
    if n >= 1000 or n < 0: raise ValueError("Num out of range (0-999)")
    if n == 0: return []
    parts = []
    if n >= 100:
        if n // 100 != 1: parts.append(UZBEK_UNITS_DATE[n // 100])
        parts.append("yuz"); n %= 100
    if n >= 10: parts.append(UZBEK_TENS_DATE[n // 10]); n %= 10
    if n > 0: parts.append(UZBEK_UNITS_DATE[n])
    return [p for p in parts if p]


def _year_to_uzbek_cardinal_words(year):
    if not (0 <= year <= 9999): raise ValueError("Year out of range (0-9999)")
    if year == 0: return ["nol"]
    parts = []
    if year >= 1000: parts.append(UZBEK_UNITS_DATE[year // 1000]); parts.append("ming"); year %= 1000
    if year > 0: parts.extend(_num_to_uzbek_words_lt_1000(year))
    return [p for p in parts if p]


def _get_uzbek_year_ordinal_text(year_val):
    if year_val == 0: return "nolinchi yil"
    cardinal_words = _year_to_uzbek_cardinal_words(year_val)
    if not cardinal_words: raise ValueError(f"Could not convert year {year_val} to cardinal.")
    last_word = cardinal_words[-1]
    if last_word in UZBEK_YEAR_PART_ORDINALS:
        ordinal_last_word = UZBEK_YEAR_PART_ORDINALS[last_word]
    else:
        ends_with_vowel = any(last_word.endswith(v) for v in VOWELS_UZBEK)
        if not ends_with_vowel and last_word:
            if last_word[-1] in ('a', 'e', 'i', 'o', 'u'):
                if not (last_word.endswith("o") and len(last_word) > 1 and last_word[-2] == "'"):
                    ends_with_vowel = True

        if ends_with_vowel:
            ordinal_last_word = last_word + "nchi"
        else:
            ordinal_last_word = last_word + "inchi"
    year_text = " ".join(cardinal_words[:-1] + [ordinal_last_word]) if len(cardinal_words) > 0 else ordinal_last_word
    return year_text + " yil"


def date_to_uzbek_text(date_str_input, is_pre_processed_uzbek=False, year_first=False):
    parsed_date = None
    original_input_for_error = date_str_input
    if is_pre_processed_uzbek:
        try:
            parsed_date = datetime.strptime(date_str_input, "%d-%m-%Y")
        except ValueError as e:
            raise ValueError(f"Pre-processed Uzbek date '{date_str_input}' parse error: {e}")
    else:
        temp_date_str = date_str_input
        for en_abbr in _EN_MONTHS_SHORT_LIST:
            temp_date_str = re.sub(r"(\b" + re.escape(en_abbr) + r")\.(?!\w)", r"\1", temp_date_str,
                                   flags=re.IGNORECASE)

        for fmt in DATE_FORMATS_TO_TRY:
            if "_custom" in fmt: continue
            try:
                current_input_str_to_parse = temp_date_str if ("%b" in fmt or "%B" in fmt) else date_str_input
                parsed_date = datetime.strptime(current_input_str_to_parse, fmt)
                break
            except ValueError:
                continue
    if parsed_date is None: raise ValueError(f"Date string '{original_input_for_error}' could not be parsed.")
    day, month, year = parsed_date.day, parsed_date.month, parsed_date.year
    uzbek_year_str = _get_uzbek_year_ordinal_text(year)
    if day not in UZBEK_DAY_ORDINALS: raise ValueError(f"Day {day} not supported.")
    uzbek_day_str = UZBEK_DAY_ORDINALS[day]
    if month not in UZBEK_MONTHS_OUTPUT: raise ValueError(f"Month {month} not supported.")
    uzbek_month_str = UZBEK_MONTHS_OUTPUT[month]
    if year_first:
        return f"{uzbek_year_str} {uzbek_day_str} {uzbek_month_str}"
    return f"{uzbek_day_str} {uzbek_month_str} {uzbek_year_str}"


def _normalize_year(year_str):
    if len(year_str) == 2:
        y = int(year_str)
        current_year_short = datetime.now().year % 100
        if y > current_year_short + 20 and y <= 99:
            return str(1900 + y)
        else:
            return str(2000 + y)
    return year_str


_YEAR_DIGITS_FLEXIBLE = r"\b(?:[12]\d{3}|\d{2})\b"
_YEAR_DIGITS_STRICT_YYYY = r"\b(?:[12]\d{3})\b"
_DAY_DIGITS = r"\b(?:0?[1-9]|[12]\d|3[01])\b"
_EN_MONTHS_SHORT_PATTERN_LIST = [m + r"\.?" for m in _EN_MONTHS_SHORT_LIST]
_EN_MONTHS_SHORT_REGEX = r"(?:" + "|".join(_EN_MONTHS_SHORT_PATTERN_LIST) + r")"
_EN_MONTHS_LONG = r"(?:January|February|March|April|May|June|July|August|September|October|November|December)"
_EN_MONTHS_ANY = f"(?:{_EN_MONTHS_LONG}|{_EN_MONTHS_SHORT_REGEX})"

_P_D_UZ_MONTH_Y_STR = r"(?P<day>" + _DAY_DIGITS + r")\s+(?P<month_raw>" + _UZ_MONTHS_MASTER_REGEX_PART + r")(?:\s*,\s*)?\s+(?P<year>" + _YEAR_DIGITS_FLEXIBLE + r")"
_P_UZ_MONTH_D_Y_STR = r"(?P<month_raw>" + _UZ_MONTHS_MASTER_REGEX_PART + r")\s+(?P<day>" + _DAY_DIGITS + r")(?:\s*,\s*)?\s+(?P<year>" + _YEAR_DIGITS_FLEXIBLE + r")"
_P_Y_UZ_MONTH_D_STR = r"(?P<year>" + _YEAR_DIGITS_STRICT_YYYY + r")\s+(?P<month_raw>" + _UZ_MONTHS_MASTER_REGEX_PART + r")\s+(?P<day>" + _DAY_DIGITS + r")"
_P_D_EN_MONTH_Y_STR = r"(?P<day>" + _DAY_DIGITS + r")\s+(?P<month_raw>" + _EN_MONTHS_ANY + r")(?:\s*,\s*)?\s+(?P<year>" + _YEAR_DIGITS_FLEXIBLE + r")"
_P_EN_MONTH_D_Y_STR = r"(?P<month_raw>" + _EN_MONTHS_ANY + r")\s+(?P<day>" + _DAY_DIGITS + r")(?:\s*,\s*)?\s+(?P<year>" + _YEAR_DIGITS_FLEXIBLE + r")"
_P_Y_EN_MONTH_D_STR = r"(?P<year>" + _YEAR_DIGITS_STRICT_YYYY + r")\s+(?P<month_raw>" + _EN_MONTHS_ANY + r")\s+(?P<day>" + _DAY_DIGITS + r")"
_YEAR_DIGITS_FLEXIBLE_NO_B = r"(?:[12]\d{3}|\d{2})"
_YEAR_DIGITS_STRICT_YYYY_NO_B = r"(?:[12]\d{3})"
_DAY_DIGITS_NO_B = r"(?:0?[1-9]|[12]\d|3[01])"
_MONTH_DIGITS_NO_B = r"(?:0?[1-9]|1[0-2])"
_P_Y_M_D_NUMERIC_STR = r"\b(?P<year>" + _YEAR_DIGITS_STRICT_YYYY_NO_B + r")[-/.](?P<month_num>" + _MONTH_DIGITS_NO_B + r")[-/.](?P<day_num>" + _DAY_DIGITS_NO_B + r")\b"
_P_D_M_Y_NUMERIC_STR = r"\b(?P<part1>" + _DAY_DIGITS_NO_B + r")[-/.](?P<part2>" + _MONTH_DIGITS_NO_B + r")[-/.](?P<year>" + _YEAR_DIGITS_FLEXIBLE_NO_B + r")\b"
_P_TIME_STR = r"\b(?P<hours>\d{2}):(?P<minutes>\d{2})\b"

PATTERNS_TO_TRY_ORDERED = [
    {"name": "D_UZM_Y", "type": "uzbek_month", "regex": re.compile(_P_D_UZ_MONTH_Y_STR, re.IGNORECASE)},
    {"name": "UZM_D_Y", "type": "uzbek_month", "regex": re.compile(_P_UZ_MONTH_D_Y_STR, re.IGNORECASE)},
    {"name": "Y_UZM_D", "type": "uzbek_month", "regex": re.compile(_P_Y_UZ_MONTH_D_STR, re.IGNORECASE)},
    {"name": "D_ENM_Y", "type": "english_month", "regex": re.compile(_P_D_EN_MONTH_Y_STR, re.IGNORECASE)},
    {"name": "ENM_D_Y", "type": "english_month", "regex": re.compile(_P_EN_MONTH_D_Y_STR, re.IGNORECASE)},
    {"name": "Y_ENM_D", "type": "english_month", "regex": re.compile(_P_Y_EN_MONTH_D_STR, re.IGNORECASE)},
    {"name": "YMD_NUM", "type": "numeric_ymd", "regex": re.compile(_P_Y_M_D_NUMERIC_STR, re.IGNORECASE)},
    {"name": "DMY_MDY_NUM", "type": "numeric_dmy_mdy", "regex": re.compile(_P_D_M_Y_NUMERIC_STR, re.IGNORECASE)},
    {"name": "TIME_HHMM", "type": "time_hhmm", "regex": re.compile(_P_TIME_STR)}
]


def _convert_match_to_uzbek(match_obj, p_info):
    original_match_str = match_obj.group(0)
    pattern_name = p_info["name"]
    pattern_type = p_info["type"]

    try:
        if pattern_type == "uzbek_month":
            day_str = match_obj.group("day")
            month_raw = match_obj.group("month_raw")
            year_str = _normalize_year(match_obj.group("year"))
            month_cleaned = month_raw.lower().rstrip('.')
            month_number = UZBEK_MONTH_NAMES_INPUT_MAP.get(month_cleaned) or \
                           UZBEK_MONTH_ABBREVIATIONS_INPUT_MAP.get(month_cleaned)
            if month_number and day_str and year_str:
                std_date = f"{int(day_str):02d}-{month_number:02d}-{year_str}"
                return date_to_uzbek_text(std_date, is_pre_processed_uzbek=True,
                                          year_first=pattern_name.startswith("Y_"))
            else:
                return original_match_str
        elif pattern_type == "english_month":
            return date_to_uzbek_text(original_match_str)
        elif pattern_type == "numeric_ymd":
            year_str = match_obj.group("year")
            month_str = match_obj.group("month_num")
            day_str = match_obj.group("day_num")
            std_date = f"{int(day_str):02d}-{int(month_str):02d}-{year_str}"
            return date_to_uzbek_text(std_date, is_pre_processed_uzbek=True, year_first=True)
        elif pattern_type == "numeric_dmy_mdy":
            return date_to_uzbek_text(original_match_str)
        elif pattern_type == "time_hhmm":
            return time_to_uzbek_text(original_match_str)

    except ValueError:
        return original_match_str
    except Exception as e:
        return original_match_str
    return original_match_str


def convert_date_time_to_text(full_text):
    found_items = []
    for i, p_info in enumerate(PATTERNS_TO_TRY_ORDERED):
        for match in p_info["regex"].finditer(full_text):
            found_items.append({
                "start": match.start(),
                "end": match.end(),
                "match_obj": match,
                "p_info": p_info,
                "text": match.group(0),
                "priority": i
            })
    if not found_items: return full_text

    found_items.sort(key=lambda x: (x["start"], -(x["end"] - x["start"]), x["priority"]))

    final_replacements = []
    current_coverage_end = -1
    for item_info in found_items:
        if item_info["start"] >= current_coverage_end:
            final_replacements.append(item_info)
            current_coverage_end = item_info["end"]

    result_parts = []
    current_text_pos = 0
    for item_info in final_replacements:
        result_parts.append(full_text[current_text_pos:item_info["start"]])

        original_matched_text_segment = item_info["text"]
        converted_text = _convert_match_to_uzbek(item_info["match_obj"], item_info["p_info"])

        current_processed_text_end_pos = item_info["end"]

        was_successfully_converted = (converted_text != original_matched_text_segment)

        if was_successfully_converted:
            cursor_for_suffix_check = item_info["end"]
            has_space_before_suffix = False
            if cursor_for_suffix_check < len(full_text) and full_text[cursor_for_suffix_check] == ' ':
                has_space_before_suffix = True

            suffix_start_pos_in_full_text = cursor_for_suffix_check + (1 if has_space_before_suffix else 0)

            for suffix_candidate in UZBEK_COMMON_ATTACHING_SUFFIXES:
                if full_text.startswith(suffix_candidate, suffix_start_pos_in_full_text):
                    idx_after_suffix_candidate_in_full_text = suffix_start_pos_in_full_text + len(suffix_candidate)

                    is_standalone_suffix_token = (
                            idx_after_suffix_candidate_in_full_text == len(full_text) or
                            (idx_after_suffix_candidate_in_full_text < len(full_text) and
                             not full_text[idx_after_suffix_candidate_in_full_text].isalnum())
                    )

                    if is_standalone_suffix_token:
                        if converted_text:
                            text_parts = converted_text.rsplit(' ', 1)
                            if len(text_parts) > 1:
                                head, tail = text_parts
                                converted_text = f"{head} {tail}{suffix_candidate}"
                            else:
                                converted_text = f"{text_parts[0]}{suffix_candidate}"

                            current_processed_text_end_pos = idx_after_suffix_candidate_in_full_text
                        break

        result_parts.append(converted_text)
        current_text_pos = current_processed_text_end_pos

    result_parts.append(full_text[current_text_pos:])
    return "".join(result_parts)


