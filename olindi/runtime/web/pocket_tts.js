// Gapiring Edge v2 browser runtime (onnxruntime-web, WebAssembly): the loop of pocket_onnx.py.
import { UnigramTokenizer, pocketText, tagsFor, splitText, PIECE } from "./pocket_text.js";
export { ROLES, MANNERS, ROLE_MANNERS, PACES, PACE_MANNERS, tagsFor, splitText } from "./pocket_text.js";

const ort = globalThis.ort;

function mulberry32(seed) {
  return () => { seed |= 0; seed = (seed + 0x6d2b79f5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}

export class PocketTTS {
  async load(base, onProgress = () => {}) {
    const get = async (p) => { const r = await fetch(base + p); if (!r.ok) throw new Error(p + " " + r.status); return r; };
    this.meta = await (await get("bundle.json")).json();
    this.tok = new UnigramTokenizer(await (await get("tokenizer.json")).json());
    ort.env.wasm.numThreads = globalThis.crossOriginIsolated ? Math.min(4, navigator.hardwareConcurrency || 2) : 1;
    const opts = { executionProviders: ["wasm"], graphOptimizationLevel: "all" };
    const names = ["text_conditioner", "flow_lm_main", "flow_lm_flow", "mimi_decoder"];
    this.s = {};
    let done = 0;
    for (const n of names) {
      const r = await get(`${n}_int8.onnx`);
      const total = Number(r.headers.get("content-length")) || 0, reader = r.body.getReader(), parts = [];
      let got = 0;
      for (;;) { const { done: d, value } = await reader.read(); if (d) break; parts.push(value); got += value.length; onProgress(n, done + got, total); }
      const buf = new Uint8Array(got); let o = 0; for (const p of parts) { buf.set(p, o); o += p.length; }
      done += got;
      this.s[n] = await ort.InferenceSession.create(buf, opts);
    }
    this.voices = {};
    for (const [v, shape] of Object.entries(this.meta.voice_shapes)) {
      const data = new Float32Array(await (await get(`voices/${v}.bin`)).arrayBuffer());
      this.voices[v] = { emb: new ort.Tensor("float32", data, shape), state: null };
    }
    this.ldim = this.meta.latent_dim; this.dim = this.meta.conditioning_dim;
    return this;
  }

  initState(manifest) {
    return manifest.map((m) => {
      const size = m.shape.reduce((a, b) => a * b, 1);
      if (m.dtype === "int64") return new ort.Tensor("int64", new BigInt64Array(size), m.shape);
      if (m.dtype === "bool") return new ort.Tensor("bool", new Uint8Array(size).fill(m.fill === "ones" ? 1 : 0), m.shape);
      return new ort.Tensor("float32", new Float32Array(size), m.shape);
    });
  }

  async main(sequence, textEmb, states) {
    const feed = { sequence, text_embeddings: textEmb };
    this.meta.flow_lm_state_manifest.forEach((m, i) => { feed[m.input_name] = states[i]; });
    const out = await this.s.flow_lm_main.run(feed);
    return [out.conditioning, out.eos_logit.data[0], this.meta.flow_lm_state_manifest.map((m) => out[m.output_name])];
  }

  async voiceState(v) {
    const voice = this.voices[v];
    if (!voice.state) {
      const empty = new ort.Tensor("float32", new Float32Array(0), [1, 0, this.ldim]);
      voice.state = (await this.main(empty, voice.emb, this.initState(this.meta.flow_lm_state_manifest)))[2];
    }
    return voice.state;
  }

  // speak() with the role and the manner by name: await tts.say(text, onChunk, { voice: "f1", role: "assistant", manner: "warm" })
  // marks: { pace: "slow" | "fast" }, { serious: true } (narrator's article and news), { hesitant: true } (lively assistant)
  // A text of any length: a longer one is spoken piece by piece (splitText), `pause` seconds of silence apart.
  async say(text, onChunk, { voice = "f1", role = "assistant", manner, pace, serious, hesitant, pause = 0.25, ...opts } = {}) {
    const tags = tagsFor(role, manner, { pace, serious, hesitant }), pieces = splitText(text, ...(PIECE[role] ?? []));
    const t0 = performance.now(), rate = this.meta.sample_rate;
    let firstMs = null, seconds = 0;
    for (let i = 0; i < pieces.length && !opts.shouldStop?.(); i++) {
      if (i && pause > 0) { onChunk(new Float32Array(Math.round(pause * rate))); seconds += pause; }
      const r = await this.speak(pieces[i], tags, voice, onChunk, opts);
      firstMs ??= r.firstMs; seconds += r.seconds;
    }
    return { firstMs, seconds, rtf: seconds ? (performance.now() - t0) / 1000 / seconds : 0, pieces: pieces.length };
  }

  // onChunk(Float32Array audio 24 kHz); returns {firstMs, seconds, rtf}
  async speak(text, tags, voice, onChunk, { seed = 1, chunkFrames = 3, shouldStop = () => false } = {}) {
    const m = this.meta, rand = mulberry32(seed), std = Math.sqrt(m.temperature);
    const t0 = performance.now();
    let t = pocketText(text, tags);
    if (!".!?…".includes(t[t.length - 1])) t += ".";
    const ids = this.tok.encode(t);
    const emb = (await this.s.text_conditioner.run({ token_ids: new ort.Tensor("int64", BigInt64Array.from(ids.map(BigInt)), [1, ids.length]) })).text_embeddings;
    const emptySeq = new ort.Tensor("float32", new Float32Array(0), [1, 0, this.ldim]);
    let st = (await this.main(emptySeq, emb, await this.voiceState(voice)))[2];
    const maxGen = Math.floor((ids.length / m.tokens_per_second_estimate + m.gen_seconds_padding) * m.frame_rate);
    const after = (text.split(/\s+/).filter(Boolean).length <= 4 ? 3 : 1) + 2;
    let dstate = this.initState(m.mimi_state_manifest);
    let seq = new ort.Tensor("float32", new Float32Array(this.ldim).fill(NaN), [1, 1, this.ldim]);
    const emptyTxt = new ort.Tensor("float32", new Float32Array(0), [1, 0, this.dim]);
    const s0 = new ort.Tensor("float32", new Float32Array([0]), [1, 1]), s1 = new ort.Tensor("float32", new Float32Array([1]), [1, 1]);
    let pending = [], eosStep = null, first = true, firstMs = null, samples = 0;
    const decode = async (lat) => {
      const data = new Float32Array(lat.length * this.ldim); lat.forEach((l, i) => data.set(l, i * this.ldim));
      const feed = { latent: new ort.Tensor("float32", data, [1, lat.length, this.ldim]) };
      m.mimi_state_manifest.forEach((x, i) => { feed[x.input_name] = dstate[i]; });
      const out = await this.s.mimi_decoder.run(feed);
      dstate = m.mimi_state_manifest.map((x) => out[x.output_name]);
      return new Float32Array(out.audio.data);
    };
    const emit = (audio) => {
      if (first) { const n = Math.min(m.fade_in_samples, audio.length); for (let i = 0; i < n; i++) audio[i] *= i / m.fade_in_samples; first = false;
        firstMs = performance.now() - t0; }
      samples += audio.length; onChunk(audio);
    };
    for (let step = 0; step < maxGen && !shouldStop(); step++) {
      const [cond, eos, ns] = await this.main(seq, emptyTxt, st);
      st = ns;
      if (eos > m.eos_threshold && eosStep === null && step >= m.min_frames_before_eos) eosStep = step;
      if (eosStep !== null && step >= eosStep + after) break;
      const noise = new Float32Array(this.ldim);
      for (let i = 0; i < this.ldim; i += 2) {   // Box-Muller pairs
        const u = Math.max(rand(), 1e-12), v = rand(), r = Math.sqrt(-2 * Math.log(u)) * std;
        noise[i] = r * Math.cos(2 * Math.PI * v); if (i + 1 < this.ldim) noise[i + 1] = r * Math.sin(2 * Math.PI * v);
      }
      const flow = (await this.s.flow_lm_flow.run({ c: cond, s: s0, t: s1, x: new ort.Tensor("float32", noise, [1, this.ldim]) })).flow_dir.data;
      const latent = new Float32Array(this.ldim); for (let i = 0; i < this.ldim; i++) latent[i] = noise[i] + flow[i];
      seq = new ort.Tensor("float32", latent, [1, 1, this.ldim]);
      pending.push(latent);
      if (first || pending.length >= chunkFrames) { emit(await decode(pending)); pending = []; }
    }
    if (pending.length) emit(await decode(pending));
    const seconds = samples / m.sample_rate;
    return { firstMs, seconds, rtf: (performance.now() - t0) / 1000 / Math.max(seconds, 1e-6) };
  }
}
