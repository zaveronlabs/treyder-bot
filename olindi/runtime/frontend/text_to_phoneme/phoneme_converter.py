import re

from text_to_phoneme.uzbek_orthography import normalize_uzbek_apostrophes

IPA_VOWELS_SET = {"a", "ɔ", "e", "i", "u", "ɵ", "ɨ", "ɪ", "ʊ"}
IPA_VOICELESS_CONSONANTS_SET = {"p", "t", "k", "q", "χ", "f", "s", "ʃ", "t͡ʃ", "h", "ʔ"}
IPA_VOICED_CONSONANTS_SET = {"b", "d", "ɡ", "ʁ", "v", "z", "ʒ", "d͡ʒ"}
IPA_SONORANTS_SET = {"m", "n", "ŋ", "ɱ", "l", "r", "j"}
IPA_ALL_CONSONANTS_SET = IPA_VOICELESS_CONSONANTS_SET.union(IPA_VOICED_CONSONANTS_SET).union(IPA_SONORANTS_SET)
IPA_VOICELESS_STOPS_SET = {"p", "t", "k", "q"}
IPA_BACK_CONSONANTS_SET = {"q", "ʁ", "χ"}
IPA_THROAT_CONSONANTS_SET = {"ʔ", "h"}
IPA_DEEP_BACK_OR_THROAT_CONSONANTS_SET = IPA_BACK_CONSONANTS_SET.union(IPA_THROAT_CONSONANTS_SET)

CMU_VOWELS_SET = {
    "AA", "AE", "AH", "AO", "AW", "AY", "EH", "ER", "EY",
    "IH", "IY", "OW", "OY", "UH", "UW",
}
UZBEK_CMU_VOWELS_SET = CMU_VOWELS_SET.union({"IX", "OE"})

IPA_TO_STRICT_CMU_MAP = {
    "a": ("AA",),
    "ɔ": ("AO",),
    "e": ("EH",),
    "i": ("IY",),
    "u": ("UW",),
    "ɵ": ("AH",),
    "ɨ": ("IH",),
    "ɪ": ("IH",),
    "ʊ": ("UH",),
    "p": ("P",),
    "b": ("B",),
    "t": ("T",),
    "d": ("D",),
    "k": ("K",),
    "ɡ": ("G",),
    "q": ("K",),
    "χ": ("HH",),
    "ʁ": ("G",),
    "f": ("F",),
    "v": ("V",),
    "s": ("S",),
    "z": ("Z",),
    "ʃ": ("SH",),
    "ʒ": ("ZH",),
    "h": ("HH",),
    "t͡ʃ": ("CH",),
    "d͡ʒ": ("JH",),
    "m": ("M",),
    "n": ("N",),
    "ŋ": ("NG",),
    "ŋɡ": ("NG", "G"),
    "ɱ": ("M",),
    "l": ("L",),
    "r": ("R",),
    "j": ("Y",),
    "ʔ": (),
}

IPA_TO_UZBEK_CMU_MAP = {
    **IPA_TO_STRICT_CMU_MAP,
    "ɵ": ("OE",),
    "ɨ": ("IX",),
    "q": ("Q",),
    "χ": ("X",),
    "ʁ": ("GH",),
    "ʔ": ("GL",),
}


def parse_ipa_string(ipa_str: str) -> list[str]:
    known_multichar_ipa_units = sorted(
        ["ɵ", "t͡ʃ", "d͡ʒ", "ŋɡ", "ʒ", "ʃ", "χ", "ʁ", "ʔ", "ŋ", "ɱ", "ɪ"],
        key=len, reverse=True
    )
    temp_str = ipa_str
    parsed_list = []
    idx = 0
    while idx < len(temp_str):
        if temp_str[idx] == 'ˈ':
            parsed_list.append('ˈ')
            idx += 1
            continue
        found_multi = False
        for mc_unit in known_multichar_ipa_units:
            if temp_str.startswith(mc_unit, idx):
                parsed_list.append(mc_unit)
                idx += len(mc_unit)
                found_multi = True
                break
        if not found_multi:
            parsed_list.append(temp_str[idx])
            idx += 1
    return parsed_list


