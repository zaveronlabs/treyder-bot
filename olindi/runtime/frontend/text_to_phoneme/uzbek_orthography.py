UZBEK_APOSTROPHE_VARIANTS = {
    "`": "'",
    "´": "'",
    "ʻ": "'",
    "ʼ": "'",
    "‘": "'",
    "’": "'",
}

LEGACY_UZBEK_SENTINELS = {
    "Ō": "O'",
    "ō": "o'",
    "Ḡ": "G'",
    "ḡ": "g'",
}


def normalize_uzbek_apostrophes(text: str) -> str:
    normalized = text
    for source, replacement in LEGACY_UZBEK_SENTINELS.items():
        normalized = normalized.replace(source, replacement)
    for source, replacement in UZBEK_APOSTROPHE_VARIANTS.items():
        normalized = normalized.replace(source, replacement)
    return normalized
