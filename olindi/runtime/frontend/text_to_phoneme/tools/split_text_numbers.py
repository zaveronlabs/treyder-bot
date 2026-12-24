import re

def split_text_numbers(text):
    result = re.sub(r'([a-zA-Z])(\d)', r'\1 \2', text)
    result = re.sub(r'(\d)([a-zA-Z])', r'\1 \2', result)

    return result


