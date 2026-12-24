import re
import math


def _number_to_words_uz_small(n):
    if n < 0 or n > 999: return str(n)
    units = ["", "bir", "ikki", "uch", "to'rt", "besh", "olti", "yetti", "sakkiz", "to'qqiz"]
    tens = ["", "o'n", "yigirma", "o'ttiz", "qirq", "ellik", "oltmish", "yetmish", "sakson", "to'qson"]
    if n == 0: return ""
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


def number_to_words_uz(n_orig_param):
    if not isinstance(n_orig_param, (int, float, str)): return str(n_orig_param)

    original_input_as_str = str(n_orig_param)
    input_is_string = isinstance(n_orig_param, str)

    string_cleaned_for_numeric_parsing = ""
    if input_is_string:
        temp_str = n_orig_param.strip()
        if not temp_str: return str(n_orig_param)

        _sign = ''
        if temp_str.startswith('-'):
            _sign = '-'
            temp_str = temp_str[1:]

        if not temp_str and _sign: return str(n_orig_param)
        if not temp_str and not _sign: return str(n_orig_param)

        if temp_str.count('.') > 1:
            if all(not sub.isdigit() for sub in temp_str.split('.')):
                return str(n_orig_param)
            string_cleaned_for_numeric_parsing = f"{_sign}{temp_str.replace(',', '').replace(' ', '').replace('.', '', temp_str.count('.') - 1)}"
        elif '.' in temp_str:
            _int_part, _frac_part = temp_str.split('.', 1)
            _int_part_clean = _int_part.replace(',', '').replace(' ', '') if _int_part else "0"
            _frac_part_clean = "".join(filter(str.isdigit, _frac_part))
            string_cleaned_for_numeric_parsing = f"{_sign}{_int_part_clean}.{_frac_part_clean}"
        else:
            _num_part_clean = temp_str.replace(',', '').replace(' ', '')
            if not _num_part_clean:
                return str(n_orig_param)
            string_cleaned_for_numeric_parsing = f"{_sign}{_num_part_clean}"
    else:
        string_cleaned_for_numeric_parsing = original_input_as_str

    if string_cleaned_for_numeric_parsing == "-" or not string_cleaned_for_numeric_parsing:
        return str(n_orig_param)

    is_structurally_float = isinstance(n_orig_param, float) or \
                            (input_is_string and string_cleaned_for_numeric_parsing.count('.') == 1 and \
                             string_cleaned_for_numeric_parsing.replace('-', '').replace('.', '') != "")

    _is_negative_from_float_path = False
    _n_val_for_int_logic_from_float = None

    if is_structurally_float:
        try:
            parsed_num_str = string_cleaned_for_numeric_parsing
            if parsed_num_str.startswith('.'):
                parsed_num_str = "0" + parsed_num_str
            elif parsed_num_str.startswith('-.'):
                parsed_num_str = "-0" + parsed_num_str[1:]

            if parsed_num_str in ["-", ".", "-."]: return str(n_orig_param)

            num_val_as_float = float(parsed_num_str)

            is_negative = num_val_as_float < 0
            if not is_negative and original_input_as_str.strip().startswith('-') and num_val_as_float == 0.0:
                is_negative = True
            _is_negative_from_float_path = is_negative

            if num_val_as_float.is_integer():
                _n_val_for_int_logic_from_float = int(num_val_as_float)
            else:
                prefix = "minus " if is_negative else ""

                magnitude_str_to_split = parsed_num_str
                if magnitude_str_to_split.startswith('-'):
                    magnitude_str_to_split = magnitude_str_to_split[1:]

                if not magnitude_str_to_split or magnitude_str_to_split == ".": return str(n_orig_param)

                parts_of_magnitude = magnitude_str_to_split.split('.', 1)
                integer_part_str = parts_of_magnitude[0]
                fractional_part_str_for_logic = parts_of_magnitude[1] if len(parts_of_magnitude) > 1 else ""

                if fractional_part_str_for_logic and not fractional_part_str_for_logic.isdigit():
                    return str(n_orig_param)

                integer_words = number_to_words_uz(integer_part_str if integer_part_str else "0")
                if integer_words == (integer_part_str if integer_part_str else "0") and \
                        any(c.isdigit() for c in integer_words):
                    return str(n_orig_param)

                fractional_words = ""
                if fractional_part_str_for_logic:
                    if fractional_part_str_for_logic.startswith('0'):
                        fractional_words_list = []
                        for digit_char in fractional_part_str_for_logic:
                            digit_word = number_to_words_uz(digit_char)
                            if digit_word == digit_char and any(c.isdigit() for c in digit_word): return str(
                                n_orig_param)
                            fractional_words_list.append(digit_word)
                        fractional_words = " ".join(filter(None, fractional_words_list))
                    else:
                        if fractional_part_str_for_logic:
                            frac_conv_test = number_to_words_uz(fractional_part_str_for_logic)
                            if frac_conv_test == fractional_part_str_for_logic and any(
                                    c.isdigit() for c in frac_conv_test):
                                return str(n_orig_param)
                            fractional_words = frac_conv_test
                        else:
                            fractional_words = ""

                result_parts = []
                if prefix: result_parts.append(prefix.strip())
                result_parts.append(integer_words)

                if fractional_part_str_for_logic:
                    result_parts.append("butun")
                    if fractional_words:
                        result_parts.append(fractional_words)

                final_str = " ".join(filter(None, result_parts)).strip()

                if num_val_as_float == 0.0 and integer_words == "nol" and not fractional_part_str_for_logic:
                    return prefix + "nol"

                if not final_str or (prefix and final_str == prefix.strip()):
                    if num_val_as_float == 0.0: return prefix + "nol"
                    return str(n_orig_param)
                return final_str
        except ValueError:
            return str(n_orig_param)

    n_to_convert_int = 0
    is_negative_for_int_path = False

    if _n_val_for_int_logic_from_float is not None:
        is_negative_for_int_path = _is_negative_from_float_path
        n_to_convert_int = abs(_n_val_for_int_logic_from_float)
    elif input_is_string:
        num_str_for_int = string_cleaned_for_numeric_parsing
        if num_str_for_int.startswith('-'):
            is_negative_for_int_path = True
            num_str_for_int = num_str_for_int[1:]

        if not num_str_for_int.isdigit():
            return str(n_orig_param)

        if not num_str_for_int: return str(n_orig_param)

        n_to_convert_int = int(num_str_for_int)
        if n_to_convert_int == 0 and original_input_as_str.strip() == "-0" and not is_negative_for_int_path:
            is_negative_for_int_path = True

    elif isinstance(n_orig_param, int):
        val_to_process_int = n_orig_param
        if val_to_process_int < 0:
            is_negative_for_int_path = True
            n_to_convert_int = abs(val_to_process_int)
        else:
            n_to_convert_int = val_to_process_int
    else:
        return str(n_orig_param)

    if n_to_convert_int == 0:
        return "minus nol" if is_negative_for_int_path else "nol"

    prefix_int = "minus " if is_negative_for_int_path else ""

    scales_exact_map = {100: "yuz", 1000: "ming", 10 ** 6: "million", 10 ** 9: "milliard", 10 ** 12: "trillion"}
    if n_to_convert_int in scales_exact_map and n_to_convert_int >= 1000:
        return (prefix_int + scales_exact_map[n_to_convert_int]).strip()

    parts_int = []
    scales_int_factors = [(10 ** 12, "trillion"), (10 ** 9, "milliard"), (10 ** 6, "million"), (1000, "ming")]
    current_n_int = n_to_convert_int
    for scale_value, scale_name in scales_int_factors:
        if current_n_int >= scale_value:
            count = current_n_int // scale_value
            count_words = number_to_words_uz(str(count))
            if count_words == str(count) and any(c.isdigit() for c in count_words): return str(n_orig_param)

            parts_int.append(count_words)
            parts_int.append(scale_name)
            current_n_int %= scale_value
            if current_n_int == 0: break

    if current_n_int > 0:
        small_part_words_int = _number_to_words_uz_small(current_n_int)
        if small_part_words_int:
            parts_int.append(small_part_words_int)
        elif current_n_int != 0:
            return str(n_orig_param)

    if not parts_int and n_to_convert_int != 0:
        return str(n_orig_param)

    return (prefix_int + " ".join(filter(None, parts_int))).strip()


