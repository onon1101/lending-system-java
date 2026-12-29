import assert from "node:assert/strict";
import { test } from "node:test";
import { CompactEncrypt, compactDecrypt, generateKeyPair, exportJWK } from "jose";
import { createPayloadFetch } from "../../src/lib/infrastructure/http/payload-fetch.ts";

const keys = await generateKeyPair("RSA-OAEP-256", { modulusLength: 3072, extractable: true });
const config = { enabled: true, kid: "unit", jwk: { ...await exportJWK(keys.publicKey), kid: "unit" },
  maxBodyBytes: 8388608, maxWireBytes: 16777216 };
const origin = "https://example.test";

function server({ configuration = config, transform = e => e, plaintext = false, status = 200 } = {}) {
  const seen = [];
  let configurationCalls = 0;
  const fetcher = async (url, init) => {
    if (new URL(url).pathname.endsWith("/payload-config")) {
      configurationCalls++;
      return Response.json(configuration);
    }
    if (!configuration.enabled) { seen.push(init); return Response.json({ dev: true }); }
    const headers = new Headers(init.headers);
    const wire = headers.get("X-Payload-Envelope") ?? init.body;
    const { plaintext: opened } = await compactDecrypt(wire, keys.privateKey);
    const envelope = JSON.parse(new TextDecoder().decode(opened));
    seen.push({ ...envelope, wire, headers });
    if (plaintext) return Response.json({ data: "untrusted" });
    const response = transform({ requestId: envelope.requestId, status, contentType: "application/json",
      body: Buffer.from(JSON.stringify({ data: "secret", errorCode: status === 401 ? "Auth.Expired" : null })).toString("base64url") });
    const encrypted = await new CompactEncrypt(new TextEncoder().encode(JSON.stringify(response)))
      .setProtectedHeader({ alg: "dir", enc: "A256GCM", typ: "lending-response+jwe" })
      .encrypt(Buffer.from(envelope.responseKey, "base64url"));
    return new Response(encrypted, { status, headers: { "Content-Type": "application/jose" } });
  };
  return { send: createPayloadFetch(fetcher, origin, true), seen, configurationCalls: () => configurationCalls };
}

test("production refuses plaintext configuration and plaintext success responses", async () => {
  const disabled = server({ configuration: { enabled: false } });
  await assert.rejects(disabled.send("/api/v1/test", {}), /encryption is required/);
  assert.equal(disabled.seen.length, 0);
  await assert.rejects(server({ plaintext: true }).send("/api/v1/test", {}), /rejected/);
});

test("GET sends only encrypted header, binds query/auth and decrypts response", async () => {
  const backend = server();
  const response = await backend.send("/api/v1/test?page=2", { headers: { Authorization: "Bearer token" } });
  assert.deepEqual(await response.json(), { data: "secret", errorCode: null });
  assert.equal(backend.seen[0].method, "GET");
  assert.equal(backend.seen[0].target, "/api/v1/test?page=2");
  assert.equal(backend.seen[0].authorization, "Bearer token");
  assert.equal(backend.seen[0].body, "");
  assert.equal(backend.seen[0].contentType, null);
  assert.ok(backend.seen[0].headers.has("X-Payload-Envelope"));
});

test("retries retain business idempotency but generate fresh envelope ids and response keys", async () => {
  const backend = server();
  const init = { method: "POST", headers: { "Idempotency-Key": "same", "Content-Type": "application/json" }, body: '{"password":"secret"}' };
  await backend.send("/api/v1/test", init);
  await backend.send("/api/v1/test", init);
  const [one, two] = backend.seen;
  assert.equal(one.idempotencyKey, two.idempotencyKey);
  assert.notEqual(one.requestId, two.requestId);
  assert.notEqual(one.responseKey, two.responseKey);
  assert.equal(Buffer.from(one.body, "base64url").toString(), init.body);
  assert.equal(one.headers.get("Content-Type"), "application/jose");
  assert.ok(!one.wire.includes("secret"));
  assert.equal(backend.configurationCalls(), 1);
});

test("multipart serialization preserves filename, boundary and file bytes", async () => {
  const backend = server();
  const form = new FormData();
  form.append("file", new Blob(["secret-file"], { type: "text/plain" }), "cover.txt");
  await backend.send("/api/v1/test/upload", { method: "POST", body: form });
  const envelope = backend.seen[0];
  assert.match(envelope.contentType, /^multipart\/form-data; boundary=/);
  const restored = await new Response(Buffer.from(envelope.body, "base64url"), {
    headers: { "Content-Type": envelope.contentType },
  }).formData();
  assert.equal(restored.get("file").name, "cover.txt");
  assert.equal(await restored.get("file").text(), "secret-file");
});

test("encrypted authentication errors preserve HTTP status and error code", async () => {
  const response = await server({ status: 401 }).send("/api/v1/test", {});
  assert.equal(response.status, 401);
  assert.equal((await response.json()).errorCode, "Auth.Expired");
});

test("response requestId/status binding is checked", async () => {
  await assert.rejects(server({ transform: e => ({ ...e, requestId: "other" }) }).send("/api/v1/test", {}), /binding mismatch/);
  await assert.rejects(server({ transform: e => ({ ...e, status: 201 }) }).send("/api/v1/test", {}), /binding mismatch/);
});

test("aborted, foreign-origin and oversized requests are rejected before business execution", async () => {
  const backend = server();
  await assert.rejects(backend.send("https://foreign.test/api/v1/test", {}), /same-origin/);
  await assert.rejects(backend.send("/api/v1/test", { signal: AbortSignal.abort() }));
  assert.equal(backend.configurationCalls(), 0);
  const limited = server({ configuration: { ...config, maxBodyBytes: 1 } });
  await assert.rejects(limited.send("/api/v1/test", { method: "POST", headers: { "Content-Type": "application/json" }, body: "{}" }), /size limit/);
  assert.equal(limited.seen.length, 0);
});

test("development can use plaintext without crypto envelope", async () => {
  const send = createPayloadFetch(async (url) => new URL(url).pathname.endsWith("/payload-config")
    ? Response.json({ enabled: false }) : Response.json({ dev: true }), origin, false);
  assert.deepEqual(await (await send("/api/v1/test", {})).json(), { dev: true });
});
