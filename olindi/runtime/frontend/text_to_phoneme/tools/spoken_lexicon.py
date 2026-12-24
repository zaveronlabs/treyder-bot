
import re

LEXICON = {
    "SMS": "es-em-es", "IT": "ay-ti", "AI": "ey-ay", "SMM": "es-em-em", "HR": "eych-ar",
    "CRM": "si-ar-em", "ID": "ay-di", "VIP": "vip", "IELTS": "ayelts", "TOEFL": "tofl",
    "PDF": "pe-de-ef", "QR": "kyu-ar", "Wi-Fi": "vay-fay", "MRT": "em-er-te", "UZI": "uzi",
    "EKG": "e-ka-ge", "MSKT": "em-es-ka-te", "NDS": "en-de-es",
    "YouTube": "Yutub", "iPhone": "Ayfon", "WhatsApp": "Vatsap", "Google": "Gugl", "Zoom": "Zum",
    "Click": "Klik", "Payme": "Peymi", "Uzcard": "Uzkard", "BYD": "bi-vay-di",
    "Chevrolet": "Shevrole", "Excel": "Eksel", "Gmail": "Jimeyl",
}

_TERM_RE = re.compile(r"(?<![\w'-])(" + "|".join(sorted(map(re.escape, LEXICON), key=len, reverse=True))
                      + r")(?![\w'-])")
_PLACEHOLDER_RE = re.compile(r"zqterm([a-z]+)qz", re.IGNORECASE)


def _index_to_letters(index):
    letters = ""
    index += 1
    while index:
        index, rest = divmod(index - 1, 26)
        letters = chr(ord("a") + rest) + letters
    return letters


def hide_terms(text):
    found = []

    def replace(match):
        found.append(match.group(1))
        return f"zqterm{_index_to_letters(len(found) - 1)}qz"

    return _TERM_RE.sub(replace, text), found


def restore_terms(text, found):
    lookup = {_index_to_letters(i): LEXICON[term] for i, term in enumerate(found)}
    return _PLACEHOLDER_RE.sub(lambda match: lookup.get(match.group(1).lower(), match.group(0)), text)
