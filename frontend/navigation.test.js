import test from "node:test";
import assert from "node:assert/strict";
import { catalogDestination, catalogPath, gameUrl } from "./catalogRoute.js";
import { productAddress, productUrl } from "./productRoute.js";
import { quote } from "./money.js";
import { groupChats, isOrderEvent, matchingOrder } from "./chatList.js";

function parse(url) {
  const { pathname, search } = new URL(url, "https://example.org");
  return catalogDestination(pathname, search);
}

test("Stripe return pages never trigger game lookup", () => {
  assert.equal(parse("/payment/success?session_id=test"), null);
  assert.equal(parse("/payment/cancel"), null);
  assert.equal(parse(gameUrl({slug:"payment"})).gameSlug, "payment");
});

test("orders, listings and moderation survive reload", () => {
  for (const dest of [{mode:"mine"}, {mode:"admin"}, {mode:"orders",side:"seller",page:3},
    {mode:"orders",side:"buyer",page:1}, {mode:"seller",username:"Игрок 1"},
    {mode:"seller",username:"Игрок 1",reviews:true}]) {
    assert.deepEqual(parse(catalogPath(dest)), dest);
  }
  assert.deepEqual(parse("/me/orders/?side=other&page=-3"), {mode:"orders",side:"buyer",page:1});
});

test("numbered categories and legacy product links are distinct", () => {
  const path = gameUrl({slug:"my-game"}, "items-2");
  assert.deepEqual(parse(path), {gameSlug:"my-game",categorySlug:"items-2"});
  assert.equal(productAddress("/my-game/items-2").id, "2");
  assert.equal(productAddress(productUrl({gameSlug:"my-game",categorySlug:"items-2",slug:"sword",id:42})).id,"42");
});

test("order chat keeps the purchases or sales page across reloads", () => {
  for (const side of ["buyer", "seller"]) {
    const dest = {mode:"orders", side, page:2, chatOrderId:42};
    assert.deepEqual(parse(catalogPath(dest)), dest);
  }
  for (const id of ["0", "-1", "3e1", "1/confirm", "9007199254740993"]) {
    assert.equal(parse("/me/orders?chat=" + id).chatOrderId, undefined);
  }
});

test("chat links restore the selected order and ignore malformed ids", () => {
  for (const dest of [{mode:"chats"}, {mode:"chats", orderId:42}]) {
    assert.deepEqual(parse(catalogPath(dest)), dest);
  }
  for (const id of ["-1", "0", "42/messages", "2e2", "9007199254740992"]) {
    assert.deepEqual(parse("/me/chats?order=" + id), {mode:"chats"});
  }
});

test("purchases, deliveries and confirmations appear as system messages", () => {
  for (const type of ["ORDER_CREATED", "ORDER_DELIVERED", "ORDER_COMPLETED", "ORDER_AUTO_CONFIRMED", "ORDER_DISPUTED", "DISPUTE_RESOLVED"]) {
    assert.equal(isOrderEvent({ type }), true);
  }
  assert.equal(isOrderEvent({ type:"TEXT", text:"Buyer купил у вас «Item»" }), false);
  assert.equal(isOrderEvent({ type:"ADMIN_REPLY" }), false);
});

test("one conversation per partner across orders and roles, searchable by older purchases", () => {
  const sale = {id:4, buyerId:"a", buyerUsername:"Alice", sellerId:"me", title:"Меч"};
  const purchase = {id:2, sellerId:"a", sellerUsername:"Alice", buyerId:"me", title:"Шлем"};
  const other = {...purchase, id:3, sellerId:"b", sellerUsername:"Bob"};
  const chats = groupChats([purchase, other, sale, sale, {...sale, sellerId:"b",id:5}], "me");
  assert.deepEqual(chats.map(chat => chat.username), ["Alice","Bob"]);
  assert.deepEqual(chats[0].orders, [sale, purchase]);
  assert.equal(matchingOrder(chats[0], "@alice"), sale);
  assert.equal(matchingOrder(chats[0], "шле"), purchase);
  assert.equal(matchingOrder(chats[0], "№2"), purchase);
  assert.equal(matchingOrder(chats[1], "alice"), undefined);
});

test("checkout compares fractional prices in hundredths", () => {
  assert.equal(quote(5000.01, "3", 3, 15000.03).remaining, 0);
  assert.equal(quote(5000.01, "3", 3, 15000.02).remaining, -0.01);
  assert.equal(quote(5000, "2", 3, null).remaining, null);
});

test("invalid counts and unsafe totals cannot be paid", () => {
  for (const count of ["", "0", "-1", "1.5", "4", "NaN"]) {
    assert.equal(quote(5000, count, 3, 20000).total, null);
  }
  assert.equal(quote(100000000, 2147483647, 2147483647, 0).total, null);
});

test("order details keep list context and only open the matching chat", () => {
  for (const dest of [
    {mode:"orders", orderId:42, side:"buyer", page:1},
    {mode:"orders", orderId:42, side:"seller", page:3, chatOrderId:42},
  ]) {
    assert.deepEqual(parse(catalogPath(dest)), dest);
  }
  assert.deepEqual(parse("/me/orders/42/?chat=41"), {mode:"orders", orderId:42, side:"buyer", page:1});
  for (const id of ["-1", "0", "42/messages", "2e2", "9007199254740992"]) {
    assert.equal(parse("/me/orders/" + id), null);
  }
});
