import test from "node:test";
import assert from "node:assert/strict";
import { canDispute, canConfirm, orderLabels } from "./orderActions.js";

for (const status of Object.keys(orderLabels)) {
  test("order actions for both participants and outsiders in " + status, () => {
    const order = {status, buyerId:"buyer", sellerId:"seller"};
    for (const user of ["buyer", "seller"]) {
      assert.equal(canDispute(order, user), status !== "DISPUTED");
      assert.equal(canConfirm(order, user), user === "buyer" && status === "DELIVERED");
    }
    assert.equal(canDispute(order, "other"), false);
    assert.equal(canConfirm(order, "other"), false);
  });
}
