import assert from "node:assert/strict";
import { generateKeyPairSync } from "node:crypto";
import { test } from "node:test";
import { createAppJwt } from "../src/github-app.ts";

const { privateKey: pkcs1Pem, publicKey } = generateKeyPairSync("rsa", {
  modulusLength: 2048,
  publicKeyEncoding: { type: "spki", format: "pem" },
  privateKeyEncoding: { type: "pkcs1", format: "pem" },
});

const pkcs8Keys = generateKeyPairSync("rsa", {
  modulusLength: 2048,
  publicKeyEncoding: { type: "spki", format: "pem" },
  privateKeyEncoding: { type: "pkcs8", format: "pem" },
});

test("accepts GitHub's PKCS#1 private key format", async () => {
  const jwt = await createAppJwt("12345", pkcs1Pem, 1_800_000_000);
  await assertVerifies(jwt, publicKey);
});

test("accepts PKCS#8 private keys", async () => {
  const jwt = await createAppJwt("12345", pkcs8Keys.privateKey, 1_800_000_000);
  await assertVerifies(jwt, pkcs8Keys.publicKey);
});


test("builds an RS256 JWT with the App issuer and a short lifetime", async () => {
  const jwt = await createAppJwt("12345", pkcs1Pem, 1_800_000_000);
  const [headerPart, payloadPart] = jwt.split(".");
  const header = JSON.parse(Buffer.from(headerPart, "base64url").toString());
  const payload = JSON.parse(Buffer.from(payloadPart, "base64url").toString());
  assert.deepEqual(header, { alg: "RS256", typ: "JWT" });
  assert.equal(payload.iss, "12345");
  assert.equal(payload.iat, 1_800_000_000 - 60);
  assert.equal(payload.exp, 1_800_000_000 + 540);
});

async function assertVerifies(jwt: string, publicKeyPem: string): Promise<void> {
  const parts = jwt.split(".");
  const { createVerify } = await import("node:crypto");
  const verifier = createVerify("RSA-SHA256");
  verifier.update(`${parts[0]}.${parts[1]}`);
  assert.equal(verifier.verify(publicKeyPem, Buffer.from(parts[2], "base64url")), true);
}
