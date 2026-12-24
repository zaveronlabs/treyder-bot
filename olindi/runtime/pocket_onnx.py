#!/usr/bin/env python3
"""Gapiring v2 runtime: Uzbek TTS with role and manner tags from an ONNX bundle, numpy + onnxruntime + tokenizers, no PyTorch.

The loop: voice conditioning and the text prompt fill flow_lm_main's caches, then
one latent per step (NaN = BOS first): flow_lm_main -> conditioning + EOS logit; latent = noise + flow_lm_flow(c,
s=0, t=1, noise) (LSD, one step; noise ~ N(0, temperature)); EOS after >= 6 frames ends the line 1-3 frames
later; mimi_decoder turns latents into 24 kHz audio as they come (first frame alone, for first audio).
Text goes through pocket_text (role + style symbols glued before it, event tags as symbols).
New in v2: the narrator role with its genres, the serious manner, pace, the hesitation switch; English words
go to the model as written, so there is no dictionary.

  python pocket_onnx.py --bundle DIR --voice f1 --role assistant --manner warm [--pace slow] [--normalize literary]
                        --text "..." --out x.wav
"""

from __future__ import annotations

import argparse
import json
import os
import re
import time
from pathlib import Path

# ONNX Runtime's official builds (seen with 1.32 on Linux; 1.23 has none) send usage events to Microsoft by default.
# Only this variable, set before the library is loaded, stops it; a value the user set is left alone.
os.environ.setdefault("ORT_DISABLE_TELEMETRY", "1")

import numpy as np  # noqa: E402
import onnxruntime as ort  # noqa: E402

EVENTS = {"[laugh]": "§", "[pause]": "¦", "[breath]": "¶", "[sigh]": "¤"}
# roles and manners by name: operator, assistant, and emotional mode
ROLES = {"operator": "\u2460", "assistant": "\u2462", "emotional": "\u2461"}   # emotional: a caller with a feeling
# assistant: a lively helper, may hesitate a little as people do; assistant_formal: the same helper in an even, measured delivery
ROLES["assistant_formal"] = "\u2463"
ROLES["narrator"] = "\u247a"   # v2: reads a longer text aloud; its manner is the genre
MANNERS = {"calm": "\u2464", "neutral": "\u2472", "warm": "\u2473", "cheerful": "\u2474", "empathetic": "\u2475",
           "dictation": "\u2476", "persuasive": "\u2477", "brisk": "\u2478", "soothing": "\u2479", "angry": "\u246c", "upset": "\u246e", "irritated": "\u246b", "worried": "\u246d", "tired": "\u2470", "sceptical": "\u246f", "confused": "\u2469", "hurried": "\u246a", "joking": "\u2466", "grateful": "\u2467", "curious": "\u2468", "friendly": "\u2465", "elderly": "\u2471",
           "serious": "\u247b", "book": "\u247c", "article": "\u247d", "news": "\u247e", "tale": "\u247f"}   # v2
