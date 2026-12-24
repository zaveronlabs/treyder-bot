import re


def expand_uzbek_abbreviations(text):

    replacements_definitions = [
        (r"(?i)(\d*[\s.,]*)m²", r"\1metr kvadrat"),
        (r"(?i)(\d*[\s.,]*)km²", r"\1kilometr kvadrat"),
        (r"(?i)(\d*[\s.,]*)sm²", r"\1santimetr kvadrat"),
        (r"(?i)(\d*[\s.,]*)dm²", r"\1detsimetr kvadrat"),
        (r"(?i)(\d*[\s.,]*)mm²", r"\1millimetr kvadrat"),

        (r"(?i)(\d*[\s.,]*)m2", r"\1metr kvadrat"),
        (r"(?i)(\d*[\s.,]*)km2", r"\1kilometr kvadrat"),
        (r"(?i)(\d*[\s.,]*)sm2", r"\1santimetr kvadrat"),
        (r"(?i)(\d*[\s.,]*)dm2", r"\1detsimetr kvadrat"),
        (r"(?i)(\d*[\s.,]*)mm2", r"\1millimetr kvadrat"),

        (r"(?i)(\d*[\s.,]*)m³", r"\1kub metr"),
        (r"(?i)(\d*[\s.,]*)km³", r"\1kilometr kub"),
        (r"(?i)(\d*[\s.,]*)sm³", r"\1santimetr kub"),
        (r"(?i)(\d*[\s.,]*)dm³", r"\1detsimetr kub"),
        (r"(?i)(\d*[\s.,]*)mm³", r"\1millimetr kub"),

        (r"(?i)(\d*[\s.,]*)m3", r"\1kub metr"),
        (r"(?i)(\d*[\s.,]*)km3", r"\1kilometr kub"),
        (r"(?i)(\d*[\s.,]*)sm3", r"\1santimetr kub"),
        (r"(?i)(\d*[\s.,]*)dm3", r"\1detsimetr kub"),
        (r"(?i)(\d*[\s.,]*)mm3", r"\1millimetr kub"),

        (r"(?i)(\d*[\s.,]*)km/soat\b", r"\1kilometr soat"),
        (r"(?i)(\d*[\s.,]*)km/s\b", r"\1kilometr sekund"),
        (r"(?i)(\d*[\s.,]*)m/s\b", r"\1metr sekund"),

        (fr"(?i)(\d+(?:[.,]\d+)?)\s*kW\b\.?(?![a-zA-Z'])", r"\1 kilovatt"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bkW\b\.?(?![a-zA-Z'])", r"kilovatt"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*kVt\b\.?(?![a-zA-Z'])", r"\1 kilovatt"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*MW\b\.?(?![a-zA-Z'])", r"\1 megavatt"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bMW\b\.?(?![a-zA-Z'])", r"megavatt"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*W\b\.?(?![a-zA-Z'])", r"\1 vatt"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*V\b\.?(?![a-zA-Z'])", r"\1 volt"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*A\b\.?(?![a-zA-Z'])", r"\1 amper"),
        (r"Ω", r"om"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*kHz\b\.?(?![a-zA-Z'])", r"\1 kilogerts"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bkHz\b\.?(?![a-zA-Z'])", r"kilogerts"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*MHz\b\.?(?![a-zA-Z'])", r"\1 megagerts"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bMHz\b\.?(?![a-zA-Z'])", r"megagerts"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*Hz\b\.?(?![a-zA-Z'])", r"\1 gerts"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bHz\b\.?(?![a-zA-Z'])", r"gerts"),

        (fr"(?i)(\d+(?:[.,]\d+)?)\s*kPa\b\.?(?![a-zA-Z'])", r"\1 kilopaskal"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bkPa\b\.?(?![a-zA-Z'])", r"kilopaskal"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*Pa\b\.?(?![a-zA-Z'])", r"\1 paskal"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*atm\b\.?(?![a-zA-Z'])", r"\1 atmosfera"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\batm\b\.?(?![a-zA-Z'])", r"atmosfera"),

        (fr"(?i)(\d+(?:[.,]\d+)?)\s*km\b\.?(?![a-zA-Z'])", r"\1 kilometr"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bkm\b\.?(?![a-zA-Z'])", r"kilometr"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*dm\b\.?(?![a-zA-Z'])", r"\1 detsimetr"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bdm\b\.?(?![a-zA-Z'])", r"detsimetr"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*sm\b\.?(?![a-zA-Z'])", r"\1 santimetr"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bsm\b\.?(?![a-zA-Z'])", r"santimetr"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*mm\b\.?(?![a-zA-Z'])", r"\1 millimetr"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bmm\b\.?(?![a-zA-Z'])", r"millimetr"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*m\b\.?(?![a-zA-Z'])", r"\1 metr"),

        (fr"(?i)(\d+(?:[.,]\d+)?)\s*kg\b\.?(?![a-zA-Z'])", r"\1 kilogramm"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bkg\b\.?(?![a-zA-Z'])", r"kilogramm"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*gr\b\.?(?![a-zA-Z'])", r"\1 gramm"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bgr\b\.?(?![a-zA-Z'])", r"gramm"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*g\b\.?(?![a-zA-Z'])", r"\1 gramm"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*mg\b\.?(?![a-zA-Z'])", r"\1 milligramm"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bmg\b\.?(?![a-zA-Z'])", r"milligramm"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*ts\b\.?(?![a-zA-Z'])", r"\1 sentner"),

        (fr"(?i)(\d+(?:[.,]\d+)?)\s*ml\b\.?(?![a-zA-Z'])", r"\1 millilitr"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bml\b\.?(?![a-zA-Z'])", r"millilitr"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*l\b\.?(?![a-zA-Z'])", r"\1 litr"),

        (fr"(?i)(\d+(?:[.,]\d+)?)\s*sek\b\.?(?![a-zA-Z'])", r"\1 sekund"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bsek\b\.?(?![a-zA-Z'])", r"sekund"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*s\b\.?(?![a-zA-Z'])", r"\1 soniya"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*min\b\.?(?![a-zA-Z'])", r"\1 minut"),
        (fr"(?i)(\d+(?:[.,]\d+)?)\s*daq\b\.?(?![a-zA-Z'])", r"\1 daqiqa"),
        (fr"(?i)(?<![a-zA-Z0-9_'])\bdaq\b\.?(?![a-zA-Z'])", r"daqiqa"),

        (r"\bO'?zR\b\.?", r"O'zbekiston Respublikasi"),
        (r"\bAQSh\b\.?", r"Amerika Qo'shma Shtatlari"),
        (r"\bMDH\b\.?", r"Mustaqil Davlatlar Hamdo'stligi"),
        (r"\bBMT\b\.?", r"Birlashgan Millatlar Tashkiloti"),
        (r"\bMCHJ\b\.?", r"Mas'uliyati Cheklangan Jamiyat"),
        (r"\bAJ\b\.?", r"Aksiyadorlik Jamiyati"),
        (r"\bOAJ\b\.?", r"Ochiq Aksiyadorlik Jamiyati"),
        (r"\bYOAJ\b\.?", r"Yopiq Aksiyadorlik Jamiyati"),
        (r"\bOTM\b\.?", r"oliy ta'lim muassasasi"),
        (r"\bDTM\b\.?", r"davlat test markazi"),

        (r"\bProf\b\.?", r"Professor"),
        (r"\bprof\b\.?", r"professor"),
        (r"(?i)\bdots(?=\.)\b\.?", r"dotsent"),
        (r"(?i)\bakad(?=\.)\b\.?", r"akademik"),
        (r"(?i)\bgen(?=\.)\b\.?", r"general"),
        (r"(?i)\bpolk(?=\.)\b\.?", r"polkovnik"),
        (r"(?i)\bdr\b\.?", r"doktor"),

        (r"\bt\.f\.d\b\.?", r"texnika fanlari doktori"),
        (r"\bi\.f\.n\b\.?", r"iqtisodiyot fanlari nomzodi"),
        (r"\bPhD\b", r"falsafa doktori"),

        (r"(?i)\bsharq\.(?![a-zA-Z0-9_'])", r"sharq"),
        (r"(?i)\bg'arb\.(?![a-zA-Z0-9_'])", r"g'arb"),

        (r"(?i)(?<![\w'])vil\.(?![a-zA-Z0-9_'])", r"viloyat"),
        (r"(?i)(?<![\w'])tum\.(?![a-zA-Z0-9_'])", r"tuman"),
        (r"(?i)(?<![\w'])sh\.(?![a-zA-Z0-9_'])", r"shahar"),
        (r"(?i)\bko'ch\.(?![a-zA-Z0-9_'])", r"ko'cha"),

        (r"(?i)\bva h\.k\b\.?", r"va hokazo"),
        (r"(?i)\bva b(?=\.)\b\.?", r"va boshqalar"),
        (r"(?i)(?<![\w'])sh\.k\b\.?", r"shu kabi"),
        (r"(?i)\bya'ni\b", r"ya'ni"),
        (r"(?i)\bmln\b\.?", r"million"),
        (r"(?i)\bmlrd\b\.?", r"milliard"),
        (r"(?i)\btel(?=\.)\b\.?", r"telefon"),
        (r"(?i)\bfaks\b\.?", r"faks"),

        (r"№", r"nomer "),
        (r"%", r" foiz"),
    ]

    final_rules = []
    UZBEK_UPPERCASE_CHARS = "A-ZА-ЯЁЎҚҒҲ"

    for p_str, r_str in replacements_definitions:
        idx_b_dot_q = p_str.rfind(r"\b\.?")
        if idx_b_dot_q != -1:
            part_after_b_dot_q = p_str[idx_b_dot_q + len(r"\b\.?"):]
            is_candidate_for_dot_preservation = False
            lookahead_assertion_suffix = ""
            if not part_after_b_dot_q:
                is_candidate_for_dot_preservation = True
            elif part_after_b_dot_q.startswith("(?") and part_after_b_dot_q.endswith(")"):
                is_candidate_for_dot_preservation = True
                lookahead_assertion_suffix = part_after_b_dot_q

            if is_candidate_for_dot_preservation:
                core_pattern_before_abbr_dot = p_str[:idx_b_dot_q]
                keep_dot_pattern_middle = rf"\b\.(?=\s+(?-i:[{UZBEK_UPPERCASE_CHARS}])(?!\s*\.))"
                pattern_keep_dot_str = (core_pattern_before_abbr_dot +
                                        keep_dot_pattern_middle +
                                        lookahead_assertion_suffix)
                replacement_keep_dot_str = r_str + "."
                final_rules.append((pattern_keep_dot_str, replacement_keep_dot_str))
        final_rules.append((p_str, r_str))

    processed_text = text
    for pattern, replacement in final_rules:
        try:
            processed_text = re.sub(pattern, replacement, processed_text)
        except re.error as e:
            print(f"Regex error with pattern: {pattern}")
            print(f"Error: {e}")
            continue


    uzbek_lowercase_chars_for_names = "a-zа-яёўқғҳ"
    chars_following_abbr_dot = UZBEK_UPPERCASE_CHARS + uzbek_lowercase_chars_for_names + "0-9"

    pattern_sh_no_space = fr"(?i)(?<![\w'])sh\.(?=[{chars_following_abbr_dot}])"
    processed_text = re.sub(pattern_sh_no_space, "shahar ", processed_text)


    pattern_vil_no_space = fr"(?i)(?<![\w'])vil\.(?=[{chars_following_abbr_dot}])"
    processed_text = re.sub(pattern_vil_no_space, "viloyat ", processed_text)

    pattern_tum_no_space = fr"(?i)(?<![\w'])tum\.(?=[{chars_following_abbr_dot}])"
    processed_text = re.sub(pattern_tum_no_space, "tuman ", processed_text)


    return processed_text


