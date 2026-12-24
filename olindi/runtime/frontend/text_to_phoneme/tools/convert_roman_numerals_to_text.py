import re

ASR_KEYWORDS = {
    "asr", "asri", "asrim", "asring", "asrimiz", "asringiz", "asrlari",
    "asrga", "asrda", "asrdan", "asrning", "asrlarga", "asrlarda",
    "asrlardan", "asrlarning", "asrlarimiz", "asrlaringiz",
    "asrgacha", "asrdayoq", "asrlab", "asrdagi"
}
ORDINAL_KEYWORDS_GENERAL_BASES = {
    "bob", "modda", "band", "qism", "sinf", "guruh", "bosqich",
    "daraja", "sahifa", "bet", "jild", "nashr", "versiya",
    "yil", "qirol",
}


def _number_to_words_uz_small(n):
    if n < 0 or n > 999: return str(n)
    units = ["", "bir", "ikki", "uch", "to'rt", "besh", "olti", "yetti", "sakkiz", "to'qqiz"]
    tens = ["", "o'n", "yigirma", "o'ttiz", "qirq", "ellik", "oltmish", "yetmish", "sakson", "to'qson"]
    if n == 0: return "nol"
    parts = []
    if n >= 100:
        hundreds_digit = n // 100
        if hundreds_digit == 1:
            parts.append("yuz")
        else:
            parts.extend([units[hundreds_digit], "yuz"])
        n %= 100
    if n >= 10:
        parts.append(tens[n // 10])
        n %= 10
    if n > 0: parts.append(units[n])
    return " ".join(filter(None, parts))


def number_to_words_uz_for_roman(n_int_positive):
    if not isinstance(n_int_positive, int) or n_int_positive < 0:
        return str(n_int_positive)

    if n_int_positive == 0: return "nol"

    parts_int = []
    scales_int = [(10 ** 12, "trillion"), (10 ** 9, "milliard"), (10 ** 6, "million"), (1000, "ming")]
    special_cases_int = {val: name for val, name in scales_int}

    if n_int_positive in special_cases_int and n_int_positive >= 1000:
        return special_cases_int[n_int_positive]

    current_n_int = n_int_positive
    for scale_value, scale_name in scales_int:
        if current_n_int >= scale_value:
            count = current_n_int // scale_value
            word_for_count = number_to_words_uz_for_roman(count)
            parts_int.append(word_for_count)
            parts_int.append(scale_name)
            current_n_int %= scale_value
            if current_n_int == 0: break
    if current_n_int > 0:
        small_part_words_int = _number_to_words_uz_small(current_n_int)
        if small_part_words_int: parts_int.append(small_part_words_int)

    return " ".join(filter(None, parts_int)).strip()


def _get_ordinal_suffix_uz(word_for_suffix):
    if not word_for_suffix: return ""
    vowels = "aeiou"
    return "nchi" if word_for_suffix[-1].lower() in vowels else "inchi"


def number_to_ordinal_uz_for_roman(n_int_positive, append_suffix_directly=True):
    if not isinstance(n_int_positive, int) or n_int_positive < 0:
        return str(n_int_positive)
    if n_int_positive == 0:
        base_word = "nol"
        return base_word + "inchi" if append_suffix_directly else base_word

    cardinal_word_full = number_to_words_uz_for_roman(n_int_positive)
    if not cardinal_word_full or (n_int_positive != 0 and cardinal_word_full == "nol"):
        return str(n_int_positive)
    if not append_suffix_directly: return cardinal_word_full
    if not cardinal_word_full.strip(): return str(n_int_positive)

    last_word_component = cardinal_word_full.split()[-1]
    suffix = _get_ordinal_suffix_uz(last_word_component)
    return cardinal_word_full + suffix


def roman_to_int(s_upper):
    roman_map = {'I': 1, 'V': 5, 'X': 10, 'L': 50, 'C': 100, 'D': 500, 'M': 1000}
    int_val, prev_val = 0, 0
    for char_s in reversed(s_upper):
        val = roman_map.get(char_s)
        if not val: return None
        int_val += val if val >= prev_val else -val
        prev_val = val
    return int_val


def _has_ordinal_context(following_text):
    word_match = re.match(r"([^\s\W\d_']+)", following_text)
    if not word_match:
        return False
    word = word_match.group(1).lower()
    if word in ASR_KEYWORDS or re.fullmatch(r'(inchi|nchi|chi)', word):
        return True
    return any(word.startswith(base) for base in ORDINAL_KEYWORDS_GENERAL_BASES)


def convert_roman_numerals_to_text(text_input):
    text = str(text_input)

    roman_hyphen_inner_pattern = r'(M{0,3}(?:CM|CD|D?C{0,3})(?:XC|XL|L?X{0,3})(?:IX|IV|V?I{0,3}))'
    roman_ordinal_hyphen_pattern = re.compile(r"(?<![\w'])(?=[MDCLXVI])" + roman_hyphen_inner_pattern + r'-')

    processed_parts_rh = []
    last_idx_rh = 0
    for match_rh in re.finditer(roman_ordinal_hyphen_pattern, text):
        roman_part = match_rh.group(1)
        start_rh, hyphen_end_rh = match_rh.span()

        processed_parts_rh.append(text[last_idx_rh:start_rh])
        num_val = roman_to_int(roman_part.upper())
        if len(roman_part) == 1 and not _has_ordinal_context(text[hyphen_end_rh:]):
            num_val = None

        if num_val is not None and num_val > 0:
            try:
                ordinal_word = number_to_ordinal_uz_for_roman(num_val, append_suffix_directly=True)
                processed_parts_rh.append(ordinal_word)

                current_pos_after_hyphen = hyphen_end_rh
                suffix_matched_len = 0
                suffix_pattern = r'(inchi|nchi|chi)(?![a-zA-Z])'
                suffix_match = re.match(suffix_pattern, text[current_pos_after_hyphen:], re.IGNORECASE)
                if suffix_match:
                    suffix_matched_len = len(suffix_match.group(1))

                final_idx_for_this_construct = hyphen_end_rh + suffix_matched_len

                if final_idx_for_this_construct < len(text) and \
                        text[final_idx_for_this_construct].isalnum() and \
                        not text[final_idx_for_this_construct].isspace():
                    processed_parts_rh.append(" ")

                last_idx_rh = final_idx_for_this_construct

            except Exception:
                processed_parts_rh.append(match_rh.group(0))
                last_idx_rh = hyphen_end_rh
        else:
            processed_parts_rh.append(match_rh.group(0))
            last_idx_rh = hyphen_end_rh
    processed_parts_rh.append(text[last_idx_rh:])
    text = "".join(processed_parts_rh)

    roman_pattern_core_UPPERCASE = r'M{0,3}(?:CM|CD|D?C{0,3})(?:XC|XL|L?X{0,3})(?:IX|IV|V?I{0,3})'
    general_roman_pattern = re.compile(r"(?<![a-zA-Z\d'-])(" + roman_pattern_core_UPPERCASE + r")(?![a-zA-Z\d'])")

    def replace_general_roman(match):
        roman_str = match.group(1)
        original_match_text = match.group(0)
        if not roman_str: return original_match_text

        num_val = roman_to_int(roman_str.upper())
        if num_val is None or num_val <= 0: return original_match_text

        next_context_match = re.match(r'\s*([^\s\W\d_]+)', match.string[match.end():])
        next_word_lower = ""
        if next_context_match:
            next_word_lower = next_context_match.group(1).lower()

        is_asr_context = bool(next_word_lower and next_word_lower in ASR_KEYWORDS)
        is_general_ordinal_context = False
        if not is_asr_context and next_word_lower:
            for base_keyword in ORDINAL_KEYWORDS_GENERAL_BASES:
                if next_word_lower.startswith(base_keyword):
                    is_general_ordinal_context = True
                    break

        process_as_roman = False
        if is_asr_context or is_general_ordinal_context:
            process_as_roman = True
        else:
            if len(roman_str) >= 2:
                process_as_roman = True

        if process_as_roman:
            try:
                return number_to_ordinal_uz_for_roman(num_val, append_suffix_directly=True)
            except Exception:
                return original_match_text
        else:
            return original_match_text

    text = general_roman_pattern.sub(replace_general_roman, text)

    text = re.sub(r'\s+', ' ', text).strip()
    return text


