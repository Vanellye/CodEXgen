import { createHash } from "node:crypto";
import fs from "node:fs";

export const PROFILE = "yoro-star-exchange/1";
export const ZERO_TOKEN = "☆";
export const POSSIBILITY_MARKER = "·";
const ROLE = "positive-possibility";

const sha256 = bytes => createHash("sha256").update(bytes).digest("hex");

export function encodeExchange(input) {
  const bytes = Uint8Array.from(input);
  const digest = sha256(bytes);
  const tokens = Array.from(bytes, byte => byte === 0 ? ZERO_TOKEN : byte.toString(16).padStart(2, "0").toUpperCase());
  const possibilities = [];
  bytes.forEach((byte, offset) => {
    if (byte === 0) possibilities.push({ marker: POSSIBILITY_MARKER, source_sha256: digest, byte_offset: offset, role: ROLE });
  });
  return { profile: PROFILE, source_sha256: digest, byte_length: bytes.length, tokens, possibilities };
}

export function decodeExchange(exchange) {
  if (!exchange || exchange.profile !== PROFILE) throw new Error("Unsupported exchange profile");
  if (!Number.isSafeInteger(exchange.byte_length) || exchange.byte_length < 0) throw new Error("Invalid byte length");
  if (!/^[0-9a-f]{64}$/u.test(exchange.source_sha256)) throw new Error("Invalid source digest");
  if (!Array.isArray(exchange.tokens) || exchange.tokens.length !== exchange.byte_length) throw new Error("Token count mismatch");
  if (!Array.isArray(exchange.possibilities)) throw new Error("Invalid possibility records");
  const zeroOffsets = [];
  const bytes = exchange.tokens.map((token, offset) => {
    if (token === ZERO_TOKEN) { zeroOffsets.push(offset); return 0; }
    if (typeof token !== "string" || !/^(?!00$)[0-9A-F]{2}$/u.test(token)) throw new Error("Invalid byte token at offset " + offset);
    return Number.parseInt(token, 16);
  });
  if (exchange.possibilities.length !== zeroOffsets.length) throw new Error("Possibility record count mismatch");
  exchange.possibilities.forEach((record, i) => {
    if (!record || record.marker !== POSSIBILITY_MARKER || record.role !== ROLE ||
        record.source_sha256 !== exchange.source_sha256 || record.byte_offset !== zeroOffsets[i]) {
      throw new Error("Invalid positive-possibility provenance at record " + i);
    }
  });
  const result = Uint8Array.from(bytes);
  if (sha256(result) !== exchange.source_sha256) throw new Error("Source digest mismatch");
  return result;
}

export function interpretSemanticState(state) {
  if (!state || typeof state !== "object" || typeof state.kind !== "string") throw new Error("Invalid semantic state");
  switch (state.kind) {
    case "signed":
      if (!Number.isSafeInteger(state.value)) throw new Error("Signed value must be a safe integer");
      return { kind: "signed", raw_value: state.value,
        positive_role: state.value < 0 ? "boundary-signal" : state.value === 0 ? "origin-reference" : "forward-magnitude" };
    case "null": return { kind: "null", positive_role: "explicit-absence" };
    case "void": return { kind: "void", positive_role: "intentional-no-return" };
    case "gap":
      if (!Number.isSafeInteger(state.capacity) || state.capacity < 0) throw new Error("Gap capacity must be a nonnegative safe integer");
      return { kind: "gap", raw_capacity: state.capacity, positive_role: "reserved-capacity" };
    case "missing": return { kind: "missing", positive_role: "unresolved-input" };
    case "bytes":
      if (!(state.value instanceof Uint8Array)) throw new Error("Byte state requires Uint8Array");
      return { kind: "bytes", byte_length: state.value.length, positive_role: state.value.length ? "preserved-content" : "preserved-empty-content" };
    default: throw new Error("Unknown semantic state");
  }
}

export function validateExchangeVectors(path) {
  const lines = fs.readFileSync(path, "utf8").split(/\r?\n/u).filter(line => line.trim() && !line.startsWith("#"));
  for (const line of lines) {
    const [name, hex, digest, tokens, offsets] = line.split("|");
    if ([hex, digest, tokens, offsets].some(v => v === undefined)) throw new Error("Malformed vector: " + line);
    const bytes = Uint8Array.from(hex.match(/../gu) ?? [], pair => Number.parseInt(pair, 16));
    const encoded = encodeExchange(bytes);
    const expectedTokens = tokens === "-" ? [] : tokens.split(".");
    const expectedOffsets = offsets === "-" ? [] : offsets.split(",").map(Number);
    if (encoded.source_sha256 !== digest || encoded.tokens.join(".") !== expectedTokens.join(".") ||
        encoded.possibilities.map(x => x.byte_offset).join(",") !== expectedOffsets.join(",")) {
      throw new Error("Exchange vector mismatch: " + name);
    }
    if (Buffer.from(decodeExchange(encoded)).compare(Buffer.from(bytes)) !== 0) throw new Error("Round-trip mismatch: " + name);
  }
  return lines.length;
}