def _get_ordinal_suffix_uz(word_for_suffix):
    if not word_for_suffix: return ""
    last_char = word_for_suffix[-1].lower()
    vowels = "aeiouoʻ"
    if last_char == "'" and len(word_for_suffix) > 1:
        last_char = word_for_suffix[-2].lower()
    return "nchi" if last_char in vowels else "inchi"


def number_to_ordinal_uz(n_orig_param, append_suffix_directly=True):
    if isinstance(n_orig_param, str):
        cleaned_str = n_orig_param.strip().replace(',', '').replace(' ', '')
        if '.' in cleaned_str: return str(n_orig_param)
        sign = ""
        if cleaned_str.startswith('-'):
            sign = "-"
            cleaned_str = cleaned_str[1:]
        if not cleaned_str.isdigit(): return str(n_orig_param)
        if not cleaned_str:
            return str(n_orig_param)
        num_for_logic_str = sign + cleaned_str
    elif isinstance(n_orig_param, float):
        if not n_orig_param.is_integer(): return str(n_orig_param)
        num_for_logic_str = str(int(n_orig_param))
    elif isinstance(n_orig_param, int):
        num_for_logic_str = str(n_orig_param)
    else:
        return str(n_orig_param)

    is_negative_ord = num_for_logic_str.startswith('-')
    abs_num_str_ord = num_for_logic_str[1:] if is_negative_ord else num_for_logic_str

    if not abs_num_str_ord.isdigit(): return str(n_orig_param)
    n_val_logic_ord = int(abs_num_str_ord)

    if n_val_logic_ord == 0 and not is_negative_ord:
        base_word = "nol"
        return base_word + "inchi" if append_suffix_directly else base_word
    elif n_val_logic_ord == 0 and is_negative_ord:
        base_word = "minus nol"
        return base_word + "inchi" if append_suffix_directly else base_word

    cardinal_word_full = number_to_words_uz(num_for_logic_str)

    if cardinal_word_full == num_for_logic_str and any(c.isdigit() for c in cardinal_word_full):
        return str(n_orig_param)

    prefix_ord = ""
    cardinal_word_for_suffix = cardinal_word_full
    if cardinal_word_full.startswith("minus "):
        prefix_ord = "minus "
        cardinal_word_for_suffix = cardinal_word_full[len(prefix_ord):]

    if not cardinal_word_for_suffix or (n_val_logic_ord != 0 and cardinal_word_for_suffix == "nol"):
        return str(n_orig_param)
    if not append_suffix_directly: return cardinal_word_full
    if not cardinal_word_for_suffix.strip(): return str(n_orig_param)

    last_word_component = cardinal_word_for_suffix.split()[-1]
    suffix = _get_ordinal_suffix_uz(last_word_component)
    return prefix_ord + cardinal_word_for_suffix + suffix


