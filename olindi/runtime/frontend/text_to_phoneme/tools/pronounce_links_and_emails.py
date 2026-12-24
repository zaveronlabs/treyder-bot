import re

UZBEK_SYMBOLS = {
    '.': 'nuqta',
    '@': 'kuchukcha',
    '/': 'slesh',
    ':': 'ikki nuqta',
    '-': 'chiziqcha',
    '_': 'pastki chiziqcha',
    '?': 'savol belgisi',
    '=': 'tenglik belgisi',
    '&': 'va belgisi',
    '#': 'panjara',
    '%': 'foiz',
    '+': 'plyus'
}


def _convert_match_to_spoken_uzbek(match_obj):
    original_text = match_obj.group(0)
    final_spoken_segments = []
    current_text_to_process = original_text

    processed_prefix = False
    if current_text_to_process.startswith("https://"):
        final_spoken_segments.append("https")
        final_spoken_segments.append(UZBEK_SYMBOLS[':'])
        final_spoken_segments.append("ikkita")
        final_spoken_segments.append(UZBEK_SYMBOLS['/'])
        current_text_to_process = current_text_to_process[len("https://"):]
        processed_prefix = True
    elif current_text_to_process.startswith("http://"):
        final_spoken_segments.append("http")
        final_spoken_segments.append(UZBEK_SYMBOLS[':'])
        final_spoken_segments.append("ikkita")
        final_spoken_segments.append(UZBEK_SYMBOLS['/'])
        current_text_to_process = current_text_to_process[len("http://"):]
        processed_prefix = True

    if current_text_to_process.startswith("www."):
        final_spoken_segments.append("dablyu")
        final_spoken_segments.append("dablyu")
        final_spoken_segments.append("dablyu")
        final_spoken_segments.append(UZBEK_SYMBOLS['.'])
        current_text_to_process = current_text_to_process[len("www."):]
        processed_prefix = True

    if not processed_prefix or current_text_to_process:
        current_alnum_chunk = ""

        for char_code in current_text_to_process:
            if char_code.isalnum():
                current_alnum_chunk += char_code
            elif char_code in UZBEK_SYMBOLS:
                if current_alnum_chunk:
                    final_spoken_segments.append(current_alnum_chunk)
                    current_alnum_chunk = ""
                final_spoken_segments.append(UZBEK_SYMBOLS[char_code])
            else:
                if current_alnum_chunk:
                    final_spoken_segments.append(current_alnum_chunk)
                    current_alnum_chunk = ""
                final_spoken_segments.append(char_code)

        if current_alnum_chunk:
            final_spoken_segments.append(current_alnum_chunk)

    return " ".join(filter(None, final_spoken_segments))


def pronounce_links_and_emails(text):
    if not text:
        return ""
    email_pattern = r'\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Z|a-z]{2,}\b'
    url_pattern = r'\b(?:https?://|www\.)[\w\-\._~:/?#[\]@!\$&\'()*+,;=%]+\b'

    processed_text = re.sub(url_pattern, _convert_match_to_spoken_uzbek, text)
    processed_text = re.sub(email_pattern, _convert_match_to_spoken_uzbek, processed_text)
    return processed_text


