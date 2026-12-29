import assert from "node:assert/strict";
import { CompactEncrypt, compactDecrypt, exportJWK, generateKeyPair } from "jose";

// Ephemeral test keys; exercise the actual production browser encryption path.
const keys = generateKeyPair("RSA-OAEP-256", { modulusLength: 3072, extractable: true });
const encoder = new TextEncoder();

export async function protectedRoute(route, respond) {
  const req = route.request();
  const url = new URL(req.url());
  const { publicKey, privateKey } = await keys;
  if (url.pathname === "/api/v1/security/payload-config") {
    return route.fulfill({ json: {
      enabled: true, kid: "browser-test", jwk: { ...await exportJWK(publicKey), kid: "browser-test" },
      maxBodyBytes: 8388608, maxWireBytes: 16777216,
    } });
  }
  const wire = req.headers()["x-payload-envelope"] ?? req.postData();
  assert.ok(wire, "all API requests must be protected");
  const { plaintext } = await compactDecrypt(wire, privateKey, {
    keyManagementAlgorithms: ["RSA-OAEP-256"], contentEncryptionAlgorithms: ["A256GCM"],
  });
  const envelope = JSON.parse(new TextDecoder().decode(plaintext));
  assert.equal(envelope.method, req.method());
  assert.equal(envelope.target, url.pathname + url.search);
  const decoded = {
    url: () => req.url(), method: () => req.method(),
    headers: () => ({ ...req.headers(), "content-type": envelope.contentType }),
    postDataJSON: () => JSON.parse(Buffer.from(envelope.body, "base64url").toString()),
    postDataBuffer: () => Buffer.from(envelope.body, "base64url"),
  };
  const { status = 200, data = null, errorCode } = await respond(decoded, url);
  const body = Buffer.from(JSON.stringify({ isSuccess: status < 400, data, errorCode })).toString("base64url");
  const encrypted = await new CompactEncrypt(encoder.encode(JSON.stringify({
    requestId: envelope.requestId, status, contentType: "application/json", body,
  }))).setProtectedHeader({ alg: "dir", enc: "A256GCM", typ: "lending-response+jwe" })
    .encrypt(Buffer.from(envelope.responseKey, "base64url"));
  return route.fulfill({ status, contentType: "application/jose", body: encrypted });
}