ROLE_MANNERS = {"operator": ("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "persuasive", "brisk", "serious"),
                "assistant": ("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "soothing", "serious"),
                "assistant_formal": ("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "soothing", "serious"),
                "narrator": ("book", "article", "news", "tale"),
                "emotional": ("angry", "upset", "irritated", "worried", "tired", "sceptical", "confused", "hurried", "joking", "grateful", "curious", "friendly", "calm", "elderly")}


DEFAULT_MANNER = {"narrator": "book"}   # every other role: neutral
PACES = {"slow": "\u2480", "fast": "\u2481"}
# the manners a pace goes with, by role (the narrator: a slow article, fast news)
PACE_MANNERS = {"operator": {p: ("neutral", "warm", "cheerful", "calm", "persuasive") for p in PACES},
                "assistant": {p: ("neutral", "warm", "cheerful", "calm") for p in PACES},
                "assistant_formal": {p: ("neutral", "warm", "cheerful", "calm") for p in PACES},
                "narrator": {"slow": ("article",), "fast": ("news",)}}
SERIOUS, HESITANT = "\u247b", "\u2482"
SERIOUS_GENRES = ("article", "news")   # narrator, serious=True
# the lively assistant with the small hesitations of live speech (v1's assistant); without the mark it is fluent
HESITANT_MANNERS = ("neutral", "warm", "cheerful", "empathetic", "calm", "dictation", "soothing")
# a piece of a longer text, in characters (split_text): a sentence or two for the dialogue roles, a short paragraph for the narrator
PIECE = {"narrator": (280, 340)}


def tags_for(role: str, manner: str | None = None, pace: str | None = None, serious: bool = False, hesitant: bool = False) -> str:
    """The symbols the model reads before the text: role, manner (the narrator's genre), then the optional marks.
    pace: "slow" | "fast"; serious: the narrator's article and news in a serious tone (the other roles have the manner
    "serious"); hesitant: the lively assistant with small hesitations. One optional mark at a time."""
    manner = manner or DEFAULT_MANNER.get(role, "neutral")
    if role not in ROLE_MANNERS or manner not in ROLE_MANNERS[role]:
        raise ValueError(f"role/manner {role}/{manner}: choose from {ROLE_MANNERS}")
    if (pace is not None) + bool(serious) + bool(hesitant) > 1:
        raise ValueError("pace, serious and hesitant do not combine: give one of them")
    tags = ROLES[role] + MANNERS[manner]
    if pace is not None:
        if manner not in PACE_MANNERS.get(role, {}).get(pace, ()):
            raise ValueError(f"pace {pace!r} with {role}/{manner}: choose from {PACE_MANNERS}")
        tags += PACES[pace]
    if serious:
        if role != "narrator" or manner not in SERIOUS_GENRES:
            raise ValueError(f"serious=True is for the narrator's {SERIOUS_GENRES}; the other roles take manner='serious'")
        tags += SERIOUS
    if hesitant:
        if role != "assistant" or manner not in HESITANT_MANNERS:
            raise ValueError(f"hesitant=True is for role 'assistant' with {HESITANT_MANNERS}")
        tags += HESITANT
    return tags
# Uzbek o' and g' as phone keyboards and editors write them (U+02BB, U+02BC, curly quotes, a prime, a backtick): the model
# was taught the plain "'"
_APOSTROPHES = str.maketrans({c: "'" for c in "ʻʼ‘’′ʹ`"})
_EVENT = re.compile(r"\s*(\[(?:laugh|pause|breath|sigh)\])\s*")
_MAP = str.maketrans({"…": "...", "«": "", "»": "", '"': "", "“": "", "”": "", "„": "", "(": "", ")": "", ":": ",", ";": ","})
_DASH = re.compile(r"\s+[—–-]\s+|[—–]")


def pocket_text(text: str, tags: str = "") -> str:
    """The text front: punctuation normalised, event tags as symbols, the role and manner symbols in front."""
    text = _DASH.sub(", ", text.translate(_APOSTROPHES).translate(_MAP))
    text = re.sub(r"\s+([,.!?])", r"\1", re.sub(r",(\s*,)+", ",", text))
    text = _EVENT.sub(lambda m: EVENTS[m.group(1)], " ".join(text.split()))
    return tags + text.strip()


# The white space a text is cut at, spelt out so that the Python, JavaScript, Kotlin and Swift runtimes cut alike
# (their own "\s" classes differ); lengths below are in code points.
_WS = "[ \\t\\n\\x0b\\f\\r\\x85\\xa0\\u1680\\u2000-\\u200a\\u2028\\u2029\\u202f\\u205f\\u3000]"
_SENTENCE = re.compile(f'(?<=[.!?\\u2026])["\\u201d\\u00bb)]*{_WS}+|\\n+')
_CLAUSE = re.compile(f"(?<=[,;:]){_WS}+|{_WS}+[\\u2014\\u2013-]{_WS}+")
_TRIM = re.compile(f"^{_WS}+|{_WS}+$")
_TAIL = re.compile("[,;:]+$")


def split_text(text: str, limit: int = 150, hard: int = 240) -> list[str]:
    """The pieces a longer text is spoken in. The model speaks one sentence or a short paragraph well and loses the
    thread on more (a ten-sentence paragraph in one call came out as two minutes of mumbling), so sentences are
    packed into pieces of at most `limit` characters; a text within the limit stays whole, and a single sentence
    longer than `hard` is cut at its commas."""
    text = _TRIM.sub("", text)
    if len(text) <= limit:
        return [text] if text else []
    sentences = []
    for s in (_TRIM.sub("", x) for x in _SENTENCE.split(text)):
        if not s:
            continue
        if len(s) <= hard:
            sentences.append(s)
            continue
        part = ""
        clauses = [c for c in (_TRIM.sub("", x) for x in _CLAUSE.split(s)) if c]
        for clause in [_TAIL.sub("", c) for c in clauses[:-1]] + clauses[-1:]:
            if part and len(part) + 2 + len(clause) > limit:
                sentences.append(part)
                part = clause
            else:
                part = f"{part}, {clause}" if part else clause
        if part:
            sentences.append(part)
    pieces = []
    for s in sentences:
        if pieces and len(pieces[-1]) + 1 + len(s) <= limit:
            pieces[-1] += " " + s
        else:
            pieces.append(s)
    return pieces


class PocketONNX:
    def __init__(self, bundle: str | Path, threads: int = 2, suffix: str = "", lexicon: str | Path | None = None,
                 normalize: str | None = None):
        from tokenizers import Tokenizer

        if lexicon:   # an argument of v1, kept so that v1 code runs: v2 reads English words as they are written
            import warnings

            warnings.warn("the dictionary (lexicon) is ignored: Gapiring v2 reads English words as they are written", UserWarning, stacklevel=2)

        # normalize="literary" | "conversational": the text front (text_front.py) reads numbers, dates, money and phone
        # numbers out and cleans the text, leaving English words as written; None feeds the text as written
        self.normalize = normalize
        if normalize:
            import text_front

            self._prepare = text_front.prepare

        self.dir = Path(bundle)
        self.meta = json.loads((self.dir / "bundle.json").read_text())
        opt = ort.SessionOptions()
        opt.intra_op_num_threads, opt.inter_op_num_threads = threads, 1
        opt.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL

        def session(name):   # the asked suffix, else fp32, else int8 (the v2 release ships int8 only)
            path = next((p for s in (suffix, "", "_int8") if (p := self.dir / f"{name}{s}.onnx").exists()), None)
            if path is None:
                raise FileNotFoundError(f"{name}*.onnx not in {self.dir}")
            return ort.InferenceSession(str(path), opt, providers=["CPUExecutionProvider"])

        self.text_cond, self.main, self.flow, self.dec = (session(n) for n in ("text_conditioner", "flow_lm_main", "flow_lm_flow", "mimi_decoder"))
        self.tok = Tokenizer.from_file(str(self.dir / "tokenizer.json"))
        self.ldim, self.dim = self.meta["latent_dim"], self.meta["conditioning_dim"]
        self.voices: dict[str, list[np.ndarray]] = {}

    @staticmethod
    def _init(manifest: list[dict]) -> list[np.ndarray]:
        out = []
        for m in manifest:
            dtype = {"float32": np.float32, "int64": np.int64, "bool": np.bool_}[m["dtype"]]
            out.append(np.ones(m["shape"], dtype) if m["fill"] == "ones" else np.zeros(m["shape"], dtype))
        return out

    def _main(self, sequence: np.ndarray, text_emb: np.ndarray, states: list[np.ndarray]):
        feed = {"sequence": sequence, "text_embeddings": text_emb}
        feed.update({m["input_name"]: s for m, s in zip(self.meta["flow_lm_state_manifest"], states)})
        cond, eos, *new = self.main.run(None, feed)
        return cond, float(eos.reshape(-1)[0]), new

    def voice_state(self, voice: str) -> list[np.ndarray]:
        """The voice's conditioning (precomputed from its fixed clip, voices/<voice>.npy) run through the backbone once."""
        if voice not in self.voices:
            emb = np.load(self.dir / "voices" / f"{voice}.npy").astype(np.float32)
            _, _, st = self._main(np.zeros((1, 0, self.ldim), np.float32), emb, self._init(self.meta["flow_lm_state_manifest"]))
            self.voices[voice] = st
        return self.voices[voice]

    def prepared(self, text: str) -> str:
        """The text as the voice gets it: through the normaliser when it is on; always with the apostrophe variants
        of o' and g' as the plain one."""
        if self.normalize:
            return self._prepare(text, register=self.normalize)
        return text.translate(_APOSTROPHES)

    def tokens(self, text: str, tags: str, prepared: bool = False) -> list[int]:
        if not prepared and self.normalize:
            text = self._prepare(text, register=self.normalize)
        t = pocket_text(text, tags)
        if t[-1] not in ".!?…":
            t += "."
        return self.tok.encode(t).ids

    def speak(self, text: str, voice: str = "f1", role: str = "assistant", manner: str | None = None, pause: float = 0.25,
              pace: str | None = None, serious: bool = False, hesitant: bool = False, **kw):
        """A text of any length with the role and the manner by name: yields 24 kHz float32 chunks. A longer text is
        spoken piece by piece (split_text), `pause` seconds apart; a sentence or a short paragraph is one piece."""
        tags = tags_for(role, manner, pace, serious, hesitant)
        gap = np.zeros(int(pause * self.meta["sample_rate"]), np.float32)
        for i, piece in enumerate(split_text(self.prepared(text), *PIECE.get(role, ()))):
            if i and len(gap):
                yield gap
            yield from self.stream(piece, tags, voice, prepared=True, **kw)

    def stream(self, text: str, tags: str, voice: str, seed: int = 0, temperature: float | None = None, chunk_frames: int = 3,
               prepared: bool = False):
        """Yield float32 audio chunks (24 kHz) of one line: the first after one latent, then every chunk_frames."""
        m = self.meta
        rng = np.random.default_rng(seed)
        std = float(np.sqrt(m["temperature"] if temperature is None else temperature))
        ids = self.tokens(text, tags, prepared)
        emb = self.text_cond.run(None, {"token_ids": np.array([ids], np.int64)})[0]
        _, _, st = self._main(np.zeros((1, 0, self.ldim), np.float32), emb, self.voice_state(voice))
        max_gen = int((len(ids) / m["tokens_per_second_estimate"] + m["gen_seconds_padding"]) * m["frame_rate"])
        after = (3 if len(text.split()) <= 4 else 1) + 2
        dstate = self._init(m["mimi_state_manifest"])
        seq = np.full((1, 1, self.ldim), np.nan, np.float32)
        empty = np.zeros((1, 0, self.dim), np.float32)
        s0, s1 = np.zeros((1, 1), np.float32), np.ones((1, 1), np.float32)
        pending, eos_step, first = [], None, True

        def decode(latents):
            nonlocal dstate
            feed = {"latent": np.concatenate(latents, axis=1)}
            feed.update({x["input_name"]: s for x, s in zip(m["mimi_state_manifest"], dstate)})
            audio, *dstate = self.dec.run(None, feed)
            return audio.reshape(-1)

        for step in range(max_gen):
            cond, eos, st = self._main(seq, empty, st)
            if eos > m["eos_threshold"] and eos_step is None and step >= m["min_frames_before_eos"]:
                eos_step = step
            if eos_step is not None and step >= eos_step + after:
                break
            noise = (rng.standard_normal((1, self.ldim)) * std).astype(np.float32)
            latent = noise + self.flow.run(None, {"c": cond, "s": s0, "t": s1, "x": noise})[0]
            seq = latent[:, None, :]
            pending.append(seq)
            if first or len(pending) >= chunk_frames:
                audio = decode(pending)
                pending = []
                if first:
                    n = min(m["fade_in_samples"], len(audio))
                    audio[:n] *= np.linspace(0, 1, m["fade_in_samples"], dtype=np.float32)[:n]
                    first = False
                yield audio
        if pending:
            yield decode(pending)


def main() -> None:
    import soundfile as sf

    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--bundle", required=True)
    parser.add_argument("--text", required=True)
    parser.add_argument("--voice", default="f1")
    parser.add_argument("--role", default="assistant", choices=sorted(ROLE_MANNERS))
    parser.add_argument("--manner", choices=sorted(MANNERS), help="default: neutral; for the narrator the genre, default book")
    parser.add_argument("--pace", choices=sorted(PACES))
    parser.add_argument("--serious", action="store_true", help="the narrator's article or news in a serious tone")
    parser.add_argument("--hesitant", action="store_true", help="the lively assistant with small hesitations")
    parser.add_argument("--normalize", choices=("literary", "conversational"), help="numbers, dates, money to words (text_front.py)")
    parser.add_argument("--lexicon", help="an option of v1, ignored: v2 reads English words as they are written")
    parser.add_argument("--out", required=True)
    parser.add_argument("--threads", type=int, default=2)
    parser.add_argument("--suffix", default="", help="e.g. _int8 for the quantized graphs")
    parser.add_argument("--seed", type=int, default=0)
    args = parser.parse_args()
    tts = PocketONNX(args.bundle, args.threads, args.suffix, args.lexicon, args.normalize)
    tts.voice_state(args.voice)
    started, first, chunks = time.perf_counter(), None, []
    for chunk in tts.speak(args.text, args.voice, args.role, args.manner, pace=args.pace, serious=args.serious, hesitant=args.hesitant, seed=args.seed):
        first = first or time.perf_counter() - started
        chunks.append(chunk)
    total = time.perf_counter() - started
    audio = np.concatenate(chunks)
    sf.write(args.out, audio, tts.meta["sample_rate"])
    print(json.dumps({"first_audio_ms": round(1000 * first, 1), "seconds": round(len(audio) / tts.meta["sample_rate"], 2), "rtf": round(total / (len(audio) / tts.meta["sample_rate"]), 3)}))


if __name__ == "__main__":
    main()
