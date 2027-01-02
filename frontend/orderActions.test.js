import test from "node:test";
import assert from "node:assert/strict";
import { autoConfirmDeadline, canDispute, canConfirm, countdown, orderLabels } from "./orderActions.js";

test("only a delivered order with a valid deadline has a countdown", () => {
  const autoConfirmAt = "2027-01-02T18:45:10.250+05:00";
  for (const status of Object.keys(orderLabels)) {
    assert.equal(autoConfirmDeadline({ status, autoConfirmAt }),
      status === "DELIVERED" ? Date.UTC(2027, 0, 2, 13, 45, 10, 250) : null);
  }
  for (const value of [undefined, null, "", "invalid"]) {
    assert.equal(autoConfirmDeadline({ status:"DELIVERED", autoConfirmAt:value }), null);
  }
});

test("countdown rounds up until the deadline and then waits for the server", () => {
  assert.equal(countdown(90061000), "1 д 01:01:01");
  assert.equal(countdown(60000), "00:01:00");
  assert.equal(countdown(1), "00:00:01");
  assert.equal(countdown(0), null);
  assert.equal(countdown(-1000), null);
});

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
