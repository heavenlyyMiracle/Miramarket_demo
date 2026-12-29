import test from "node:test";
import assert from "node:assert/strict";
import { googleLogin, completeRegistration, sendEmailCode, verifyEmailCode, authorized, clear, hasSession } from "./auth.js";

test("Google login and registration use the existing session", async t => {
  let request;
  t.mock.method(globalThis, "fetch", async (url, options) => {
    request = { url, ...options };
    return Response.json({ accessToken: "access", refreshToken: "refresh" });
  });
  t.after(clear);

  await googleLogin();
  assert.equal(request.url, "/api/auth/oauth2/login");
  assert.equal(request.method, "POST");
  assert.equal(request.headers["X-OAuth-Request"], "true");
  assert.equal(request.body, undefined);
  await authorized("/user/me");
  assert.equal(request.headers.Authorization, "Bearer access");

  const avatar = new File(["image"], "photo.png", { type: "image/png" });
  await completeRegistration({ username: "tester", avatar });
  assert.equal(request.url, "/api/auth/oauth2/complete-registration");
  assert.equal(request.body.get("user").type, "application/json");
  assert.deepEqual(JSON.parse(await request.body.get("user").text()), { username: "tester" });
  assert.equal(request.body.get("avatar").name, "photo.png");

  assert.equal(request.headers["X-OAuth-Request"], "true");
});

test("expired Google login leaves the user signed out", async t => {
  t.mock.method(globalThis, "fetch", async () => new Response(null, { status: 401 }));
  await assert.rejects(googleLogin(), { status: 401 });
  assert.equal(hasSession(), false);
});

test("email login sends a six-digit string and saves nested tokens", async t => {
  const email = "test@example.org";
  const calls = [];
  t.after(clear);
  t.mock.method(globalThis, "fetch", async (url, options) => {
    calls.push([url, options.method, options.body && JSON.parse(options.body)]);
    if (url.endsWith("/send")) return new Response(null, { status: 202 });
    if (url.endsWith("/verify")) return Response.json({
      status: "LOGIN", tokens: { accessToken: "email-access", refreshToken: "email-refresh" },
    });
    assert.equal(options.headers.Authorization, "Bearer email-access");
    return Response.json({});
  });
  await sendEmailCode(email);
  assert.equal(await verifyEmailCode(email, "012345"), "LOGIN");
  assert.deepEqual(calls, [
    ["/api/auth/email/send", "POST", { email }],
    ["/api/auth/email/verify", "POST", { email, code: "012345" }],
  ]);
  await authorized("/user/me");
});

test("new email requires registration before a session is started", async t => {
  t.mock.method(globalThis, "fetch", async () => Response.json({
    status: "REGISTRATION_REQUIRED", tokens: null,
  }));
  assert.equal(await verifyEmailCode("new@example.org", "012345"), "REGISTRATION_REQUIRED");
  assert.equal(hasSession(), false);
});

test("invalid codes and throttling leave the user signed out", async t => {
  t.mock.method(globalThis, "fetch", async url => new Response(null, { status: url.endsWith("/send") ? 429 : 401 }));
  await assert.rejects(sendEmailCode("test@example.org"), { status: 429 });
  await assert.rejects(verifyEmailCode("test@example.org", "123456"), { status: 401 });
  assert.equal(hasSession(), false);
});

test("a delayed 401 cannot replay a purchase under a different login", async t => {
  t.after(clear);
  let login = 0;
  let resolveFirst;
  const first = new Promise(resolve => { resolveFirst = resolve; });
  const purchases = [];
  t.mock.method(globalThis, "fetch", async (url, options) => {
    if (url.endsWith("/login")) return Response.json({ accessToken:"user-" + ++login, refreshToken:"r" });
    purchases.push(options.headers.Authorization);
    return purchases.length === 1 ? first : Response.json({});
  });
  await googleLogin();
  const pending = authorized("/orders", {listingId:1, quantity:2});
  clear();
  await googleLogin();
  resolveFirst(new Response(null, {status:401}));
  await assert.rejects(pending, /session changed/);
  assert.deepEqual(purchases, ["Bearer user-1"]);
  assert.equal(hasSession(), true);
});

test("parallel requests reuse one refresh within the same login", async t => {
  t.after(clear);
  let refreshes = 0;
  t.mock.method(globalThis, "fetch", async (url, options) => {
    if (url.endsWith("/login")) return Response.json({ accessToken:"old", refreshToken:"r" });
    if (url.endsWith("/refresh")) {
      refreshes++;
      return Response.json({ accessToken:"fresh", refreshToken:"r2" });
    }
    if (options.headers.Authorization === "Bearer old") return new Response(null, {status:401});
    return Response.json(options.headers.Authorization);
  });
  await googleLogin();
  assert.deepEqual(await Promise.all([authorized("/user/me"), authorized("/wallet/balance")]),
    ["Bearer fresh", "Bearer fresh"]);
  assert.equal(refreshes, 1);
});
