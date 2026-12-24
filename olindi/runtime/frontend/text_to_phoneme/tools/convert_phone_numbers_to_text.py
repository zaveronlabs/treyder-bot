import re

UZBEK_DIGITS = {
    "0": "nol", "1": "bir", "2": "ikki", "3": "uch", "4": "to'rt",
    "5": "besh", "6": "olti", "7": "yetti", "8": "sakkiz", "9": "to'qqiz"
}

UZBEK_TENS = {
    "1": "o'n", "2": "yigirma", "3": "o'ttiz", "4": "qirq",
    "5": "ellik", "6": "oltmish", "7": "yetmish", "8": "sakson", "9": "to'qson"
}

UZBEK_HUNDRED = "yuz"
UZBEK_PLUS = "plyus"
UZBEK_COUNTRY_CODE = "to'qqiz yuz to'qson sakkiz"
UZBEK_OPERATOR_CODES = {"20", "33", "50", "55", "61", "62", "65", "66", "67", "69", "70", "71", "72", "73",
                        "74", "75", "76", "77", "78", "79", "88", "90", "91", "93", "94", "95", "97", "98", "99"}
_CURRENCY_AFTER = re.compile(r"\s*(so'm|sum|dollar|yevro|rubl|uzs|usd|eur)\b", re.IGNORECASE)

PHONE_NUMBER_PATTERN = re.compile(r"""
    ( # Capturing group for the whole phone number match
        \+ \s* 9 \s* 9 \s* 8 (?: [\s\(\)-]* \d ){9} (?!\d) 
        |
        (?:
            (?<!\+) (?<!\d) 
            \s*
            9 \s* 9 \s* 8 (?: [\s\(\)-]* \d ){9} (?!\d) 
        )
        |
        (?:
            (?<!\+) (?<!\d) 
            \s*
            (?: [\s\(\)-]* \d ){2} 
            (?: [\s\(\)-]* \d ){7} 
            (?!\d) 
        )
    )
""", re.VERBOSE | re.UNICODE)


def _convert_chunk_to_text(chunk_str):
    if not chunk_str:
        return ""

    original_len = len(chunk_str)

    if original_len == 3 and chunk_str == "000":
        return f"{UZBEK_DIGITS['0']} {UZBEK_DIGITS['0']} {UZBEK_DIGITS['0']}"

    if original_len == 2:
        if chunk_str == "00":
            return f"{UZBEK_DIGITS['0']} {UZBEK_DIGITS['0']}"
        elif chunk_str[0] == '0':
            return f"{UZBEK_DIGITS['0']} {UZBEK_DIGITS[chunk_str[1]]}"

    if original_len > 1:
        num_str = chunk_str.lstrip('0')
        if not num_str:
            num_str = "0"
    else:
        num_str = chunk_str

    words = []
    if len(num_str) == 3:
        if num_str[0] != "1":
            words.append(UZBEK_DIGITS[num_str[0]])
        words.append(UZBEK_HUNDRED)

        tens_digit = num_str[1]
        unit_digit = num_str[2]

        if tens_digit == '0' and unit_digit == '0':
            pass
        elif tens_digit == '0':
            words.append(UZBEK_DIGITS[unit_digit])
        elif unit_digit == '0':
            words.append(UZBEK_TENS[tens_digit])
        else:
            words.append(UZBEK_TENS[tens_digit])
            words.append(UZBEK_DIGITS[unit_digit])

    elif len(num_str) == 2:
        tens_digit = num_str[0]
        unit_digit = num_str[1]
        if unit_digit == '0':
            words.append(UZBEK_TENS[tens_digit])
        else:
            words.append(UZBEK_TENS[tens_digit])
            words.append(UZBEK_DIGITS[unit_digit])

    elif len(num_str) == 1:
        words.append(UZBEK_DIGITS[num_str[0]])

    return " ".join(filter(None, words))


def phone_to_text_replacer(match_obj):
    original_match_str = match_obj.group(0)

    leading_whitespace_match = re.match(r"(\s*)", original_match_str)
    leading_whitespace = leading_whitespace_match.group(1) if leading_whitespace_match else ""

    core_number_str = original_match_str[len(leading_whitespace):]
    digits = re.sub(r'\D', '', core_number_str)
    group_lengths = [len(group) for group in re.findall(r'\d+', core_number_str)]
    if _CURRENCY_AFTER.match(match_obj.string, match_obj.end()):
        return original_match_str

    final_text_segments = []

    has_plus = core_number_str.strip().startswith('+')
    current_digits_for_grouping = ""
    valid_format_found = False

    cc_and_prefix_parts = []
    if has_plus and digits.startswith("998") and len(digits) == 12:
        cc_and_prefix_parts.append(UZBEK_PLUS)
        cc_and_prefix_parts.append(UZBEK_COUNTRY_CODE)
        current_digits_for_grouping = digits[3:]
        valid_format_found = True
    elif not has_plus and digits.startswith("998") and len(digits) == 12:
        cc_and_prefix_parts.append(UZBEK_COUNTRY_CODE)
        current_digits_for_grouping = digits[3:]
        valid_format_found = True
    elif not has_plus and len(digits) == 9 and (
            group_lengths == [2, 3, 2, 2] or
            (group_lengths in ([9], [2, 7], [2, 3, 4]) and digits[:2] in UZBEK_OPERATOR_CODES)):
        current_digits_for_grouping = digits
        valid_format_found = True
    else:
        return original_match_str

    if not valid_format_found or len(current_digits_for_grouping) != 9:
        return original_match_str

    if cc_and_prefix_parts:
        final_text_segments.append(" ".join(cc_and_prefix_parts))

    op_text = _convert_chunk_to_text(current_digits_for_grouping[0:2])
    if op_text: final_text_segments.append(op_text)

    sub1_text = _convert_chunk_to_text(current_digits_for_grouping[2:5])
    if sub1_text: final_text_segments.append(sub1_text)

    sub2_text = _convert_chunk_to_text(current_digits_for_grouping[5:7])
    if sub2_text: final_text_segments.append(sub2_text)

    sub3_text = _convert_chunk_to_text(current_digits_for_grouping[7:9])
    if sub3_text: final_text_segments.append(sub3_text)

    converted_phone_text = ", ".join(s for s in final_text_segments if s)

    return leading_whitespace + converted_phone_text


def convert_phone_numbers_to_text(text):
    return PHONE_NUMBER_PATTERN.sub(phone_to_text_replacer, text)


