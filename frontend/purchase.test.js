import test from "node:test";
import assert from "node:assert/strict";
import { clear, googleLogin } from "./auth.js";
import { checkoutFor } from "./purchase.js";

async function setup(t, respond) {
  const storage = new Map();
  const original = Object.getOwnPropertyDescriptor(globalThis, "sessionStorage");
  Object.defineProperty(globalThis, "sessionStorage", {configurable:true, value:{
    getItem:key => storage.get(key) ?? null,
    setItem:(key, value) => storage.set(key, value),
    removeItem:key => storage.delete(key),
  }});
  t.after(() => {
    clear();
    if (original) Object.defineProperty(globalThis, "sessionStorage", original);
    else delete globalThis.sessionStorage;
  });
  const requests = [];
  t.mock.method(globalThis, "fetch", async (url, options) => {
    if (url.endsWith("/login")) return Response.json({accessToken:"old", refreshToken:"r"});
    if (url.endsWith("/refresh")) return Response.json({accessToken:"fresh", refreshToken:"r2"});
    assert.equal(url, "/api/orders");
    assert.equal(options.method, "POST");
    requests.push({
      key:options.headers["Idempotency-Key"],
      auth:options.headers.Authorization,
      body:JSON.parse(options.body),
    });
    return respond(requests.length);
  });
  await googleLogin();
  return requests;
}

const success = () => Response.json({order:{id:87}, chatId:"chat"}, {status:201});

test("token refresh preserves the UUID and order body, a new purchase gets a new UUID", async t => {
  const requests = await setup(t, n => n === 1 ? new Response(null, {status:401}) : success());
  const checkout = checkoutFor("buyer", 42);
  assert.deepEqual(await checkout.submit(3, 5000.25), {id:87});
  assert.match(requests[0].key, /^[\da-f]{8}-[\da-f]{4}-4[\da-f]{3}-[89ab][\da-f]{3}-[\da-f]{12}$/i);
  assert.deepEqual(requests[0].body, {listingId:42, quantity:3, expectedUnitPrice:5000.25});
  assert.deepEqual(requests[1], {...requests[0], auth:"Bearer fresh"});
  assert.equal(checkoutFor("buyer", 42).pending, undefined);
  await checkoutFor("buyer", 42).submit(3, 5000.25);
  assert.notEqual(requests[2].key, requests[0].key);
});

test("a lost response survives reopening and retries only the original purchase", async t => {
  const requests = await setup(t, n => {
    if (n === 1) throw new TypeError("Network error");
    if (n === 2) return new Response(null, {status:500});
    return success();
  });
  await assert.rejects(checkoutFor("buyer", 42).submit(2, 7000), /Network/);
  assert.equal(checkoutFor("other", 42).pending, undefined);
  assert.equal(checkoutFor("buyer", 43).pending, undefined);
  const restored = checkoutFor("buyer", 42);
  assert.deepEqual(restored.pending, requests[0].body);
  await assert.rejects(restored.submit(1, 9000), {status:500});
  await restored.submit(1, 9000);
  assert.deepEqual(requests, [requests[0], requests[0], requests[0]]);
  assert.equal(restored.pending, undefined);
});

test("rejected purchases clear the pending request, double submit sends one request", async t => {
  const requests = await setup(t, n => n === 1 ? new Response(null, {status:409}) : success());
  const checkout = checkoutFor("buyer", 42);
  await assert.rejects(checkout.submit(1, 9000), {status:409});
  assert.equal(checkoutFor("buyer", 42).pending, undefined);
  await Promise.all([checkout.submit(1, 9100), checkout.submit(1, 9100)]);
  assert.equal(requests.length, 2);
  assert.notEqual(requests[0].key, requests[1].key);
  assert.equal(requests[1].body.expectedUnitPrice, 9100);
});
