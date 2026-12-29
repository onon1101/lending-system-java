import { CompactEncrypt, compactDecrypt, importJWK, type JWK } from "jose";

const CONFIG_PATH = "/api/v1/security/payload-config";
const ENVELOPE_HEADER = "X-Payload-Envelope";
const encoder = new TextEncoder();
const decoder = new TextDecoder();

type Config = {
  enabled: boolean;
  kid?: string;
  jwk?: JWK;
  maxBodyBytes?: number;
  maxWireBytes?: number;
};

// Chunk conversion also works for multipart bodies without overflowing the JS argument stack.
function base64url(bytes: Uint8Array): string {
  let binary = "";
  for (let offset = 0; offset < bytes.length; offset += 32768) {
    binary += String.fromCharCode(...bytes.subarray(offset, offset + 32768));
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function fromBase64url(value: string): Uint8Array<ArrayBuffer> {
  if (!/^[A-Za-z0-9_-]*$/.test(value)) throw new Error("Invalid protected response body");
  const binary = atob(value.replace(/-/g, "+").replace(/_/g, "/"));
  return Uint8Array.from(binary, (character) => character.charCodeAt(0));
}

/** A single same-origin transport shared by all API calls, including authentication and uploads. */
export function createPayloadFetch(
  fetcher: typeof fetch,
  origin: string,
  requireEncryption: boolean,
): (url: string, init: RequestInit) => Promise<Response> {
  let cached: { config: Config; expires: number } | undefined;

  async function configuration(signal?: AbortSignal | null): Promise<Config> {
    if (cached && cached.expires > Date.now()) return cached.config;
    const response = await fetcher(new URL(CONFIG_PATH, origin), { cache: "no-store", signal });
    if (!response.ok) throw new Error("Unable to load payload configuration");
    const config = (await response.json()) as Config;
    if (typeof config.enabled !== "boolean" || (requireEncryption && !config.enabled)) {
      throw new Error("Payload encryption is required");
    }
    if (config.enabled && (
      typeof config.kid !== "string" || !config.kid || !config.jwk
      || config.jwk.kty !== "RSA" || config.jwk.kid !== config.kid
      || typeof config.maxBodyBytes !== "number" || !Number.isSafeInteger(config.maxBodyBytes) || config.maxBodyBytes < 1
      || typeof config.maxWireBytes !== "number" || !Number.isSafeInteger(config.maxWireBytes) || config.maxWireBytes < 1
    )) throw new Error("Invalid payload configuration");
    cached = { config, expires: Date.now() + 60_000 };
    return config;
  }

  return async (path, init) => {
    const url = new URL(path, origin);
    if (url.origin !== origin || !url.pathname.startsWith("/api/") || url.hash || url.username || url.password) {
      throw new Error("Protected requests must use a same-origin API URL");
    }
    init.signal?.throwIfAborted();
    const config = await configuration(init.signal);
    init.signal?.throwIfAborted();
    if (!config.enabled) return fetcher(url, init);

    const headers = new Headers(init.headers);
    const method = (init.method ?? "GET").toUpperCase();
    const bodyless = method === "GET" || method === "HEAD";
    if (bodyless && init.body != null) throw new Error("GET and HEAD cannot contain a body");
    const requestId = crypto.randomUUID();
    const responseKey = crypto.getRandomValues(new Uint8Array(32));
    let bytes: Uint8Array<ArrayBuffer> = new Uint8Array(0);
    let contentType: string | null = null;
    if (init.body != null) {
      // Request serializes FormData with its generated boundary. Preserve those exact bytes.
      const serialized = new Request(url, { method, headers, body: init.body });
      const declaredSize = init.body instanceof Blob ? init.body.size : 0;
      if (declaredSize > config.maxBodyBytes!) throw new Error("Payload exceeds configured size limit");
      bytes = new Uint8Array(await serialized.arrayBuffer());
      contentType = serialized.headers.get("Content-Type");
      if (bytes.length > config.maxBodyBytes!) throw new Error("Payload exceeds configured size limit");
    }
    const publicKey = await importJWK(config.jwk!, "RSA-OAEP-256");
    const wire = await new CompactEncrypt(encoder.encode(JSON.stringify({
      requestId,
      issuedAt: Math.floor(Date.now() / 1000),
      method,
      target: url.pathname + url.search,
      authorization: headers.get("Authorization") ?? "",
      idempotencyKey: headers.get("Idempotency-Key") ?? "",
      responseKey: base64url(responseKey),
      contentType,
      body: base64url(bytes),
    }))).setProtectedHeader({
      alg: "RSA-OAEP-256", enc: "A256GCM", typ: "lending-request+jwe", kid: config.kid,
    }).encrypt(publicKey);
    if (wire.length > config.maxWireBytes!) throw new Error("Encrypted payload exceeds configured size limit");
    headers.delete("Content-Length");
    headers.delete(ENVELOPE_HEADER);
    if (bodyless) {
      headers.delete("Content-Type");
      headers.set(ENVELOPE_HEADER, wire);
    } else {
      headers.set("Content-Type", "application/jose");
    }
    const response = await fetcher(url, {
      ...init, method, headers, body: bodyless ? undefined : wire, cache: "no-store", redirect: "error",
    });
    // HTTP forbids bodies on these responses; no plaintext data is returned.
    if ((bodyless && method === "HEAD") || response.status === 204 || response.status === 304) return response;
    if (response.headers.get("Content-Type")?.split(";")[0].trim().toLowerCase() !== "application/jose") {
      // A rejected/undecryptable envelope has no trusted response key. Never accept plaintext API data.
      throw new Error(`Protected API rejected before response encryption (${response.status})`);
    }
    const wireResponse = await response.text();
    if (wireResponse.length > config.maxWireBytes!) throw new Error("Protected response exceeds configured size limit");
    const { plaintext, protectedHeader } = await compactDecrypt(wireResponse, responseKey, {
      keyManagementAlgorithms: ["dir"], contentEncryptionAlgorithms: ["A256GCM"],
    });
    if (protectedHeader.typ !== "lending-response+jwe" || protectedHeader.zip !== undefined) {
      throw new Error("Invalid protected response type");
    }
    const envelope = JSON.parse(decoder.decode(plaintext)) as {
      requestId: string; status: number; contentType: string | null; body: string;
    };
    if (envelope.requestId !== requestId || envelope.status !== response.status
      || typeof envelope.body !== "string"
      || !(envelope.contentType === null || typeof envelope.contentType === "string")) {
      throw new Error("Protected response binding mismatch");
    }
    const responseHeaders = new Headers(response.headers);
    responseHeaders.delete("Content-Length");
    responseHeaders.delete("Content-Encoding");
    responseHeaders.delete("Content-Type");
    if (envelope.contentType) responseHeaders.set("Content-Type", envelope.contentType);
    return new Response(fromBase64url(envelope.body), {
      status: response.status, statusText: response.statusText, headers: responseHeaders,
    });
  };
}