def _convert_version_part(part_str):
    original_part_str_for_revert = part_str

    if not part_str.isdigit():
        res = number_to_words_uz(part_str)
        if res == part_str and any(c.isdigit() for c in res):
            return original_part_str_for_revert
        return res

    if not part_str:
        return ""

    num_leading_zeros = 0
    for char_val in part_str:
        if char_val == '0':
            num_leading_zeros += 1
        else:
            break

    leading_zeros_word_tokens = []
    if num_leading_zeros > 0:
        zeros_str_part = part_str[:num_leading_zeros]
        for zero_char_digit in zeros_str_part:
            word_for_zero = number_to_words_uz(zero_char_digit)
            if word_for_zero == zero_char_digit and any(c.isdigit() for c in word_for_zero):
                return original_part_str_for_revert
            leading_zeros_word_tokens.append(word_for_zero)

    remaining_digits_str = part_str[num_leading_zeros:]
    final_word_tokens = list(leading_zeros_word_tokens)

    if not remaining_digits_str:
        return " ".join(filter(None, final_word_tokens))

    if num_leading_zeros > 0:
        remaining_part_as_words = number_to_words_uz(remaining_digits_str)
        if remaining_part_as_words == remaining_digits_str and any(c.isdigit() for c in remaining_part_as_words):
            return original_part_str_for_revert
        if remaining_part_as_words:
            final_word_tokens.append(remaining_part_as_words)
    else:
        if len(remaining_digits_str) >= 3:
            digit_by_digit_words_temp = []
            for digit_char in remaining_digits_str:
                word_for_digit = number_to_words_uz(digit_char)
                if word_for_digit == digit_char and any(c.isdigit() for c in word_for_digit):
                    return original_part_str_for_revert
                digit_by_digit_words_temp.append(word_for_digit)
            final_word_tokens.extend(digit_by_digit_words_temp)
        else:
            std_conversion = number_to_words_uz(remaining_digits_str)
            if std_conversion == remaining_digits_str and any(c.isdigit() for c in std_conversion):
                return original_part_str_for_revert
            final_word_tokens.append(std_conversion)

    return " ".join(filter(None, final_word_tokens))