def ipa_to_cmu(ipa_str: str, include_stress: bool = True, strict: bool = False) -> str:
    ipa_symbols = parse_ipa_string(ipa_str)
    ipa_to_cmu_map = IPA_TO_STRICT_CMU_MAP if strict else IPA_TO_UZBEK_CMU_MAP
    cmu_vowels = CMU_VOWELS_SET if strict else UZBEK_CMU_VOWELS_SET
    cmu_symbols = []
    stress_next_vowel = False

    for ipa_sym in ipa_symbols:
        if ipa_sym == "ˈ":
            stress_next_vowel = True
            continue

        if ipa_sym in {" ", "\t", "\n"}:
            continue

        cmu_phones = ipa_to_cmu_map.get(ipa_sym)
        if cmu_phones is None:
            raise ValueError(f"Unsupported IPA symbol for CMU export: {ipa_sym!r}")

        for cmu_phone in cmu_phones:
            if include_stress and cmu_phone in cmu_vowels:
                stress = "1" if stress_next_vowel else "0"
                cmu_symbols.append(f"{cmu_phone}{stress}")
                stress_next_vowel = False
            else:
                cmu_symbols.append(cmu_phone)

    return " ".join(cmu_symbols)


def uzbek_to_cmu_final(text: str, include_stress: bool = True, strict: bool = False) -> str:
    return ipa_to_cmu(uzbek_to_ipa_final(text), include_stress=include_stress, strict=strict)


def uzbek_to_cmu_strict_final(text: str, include_stress: bool = True) -> str:
    return uzbek_to_cmu_final(text, include_stress=include_stress, strict=True)


