import re
from typing import List, Tuple

from text_to_phoneme.uzbek_orthography import normalize_uzbek_apostrophes
from text_to_phoneme.tools.convert_currency_to_text import convert_currency_to_text
from text_to_phoneme.tools.convert_date_time_to_text import convert_date_time_to_text
from text_to_phoneme.tools.full_normalize import full_normalize
from text_to_phoneme.tools.convert_non_roman_numbers_to_text import convert_non_roman_numbers_to_text
from text_to_phoneme.tools.split_text_numbers import split_text_numbers
from text_to_phoneme.tools.convert_phone_numbers_to_text import convert_phone_numbers_to_text
from text_to_phoneme.tools.convert_roman_numerals_to_text import convert_roman_numerals_to_text
from text_to_phoneme.tools.pronounce_links_and_emails import pronounce_links_and_emails
from text_to_phoneme.tools.convert_symbols_to_uzbek_text import convert_symbols_to_uzbek_text
from text_to_phoneme.tools.expand_uzbek_abbreviations import expand_uzbek_abbreviations
from text_to_phoneme.tools.spoken_lexicon import hide_terms, restore_terms
from text_to_phoneme.tools.spoken_prepass import (attach_suffix, convert_decimals, convert_identifiers,
                                                  convert_ranges_and_codes, convert_times)

ELLIPSIS_MARKER = "ELLIPSISMARKER"
HYPHEN_MARKER = "zqhyphenqz"

NUMBER_WORDS = ("nol bir ikki uch to'rt besh olti yetti sakkiz to'qqiz o'n yigirma o'ttiz qirq ellik oltmish "
                "yetmish sakson to'qson yuz ming million milliard yarim foiz").split()
_DETACHED_SUFFIX = re.compile(r"\b(" + "|".join(map(re.escape, NUMBER_WORDS)) +
                              r") (dagi|dan|da|gacha|ga|ning|ni|lardan|larda|lar|tadan|tasi|ta)(?![\w'])", re.IGNORECASE)


def _join_detached_suffix(match):
    word, suffix = match.group(1), match.group(2).lower()
    if word.lower() == "bir" and suffix.startswith("ta"):
        return word[:1] + "itta" + suffix[2:]
    return attach_suffix(word, suffix)


def text_normalization_for_tts(text: str) -> str:

    processed_text = normalize_uzbek_apostrophes(text)

    processed_text = re.sub(r"(?<=[\w'])\s*(?:\.{3,}|…)", f" {ELLIPSIS_MARKER} ", processed_text)
    processed_text, terms = hide_terms(processed_text)

    processed_text = convert_times(processed_text)
    processed_text = convert_phone_numbers_to_text(processed_text)
    processed_text = convert_date_time_to_text(processed_text)
    processed_text = convert_ranges_and_codes(processed_text)
    processed_text = convert_identifiers(processed_text)
    processed_text = convert_currency_to_text(processed_text)
    processed_text = expand_uzbek_abbreviations(processed_text)
    processed_text = convert_decimals(processed_text)
    processed_text = pronounce_links_and_emails(processed_text)
    processed_text = convert_symbols_to_uzbek_text(processed_text)
    processed_text = split_text_numbers(processed_text)
    processed_text = convert_roman_numerals_to_text(processed_text)
    processed_text = convert_non_roman_numbers_to_text(processed_text)

    processed_text = re.sub(r"(?<=[A-Za-z'])-(?=[A-Za-z])", HYPHEN_MARKER, processed_text)
    processed_text = full_normalize(processed_text)
    processed_text = processed_text.replace(HYPHEN_MARKER, "-")
    processed_text = re.sub(rf"\s*{ELLIPSIS_MARKER}", "...", processed_text)
    processed_text = _DETACHED_SUFFIX.sub(_join_detached_suffix, processed_text)
    processed_text = restore_terms(processed_text, terms)

    return processed_text