def convert_non_roman_numbers_to_text(text_input):
    text = str(text_input)
    _num_re_core = r'\d{1,3}(?:[,\s]\d{3})*(?:\.\d+)?|\d+(?:\.\d+)?'
    _num_re_int_core = r'\d{1,3}(?:[,\s]\d{3})*|\d+'

    percent_pattern = re.compile(rf'(%)\s*(-?)({_num_re_core})|(-?)({_num_re_core})\s*(%)')

    def replace_percent(match):
        sign, digits_str = (match.group(2), match.group(3)) if match.group(1) == '%' else \
            (match.group(4), match.group(5))
        num_val_str = (sign or '') + (digits_str or '')
        try:
            num_words = number_to_words_uz(num_val_str)
            if num_words == num_val_str and any(c.isdigit() for c in num_words):
                return match.group(0)
            return f"{num_words} foiz"
        except Exception:
            return match.group(0)

    text = percent_pattern.sub(replace_percent, text)

    number_with_suffix_pattern = re.compile(rf'(-?)({_num_re_int_core})-([dg][ae]|ga|da|dan)(?=\b|[\s\.,!?;:])',
                                            flags=re.IGNORECASE)
    processed_parts_ns = []
    last_idx_ns = 0
    current_text_for_ns_processing = text
    for match_ns in re.finditer(number_with_suffix_pattern, current_text_for_ns_processing):
        sign, digits, suffix_val_orig = match_ns.group(1), match_ns.group(2), match_ns.group(3).lower()
        start_ns, end_ns = match_ns.span()
        processed_parts_ns.append(current_text_for_ns_processing[last_idx_ns:start_ns])
        num_str_ns = (sign or '') + digits
        suffix_val_ns = suffix_val_orig
        try:
            cardinal_word_full_ns = number_to_words_uz(num_str_ns)
            if cardinal_word_full_ns == num_str_ns and any(c.isdigit() for c in cardinal_word_full_ns):
                processed_parts_ns.append(match_ns.group(0))
            else:
                prefix_ns = ""
                cardinal_word_ns = cardinal_word_full_ns
                if cardinal_word_full_ns.startswith("minus "):
                    prefix_ns = "minus "
                    cardinal_word_ns = cardinal_word_full_ns[len(prefix_ns):]
                words_ns = cardinal_word_ns.split()
                if words_ns and words_ns[-1]:
                    last_word_ns = words_ns[-1]
                    jarangsiz_ns = "fkpsshxchtq"
                    last_char_for_harmony_ns = last_word_ns[-1]
                    if last_char_for_harmony_ns == "'" and len(last_word_ns) > 1:
                        last_char_for_harmony_ns = last_word_ns[-2]

                    if suffix_val_ns == "ga":
                        if last_char_for_harmony_ns in "kq": suffix_val_ns = "qa"
                    words_ns[-1] += suffix_val_ns
                    processed_parts_ns.append(prefix_ns + " ".join(words_ns))
                else:
                    processed_parts_ns.append(match_ns.group(0))
        except Exception:
            processed_parts_ns.append(match_ns.group(0))
        last_idx_ns = end_ns
    processed_parts_ns.append(current_text_for_ns_processing[last_idx_ns:])
    text = "".join(processed_parts_ns)

    _version_str_pattern = re.compile(r'\b(\d+(?:\.\d+){2,})\b')

    processed_parts_vs = []
    last_idx_vs = 0
    current_text_for_vs_processing = text
    for match_vs in _version_str_pattern.finditer(current_text_for_vs_processing):
        start_vs, end_vs = match_vs.span()
        processed_parts_vs.append(current_text_for_vs_processing[last_idx_vs:start_vs])
        version_full_match = match_vs.group(0)
        parts = version_full_match.split('.')
        try:
            word_parts = [_convert_version_part(p) for p in parts]

            conversion_failed_for_any_part = False
            for i, p_original in enumerate(parts):
                if word_parts[i] == p_original and p_original.isdigit():
                    conversion_failed_for_any_part = True
                    break

            if conversion_failed_for_any_part:
                processed_parts_vs.append(version_full_match)
            else:
                processed_parts_vs.append(".".join(word_parts))
        except Exception:
            processed_parts_vs.append(version_full_match)
        last_idx_vs = end_vs
    processed_parts_vs.append(current_text_for_vs_processing[last_idx_vs:])
    text = "".join(processed_parts_vs)

    ordinal_hyphen_pattern = re.compile(rf'(-?)({_num_re_int_core})-')
    processed_parts_oh = []
    last_idx_oh = 0
    current_text_for_oh_processing = text
    for match_obj_oh in re.finditer(ordinal_hyphen_pattern, current_text_for_oh_processing):
        sign_oh, digits_oh = match_obj_oh.group(1), match_obj_oh.group(2)
        start_oh, end_oh = match_obj_oh.span()

        processed_parts_oh.append(current_text_for_oh_processing[last_idx_oh:start_oh])
        num_str_oh = (sign_oh or '') + digits_oh
        try:
            ordinal_word_oh = number_to_ordinal_uz(num_str_oh, append_suffix_directly=True)
            if ordinal_word_oh == num_str_oh and any(c.isdigit() for c in ordinal_word_oh):
                processed_parts_oh.append(match_obj_oh.group(0))
            else:
                processed_parts_oh.append(ordinal_word_oh)
                if end_oh < len(current_text_for_oh_processing) and \
                        not current_text_for_oh_processing[end_oh].isspace() and \
                        current_text_for_oh_processing[end_oh].isalnum() and \
                        not ordinal_word_oh.endswith(" "):
                    processed_parts_oh.append(" ")
        except Exception:
            processed_parts_oh.append(match_obj_oh.group(0))
        last_idx_oh = end_oh
    processed_parts_oh.append(current_text_for_oh_processing[last_idx_oh:])
    text = "".join(processed_parts_oh)

    cardinal_numbers_pattern = re.compile(rf'\b(-?(?:\d{{1,3}}(?:[,\s]\d{{3}})*|\d+)(?:\.\d+)?)\b')

    new_text_parts_cs = []
    last_pos_cs = 0
    current_text_for_cs_processing = text
    for match_cs in cardinal_numbers_pattern.finditer(current_text_for_cs_processing):
        num_str_cs = match_cs.group(0)
        start_cs, end_cs = match_cs.span()
        new_text_parts_cs.append(current_text_for_cs_processing[last_pos_cs:start_cs])

        should_convert_cs = True
        temp_num_str_for_check = num_str_cs[1:] if num_str_cs.startswith('-') else num_str_cs
        int_part_for_len_check = temp_num_str_for_check.split('.', 1)[
            0] if '.' in temp_num_str_for_check else temp_num_str_for_check
        cleaned_int_part_for_len_check = int_part_for_len_check.replace(',', '').replace(' ', '')

        if '.' not in num_str_cs and len(
                cleaned_int_part_for_len_check) > 12 and cleaned_int_part_for_len_check.isdigit():
            should_convert_cs = False

        if should_convert_cs:
            try:
                converted_words_cs = number_to_words_uz(num_str_cs)
                if converted_words_cs == num_str_cs and any(c.isdigit() for c in converted_words_cs):
                    new_text_parts_cs.append(num_str_cs)
                else:
                    new_text_parts_cs.append(converted_words_cs)
            except Exception:
                new_text_parts_cs.append(num_str_cs)
        else:
            new_text_parts_cs.append(num_str_cs)
        last_pos_cs = end_cs
    new_text_parts_cs.append(current_text_for_cs_processing[last_pos_cs:])
    text = "".join(new_text_parts_cs)

    text = re.sub(r'\(-([a-zA-Z\'o‘ʻ]+)\b\)', r'(minus \1)', text, flags=re.IGNORECASE)
    text = re.sub(r'^-([a-zA-Z\'o‘ʻ]+)\b', r'minus \1', text, flags=re.IGNORECASE)
    text = re.sub(r'(?<=\s)-([a-zA-Z\'o‘ʻ]+)\b', r'minus \1', text, flags=re.IGNORECASE)

    def replace_ta_units(current_text):
        current_text = re.sub(r'\bbir\s+ta\b', 'bitta', current_text, flags=re.IGNORECASE)
        ta_replacements = {
            r'\bikki\s+ta\b': 'ikkita', r'\bolti\s+ta\b': 'oltita', r'\byetti\s+ta\b': 'yettita',
        }
        for p, r_val in ta_replacements.items(): current_text = re.sub(p, r_val, current_text, flags=re.IGNORECASE)
        ta_direct_concat = {
            r'\buch\s+ta\b': 'uchta', r'\bto\'rt\s+ta\b': 'to\'rtta', r'\bto‘rt\s+ta\b': 'to‘rtta',
            r'\bbesh\s+ta\b': 'beshta', r'\bsakkiz\s+ta\b': 'sakkizta',
            r'\bto\'qqiz\s+ta\b': 'to\'qqizta', r'\bto‘qqiz\s+ta\b': 'to‘qqizta',
        }
        for p, r_val in ta_direct_concat.items(): current_text = re.sub(p, r_val, current_text, flags=re.IGNORECASE)
        return current_text

    text = replace_ta_units(text)

    text = re.sub(r'(\S+(?:inchi|nchi))\s*(?:inchi|nchi|chi)\b', r'\1', text, flags=re.IGNORECASE)

    text = re.sub(r'\s+', ' ', text).strip()
    return text


