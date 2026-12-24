import re

from text_to_phoneme.phoneme_converter import uzbek_to_cmu_final, uzbek_to_cmu_strict_final, uzbek_to_ipa_final
from text_to_phoneme.text_normalization_for_tts import text_normalization_for_tts


def pipeline_text_to_phoneme(text, phoneme_format="ipa"):
    phoneme_format = phoneme_format.lower()
    converters = {
        "ipa": uzbek_to_ipa_final,
        "cmu": uzbek_to_cmu_final,
        "cmu_strict": uzbek_to_cmu_strict_final,
    }
    if phoneme_format not in converters:
        supported_formats = ", ".join(sorted(converters))
        raise ValueError(f"Unsupported phoneme_format: {phoneme_format!r}. Supported: {supported_formats}")
    phoneme_converter = converters[phoneme_format]

    normalized_text = text_normalization_for_tts(text)

    words = tokenize_text(normalized_text)

    phonemized_words = []

    for word in words:
        if is_punctuation_or_symbol(word):
            phonemized_words.append(word)
        else:
            phoneme = phoneme_converter(word)
            phonemized_words.append(phoneme)

    phonemized_text = ' '.join(phonemized_words)

    return normalized_text, phonemized_text


def tokenize_text(text):
    pattern = r"[\w']+|[^\w\s]"
    tokens = re.findall(pattern, text)

    return tokens


def is_punctuation_or_symbol(word):
    skip_chars = set(r"""!"#$%&()*+,-./:;<=>?@[\]^_`{|}~""" + '""''„"«»‹›')

    return all(char in skip_chars for char in word)


