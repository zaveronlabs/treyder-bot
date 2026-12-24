import re


def convert_symbols_to_uzbek_text(text):
    processed_text = text

    num_pattern_no_capture_robust = r"(?:\d+(?:\.\d*)?|\.\d+)"
    uzbek_latin_cyrillic_chars = "a-zA-ZабвгдеёжзийклмнопрстуфхцчшщъыьэюяАБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯўқғҳЎҚҒҲʼʻ"
    general_word_pattern = rf"(?:[{uzbek_latin_cyrillic_chars}]{{2,}}\b)"
    non_arith_hyphen_suffixes_list = ["chi", "nchi", "inchi", "um", "lamchi", "ov", "ovlon", "tacha", "ta", "dona",
                                      "ga", "da", "dan", "ni", "ning"]
    non_arith_hyphen_suffixes_pattern = r"(?:" + r"\b|".join(non_arith_hyphen_suffixes_list) + r"\b)"
    hyphen_preservation_lookahead = rf"(?:\s*(?:{non_arith_hyphen_suffixes_pattern})|\s+{general_word_pattern})"
    placeholder_hyphen = "##PROTECTED_HYPHEN##"
    placeholder_spaced_hyphen_prefix = "##PSH_PRE##"
    placeholder_spaced_hyphen_suffix = "##PSH_SUF##"
    placeholders_map = {}
    placeholder_idx = 0
    operand_pattern_main = rf"(?:{num_pattern_no_capture_robust}|__PARENEXPR_\d+__)"

    processed_text = re.sub(rf"({num_pattern_no_capture_robust})\s*%", r"\1 foiz", processed_text)
    processed_text = re.sub(rf"%\s*({num_pattern_no_capture_robust})", r"\1 foiz", processed_text)

    lookahead_chars_for_temp_unit = uzbek_latin_cyrillic_chars + "0-9"

    def _make_temp_replacer_with_context(unit_in_uzbek):
        def replacer(match_obj):
            original_string_for_this_match = match_obj.string
            match_start_index = match_obj.start()

            sign_char = match_obj.group(1)
            number_val = match_obj.group(2)

            sign_text = ""
            if sign_char == "+":
                sign_text = "plyus "
            elif sign_char == "-":
                sign_text = "minus "

            core_replacement = f"{sign_text}{number_val} {unit_in_uzbek}"

            leading_space = " "
            if match_start_index == 0:
                leading_space = ""
            elif original_string_for_this_match[match_start_index - 1] in "([{":
                leading_space = ""

            return f"{leading_space}{core_replacement}"

        return replacer

    temp_pattern_C_str = rf"([+-])?\s*({num_pattern_no_capture_robust})\s*(?:°C\b|C\b(?![{lookahead_chars_for_temp_unit}]))"
    processed_text = re.sub(temp_pattern_C_str, _make_temp_replacer_with_context("daraja Selsiy"), processed_text)

    temp_pattern_F_str = rf"([+-])?\s*({num_pattern_no_capture_robust})\s*(?:°F\b|F\b(?![{lookahead_chars_for_temp_unit}]))"
    processed_text = re.sub(temp_pattern_F_str, _make_temp_replacer_with_context("daraja Farengeyt"), processed_text)

    temp_pattern_Deg_str = rf"([+-])?\s*({num_pattern_no_capture_robust})\s*°"
    processed_text = re.sub(temp_pattern_Deg_str, _make_temp_replacer_with_context("daraja"), processed_text)

    _suffixes_for_protect_inner = "|".join(non_arith_hyphen_suffixes_list)
    protect_pattern_no_space = rf"({num_pattern_no_capture_robust})-({num_pattern_no_capture_robust})(\s*(?:{_suffixes_for_protect_inner})\b)"
    processed_text = re.sub(protect_pattern_no_space, rf"\1{placeholder_hyphen}\2\3", processed_text)
    protect_pattern_with_space = rf"({num_pattern_no_capture_robust})(\s*)-(\s*)({num_pattern_no_capture_robust}\s*(?:{_suffixes_for_protect_inner})\b)"

    def repl_spaced_hyphen_protection(match):
        return f"{match.group(1)}{placeholder_spaced_hyphen_prefix}{placeholder_hyphen}{placeholder_spaced_hyphen_suffix}{match.group(4)}"

    processed_text = re.sub(protect_pattern_with_space, repl_spaced_hyphen_protection, processed_text)

    def convert_operators_in_simple_segment(s_in):
        s_out = s_in
        s_out = re.sub(rf"({operand_pattern_main})\s*\*\s*({operand_pattern_main})", r"\1 ko'paytiruv \2", s_out)
        s_out = re.sub(rf"({operand_pattern_main})\s*/\s*({operand_pattern_main})", r"\1 bo'luv \2", s_out)
        s_out = re.sub(rf"({operand_pattern_main})\s*\+\s*({operand_pattern_main})", r"\1 plyus \2", s_out)
        s_out = re.sub(
            rf"({operand_pattern_main})\s*-\s*(?:({operand_pattern_main})\b)(?!{hyphen_preservation_lookahead})",
            r"\1 ayiruv \2", s_out)
        s_out = re.sub(rf"({operand_pattern_main})\s*=\s*({operand_pattern_main})", r"\1 teng \2", s_out)
        s_out = re.sub(rf"({operand_pattern_main})\s*>\s*({operand_pattern_main})", r"\1 katta \2", s_out)
        s_out = re.sub(rf"({operand_pattern_main})\s*<\s*({operand_pattern_main})", r"\1 kichik \2", s_out)
        return s_out

    arith_minus_pattern_detector = rf"{num_pattern_no_capture_robust}\s*-\s*(?:{num_pattern_no_capture_robust})\b(?!{hyphen_preservation_lookahead})"
    simple_arith_content_detector = rf"(?=.*?\d)(?=.*(?:[+*/=<>]|{arith_minus_pattern_detector}))"

    def create_repl_brackets_callback(open_text_uz, close_text_uz):
        nonlocal placeholder_idx

        def repl_brackets_cb(match_obj):
            nonlocal placeholder_idx
            content = match_obj.group(1)
            if placeholder_hyphen in content and \
                    (placeholder_spaced_hyphen_prefix in content or placeholder_spaced_hyphen_suffix in content):
                return match_obj.group(0)
            is_arithmetic_content = bool(re.search(simple_arith_content_detector, content))
            if is_arithmetic_content:
                processed_internal_content = convert_operators_in_simple_segment(content)
                full_textual_expression = f" {open_text_uz} {processed_internal_content} {close_text_uz} "
                ph_key = f"__PARENEXPR_{placeholder_idx}__"
                placeholders_map[ph_key] = full_textual_expression.strip()
                placeholder_idx += 1
                return ph_key
            else:
                return match_obj.group(0)

        return repl_brackets_cb

    max_paren_iterations = 7
    for _ in range(max_paren_iterations):
        text_before_paren_pass = processed_text
        cb_round = create_repl_brackets_callback("ochiluvchi qavs", "yopiluvchi qavs")
        processed_text = re.sub(r"\(([^()\[\]{}]*?)\)", cb_round, processed_text)
        cb_square = create_repl_brackets_callback("ochiluvchi kvadrat qavs", "yopiluvchi kvadrat qavs")
        processed_text = re.sub(r"\[([^()\[\]{}]*?)\]", cb_square, processed_text)
        cb_curly = create_repl_brackets_callback("ochiluvchi figurali qavs", "yopiluvchi figurali qavs")
        processed_text = re.sub(r"\{([^()\[\]{}]*?)\}", cb_curly, processed_text)
        if text_before_paren_pass == processed_text:
            break

    max_op_iterations = 7
    for _ in range(max_op_iterations):
        text_before_op_pass = processed_text
        processed_text = convert_operators_in_simple_segment(processed_text)
        if text_before_op_pass == processed_text:
            break

    processed_text = processed_text.replace(placeholder_hyphen, "-")
    processed_text = processed_text.replace(placeholder_spaced_hyphen_prefix, " ")
    processed_text = processed_text.replace(placeholder_spaced_hyphen_suffix, " ")

    sorted_ph_keys = sorted(placeholders_map.keys(), key=lambda k: int(re.search(r'\d+', k).group()), reverse=True)
    for ph_key in sorted_ph_keys:
        replacement_text = placeholders_map[ph_key]
        processed_text = processed_text.replace(ph_key, f" {replacement_text} ")

    processed_text = re.sub(r'\b([A-Za-z]):(?=[/\\])', r'\1', processed_text)

    processed_text = re.sub(r"_{2,}", " ", processed_text)

    symbol_map_fallbacks = {
        "%": " foiz ",
        "#": " raqam ", "&": " va ",
        "+": " plyus ",
        "*": " yulduzcha ", "/": " slesh ",
        "=": " teng ", ">": " katta ", "<": " kichik ",
        "@": " kuchukcha ", "\\": " teskari slesh ", "_": " pastki chiziq ",
        "~": " taxminan ", "^": " daraja ", "|": " vertikal chiziq ",
    }
    for symbol, replacement in symbol_map_fallbacks.items():
        processed_text = processed_text.replace(symbol, f" {replacement.strip()} ")

    foiz_suffixes_to_merge = r"(ni|ga|da|dan|ning|dir|lar|siz|cha|lik|im|ing|i|imiz|ingiz)\b"
    pattern_foiz_suffix = rf"\bfoiz\s+({foiz_suffixes_to_merge})"
    processed_text = re.sub(pattern_foiz_suffix, r"foiz\1", processed_text)

    processed_text = re.sub(r'\s+', ' ', processed_text).strip()
    return processed_text


