import re


def convert_currency_to_text(text: str) -> str:

    currency_rules = [
        {"abbr": "USD", "name": "dollar", "symbols": ["$"]},
        {"abbr": "EUR", "name": "yevro", "symbols": ["€", "EUR"]},
        {"abbr": "GBP", "name": "funt sterling", "symbols": ["£"]},
        {"abbr": "UZS", "name": "so'm", "symbols": []},
        {"abbr": "RUB", "name": "rubl", "symbols": ["₽"]},
        {"abbr": "KZT", "name": "tenge", "symbols": ["₸"]},
        {"abbr": "CNY", "name": "yuan", "symbols": ["CN¥"]},
        {"abbr": "JPY", "name": "iyena", "symbols": ["¥"]},
    ]

    processed_text = text

    number_pattern = r"((?:\d{1,3}(?:[,']\d{3})+|\d+)(?:\.\d+)?)"

    for rule in currency_rules:
        full_name = rule["name"]
        abbr_val = rule["abbr"]

        abbr_regex = re.compile(rf"{number_pattern}\s*{abbr_val}\b", re.IGNORECASE)
        processed_text = abbr_regex.sub(rf"\1 {full_name}", processed_text)

        for symbol in rule["symbols"]:
            escaped_symbol = re.escape(symbol)

            symbol_before_regex = re.compile(rf"{escaped_symbol}\s*({number_pattern})")
            processed_text = symbol_before_regex.sub(rf"\1 {full_name}", processed_text)

            symbol_after_regex = re.compile(rf"({number_pattern})\s*{escaped_symbol}")
            processed_text = symbol_after_regex.sub(rf"\1 {full_name}", processed_text)

    return processed_text