def uzbek_to_ipa_final(text: str) -> str:
    text_lower = normalize_uzbek_apostrophes(text).lower()

    processed_text = text_lower.replace("o'", "ɵ")
    processed_text = processed_text.replace("g'", "ʁ")

    processed_text = re.sub(r"ng(?=[aeiouɵaɔeiɨʊɪ])", "ŋɡ", processed_text)
    processed_text = processed_text.replace("ng", "ŋ")
    processed_text = processed_text.replace("s'h", "s\x00h")
    processed_text = processed_text.replace("sh", "ʃ")
    processed_text = processed_text.replace("ch", "t͡ʃ")
    processed_text = processed_text.replace("zh", "ʒ")
    processed_text = processed_text.replace("\x00", "")
    processed_text = processed_text.replace("ck", "k")
    processed_text = re.sub(r"c(?=[eiy])", "s", processed_text)
    processed_text = processed_text.replace("c", "k").replace("w", "v")
    processed_text = processed_text.replace("'", "ʔ")

    char_map = {
        'a': "a", 'b': "b", 'd': "d", 'e': "e", 'f': "f", 'g': "ɡ",
        'h': "h", 'i': "i", 'j': "d͡ʒ", 'k': "k", 'l': "l", 'm': "m",
        'n': "n", 'o': "ɔ", 'p': "p", 'q': "q", 'r': "r", 's': "s",
        't': "t", 'u': "u", 'v': "v", 'x': "χ", 'y': "j", 'z': "z",
    }
    ipa_result_chars = [char_map.get(char_uzb, char_uzb) for char_uzb in processed_text]
    current_ipa_str = "".join(ipa_result_chars)

    ipa_symbols = parse_ipa_string(current_ipa_str)

    vowel_indices_in_symbols = [
        idx for idx, sym in enumerate(ipa_symbols) if sym in IPA_VOWELS_SET and sym != 'ˈ'
    ]
    stressed_vowel_symbol_index = -1

    no_stress_suffixes_approx = [
        "mi", "chi", "ku", "cha", "mas", "dir", "oq", "yoq",
        "gina", "kina", "qina", "u", "yu", "la",
        "ga", "da", "dan", "ning", "ni"
    ]
    original_text_for_stress_check = text_lower

    if vowel_indices_in_symbols:
        can_shift_stress = False
        for suf in sorted(no_stress_suffixes_approx, key=len, reverse=True):
            if original_text_for_stress_check.endswith(suf) and len(original_text_for_stress_check) > len(suf):
                can_shift_stress = True
                break

        if can_shift_stress and len(vowel_indices_in_symbols) >= 2:
            stressed_vowel_symbol_index = vowel_indices_in_symbols[-2]
        else:
            stressed_vowel_symbol_index = vowel_indices_in_symbols[-1]

    assimilated_symbols_voicing = []
    i = 0
    while i < len(ipa_symbols):
        curr_sym = ipa_symbols[i]
        action_taken = False
        if i + 1 < len(ipa_symbols):
            next_sym = ipa_symbols[i + 1]
            if curr_sym in IPA_VOICED_CONSONANTS_SET and next_sym in IPA_VOICELESS_CONSONANTS_SET:
                devoiced_curr = curr_sym
                if curr_sym == "b":
                    devoiced_curr = "p"
                elif curr_sym == "d":
                    devoiced_curr = "t"
                elif curr_sym == "ɡ":
                    devoiced_curr = "k"
                elif curr_sym == "ʁ":
                    devoiced_curr = "χ"
                elif curr_sym == "v":
                    devoiced_curr = "f"
                elif curr_sym == "z":
                    devoiced_curr = "s"
                elif curr_sym == "d͡ʒ":
                    devoiced_curr = "t͡ʃ"
                elif curr_sym == "ʒ":
                    devoiced_curr = "ʃ"
                assimilated_symbols_voicing.append(devoiced_curr)
                i += 1
                action_taken = True
        if not action_taken:
            assimilated_symbols_voicing.append(curr_sym)
            i += 1
    ipa_symbols = assimilated_symbols_voicing

    assimilated_symbols_nasal = []
    i = 0
    while i < len(ipa_symbols):
        curr_sym = ipa_symbols[i]
        if curr_sym == "n":
            if i + 1 < len(ipa_symbols):
                next_sym = ipa_symbols[i + 1]
                if next_sym in {"k", "ɡ", "q", "χ", "ŋɡ"}:
                    assimilated_symbols_nasal.append("ŋ")
                elif next_sym in {"f", "v"}:
                    assimilated_symbols_nasal.append("ɱ")
                else:
                    assimilated_symbols_nasal.append("n")
            else:
                assimilated_symbols_nasal.append("n")
        else:
            assimilated_symbols_nasal.append(curr_sym)
        i += 1
    ipa_symbols = assimilated_symbols_nasal

    processed_symbols_vowels = []
    for idx, current_sym in enumerate(ipa_symbols):
        prev_sym_phonetic = ipa_symbols[idx - 1] if idx > 0 else None
        next_sym_phonetic = ipa_symbols[idx + 1] if idx + 1 < len(ipa_symbols) else None

        is_stressed_vowel = (idx == stressed_vowel_symbol_index)

        if current_sym == 'i':
            is_near_deep_back_or_throat = False
            if (prev_sym_phonetic in IPA_DEEP_BACK_OR_THROAT_CONSONANTS_SET) or \
                    (next_sym_phonetic in IPA_DEEP_BACK_OR_THROAT_CONSONANTS_SET):
                is_near_deep_back_or_throat = True

            if is_near_deep_back_or_throat:
                processed_symbols_vowels.append("ɨ")
            elif not is_stressed_vowel:
                processed_symbols_vowels.append("ɪ")
            else:
                processed_symbols_vowels.append("i")

        elif current_sym == 'u':
            processed_symbols_vowels.append("u")
        else:
            processed_symbols_vowels.append(current_sym)

    ipa_symbols = processed_symbols_vowels
    ipa_str_processed_vowels = "".join(ipa_symbols)

    parsed_final_ipa = parse_ipa_string(ipa_str_processed_vowels)

    final_vowel_occurrences = []
    current_char_idx_in_final_str = 0

    for sym_idx, ipa_sym_final in enumerate(parsed_final_ipa):
        if ipa_sym_final in IPA_VOWELS_SET:
            final_vowel_occurrences.append({
                'char': ipa_sym_final,
                'start_index_in_str': current_char_idx_in_final_str
            })
        current_char_idx_in_final_str += len(ipa_sym_final)

    stressed_ipa_str_final = ipa_str_processed_vowels
    if final_vowel_occurrences:
        target_stress_vowel_info_final = None
        can_shift_stress_final = False
        for suf in sorted(no_stress_suffixes_approx, key=len, reverse=True):
            if original_text_for_stress_check.endswith(suf) and len(original_text_for_stress_check) > len(suf):
                can_shift_stress_final = True
                break

        if can_shift_stress_final and len(final_vowel_occurrences) >= 2:
            target_stress_vowel_info_final = final_vowel_occurrences[-2]
        else:
            target_stress_vowel_info_final = final_vowel_occurrences[-1]

        if target_stress_vowel_info_final:
            target_idx_in_str_final = target_stress_vowel_info_final['start_index_in_str']
            stressed_ipa_str_final = (ipa_str_processed_vowels[:target_idx_in_str_final] +
                                      "ˈ" +
                                      ipa_str_processed_vowels[target_idx_in_str_final:])

    return stressed_ipa_str_final


