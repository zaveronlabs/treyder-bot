import re

from text_to_phoneme.uzbek_orthography import normalize_uzbek_apostrophes


def standardize_number_dashes(text):
    dash_symbols = ['-', '–', '—', '−', '‐', '‑', '⁃', '⁻', '₋']

    escaped_dashes = [re.escape(d) for d in dash_symbols]
    dash_pattern_part = '(?:' + '|'.join(escaped_dashes) + ')'

    pattern = f'(\\d+)\\s*{dash_pattern_part}\\s*(\\w+)'
    text = re.sub(pattern, r'\1-\2', text)

    return text


def turkish_to_uzbek(text):
    replacements = {
        'ç': 'ch',
        'Ç': 'Ch',
        'ş': 'sh',
        'Ş': 'Sh',
        'ğ': 'g',
        'Ğ': 'G',
        'ı': 'i',
        'İ': 'I',
        'ö': 'o',
        'Ö': 'O',
        'ü': 'u',
        'Ü': 'U'
    }

    for turkish, uzbek in replacements.items():
        text = text.replace(turkish, uzbek)

    return text


def cyrillic_to_latin(text):
    mapping = {
        'а': 'a', 'А': 'A',
        'б': 'b', 'Б': 'B',
        'в': 'v', 'В': 'V',
        'г': 'g', 'Г': 'G',
        'д': 'd', 'Д': 'D',
        'е': 'e', 'Е': 'E',
        'ё': 'yo', 'Ё': 'Yo',
        'ж': 'j', 'Ж': 'J',
        'з': 'z', 'З': 'Z',
        'и': 'i', 'И': 'I',
        'й': 'y', 'Й': 'Y',
        'к': 'k', 'К': 'K',
        'л': 'l', 'Л': 'L',
        'м': 'm', 'М': 'M',
        'н': 'n', 'Н': 'N',
        'о': 'o', 'О': 'O',
        'п': 'p', 'П': 'P',
        'р': 'r', 'Р': 'R',
        'с': 's', 'С': 'S',
        'т': 't', 'Т': 'T',
        'у': 'u', 'У': 'U',
        'ф': 'f', 'Ф': 'F',
        'х': 'x', 'Х': 'X',
        'ц': 'ts', 'Ц': 'Ts',
        'ч': 'ch', 'Ч': 'Ch',
        'ш': 'sh', 'Ш': 'Sh',
        'щ': 'sch', 'Щ': 'Sch',
        'ъ': ''', 'Ъ': ''',
        'ы': 'y', 'Ы': 'Y',
        'э': 'e', 'Э': 'E',
        'ю': 'yu', 'Ю': 'Yu',
        'я': 'ya', 'Я': 'Ya',
        'ў': 'o\'', 'Ў': 'O\'',
        'қ': 'q', 'Қ': 'Q',
        'ғ': 'g\'', 'Ғ': 'G\'',
        'ҳ': 'h', 'Ҳ': 'H',
        'ь': '', 'Ь': ''
    }

    text = text.replace('Ья', 'Ya').replace('ья', 'ya')
    text = text.replace('Ьи', 'Yi').replace('ьи', 'yi')
    text = text.replace('Ьо', 'Yo').replace('ьо', 'yo')
    text = text.replace('Ьу', 'Yu').replace('ьу', 'yu')

    for cyrillic, latin in mapping.items():
        text = text.replace(cyrillic, latin)

    text = re.sub(r'[А-Яа-яЁёЎўҚқҒғҲҳ]', '', text)

    return text


def ensure_sentence_endings(text):
    text = re.sub(r'([?!])\s*\.+\s*(\w)', r'\1 \2', text)

    return text


def fix_multiple_periods(text):
    text = re.sub(r'([.!?])\s*\.+\s*(?=\w)', r'\1 ', text)
    text = re.sub(r'(?<=\w)\s*\.{2,}\s*(?=\w)', r'. ', text)
    text = re.sub(r'([.!?])\s*\.+\n', r'\1\n', text)
    text = re.sub(r'([.!?])\s*\.+$', r'\1', text)
    text = re.sub(r'\.{2,}(?!\w)', '.', text)
    text = re.sub(r'(?<=\w)\.{2,}', '.', text)

    return text


def standartize_text(text):
    text = normalize_uzbek_apostrophes(text)
    text = standardize_number_dashes(text)
    text = re.sub(r'(\d+)-(\w+)', r'NUM_DASH_\1_\2', text)

    text = text.replace('"', '"').replace('"', '"').replace('„', '"')
    text = text.replace(''', "'").replace(''', "'").replace('`', "'") \
        .replace('´', "'").replace('ʻ', "'").replace('ʼ', "'").replace("‘","'")

    text = fix_multiple_periods(text)
    text = text.replace("...", ".").replace("..", ".")

    text = cyrillic_to_latin(text)

    pattern = r'[^a-zA-Z0-9\s\'\!\?\,\.NUM_DASH_]'
    text = re.sub(pattern, ' ', text)

    while '  ' in text:
        text = text.replace('  ', ' ')
    text = text.strip()

    text = re.sub(r'NUM_DASH_(\d+)_(\w+)', r'\1-\2', text)

    text = ensure_sentence_endings(text)
    text = re.sub(r'\n+', '\n', text).strip()

    return text


def normalize_text(text: str) -> str:
    text = normalize_uzbek_apostrophes(text)

    text = re.sub(r'g[`\']', "g'", text)
    text = re.sub(r'o[`\']', "o'", text)

    text = standardize_number_dashes(text)
    text = re.sub(r'(\d+)-(\w+)', r'NUM_DASH_\1_\2', text)

    text = text.replace('-', ' ')

    text = re.sub(r'[^a-zA-Z0-9\s\'.,?!NUM_DASH_]', '', text)

    text = re.sub(r'\.{2,}', '.', text)
    text = re.sub(r'\s+', ' ', text)

    text = re.sub(r'NUM_DASH_(\d+)_(\w+)', r'\1-\2', text)
    text = text.strip()

    return text


def full_normalize(text):
    text = turkish_to_uzbek(text)
    text = standartize_text(text)
    text = normalize_text(text)
    return text


def handle_uzb_letters(text: str) -> str:
    return text.replace("o'", "ō").replace("g'", "ḡ").replace("O'", "Ō").replace("G'", "Ḡ")

def add_space_around_symbols(text: str) -> str:
    if not isinstance(text, str):
        raise TypeError("Input must be a string.")

    pattern = r"([^\w\s'])|(?<!\w)'|'(?!\w)"

    text_with_spaces = re.sub(pattern, r' \g<0> ', text)

    cleaned_text = re.sub(r'\s+', ' ', text_with_spaces)

    return cleaned_text.strip()


