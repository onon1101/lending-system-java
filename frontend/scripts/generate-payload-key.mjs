import { generateKeyPair, exportJWK } from "jose";
import { writeFile } from "node:fs/promises";
import { randomUUID } from "node:crypto";

const destination = process.argv[2];
if (!destination) throw new Error("Usage: node scripts/generate-payload-key.mjs /secure/path/private.jwk");
const { privateKey } = await generateKeyPair("RSA-OAEP-256", { modulusLength: 3072, extractable: true });
const jwk = { ...await exportJWK(privateKey), kid: randomUUID(), use: "enc", alg: "RSA-OAEP-256" };
// Never overwrite an existing deployment key or print private key material.
await writeFile(destination, JSON.stringify(jwk) + "\n", { flag: "wx", mode: 0o600 });
console.log("Created payload encryption key file.");
