import test from "node:test";
import assert from "node:assert/strict";
import { googleAuth, authorized, clear, hasSession } from "./auth.js";

test("Google login and registration use the existing session", async t => {
  let request;
  t.mock.method(globalThis, "fetch", async (url, options) => {
    request = { url, ...options };
    return Response.json({ accessToken: "access", refreshToken: "refresh" });
  });
  t.after(clear);

  await googleAuth("login");
  assert.equal(request.url, "/api/auth/oauth2/login");
  assert.equal(request.method, "POST");
  assert.equal(request.headers["X-OAuth-Request"], "true");
  assert.equal(request.body, undefined);
  await authorized("/user/me");
  assert.equal(request.headers.Authorization, "Bearer access");

  const avatar = new File(["image"], "photo.png", { type: "image/png" });
  await googleAuth("complete-registration", { username: "tester", avatar });
  assert.equal(request.url, "/api/auth/oauth2/complete-registration");
  assert.equal(request.body.get("user").type, "application/json");
  assert.deepEqual(JSON.parse(await request.body.get("user").text()), { username: "tester" });
  assert.equal(request.body.get("avatar").name, "photo.png");

  assert.equal(request.headers["X-OAuth-Request"], "true");
});

test("expired Google login leaves the user signed out", async t => {
  t.mock.method(globalThis, "fetch", async () => new Response(null, { status: 401 }));
  await assert.rejects(googleAuth("login"), { status: 401 });
  assert.equal(hasSession(), false);
});
