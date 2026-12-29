const format = new Intl.NumberFormat("ru-RU", { maximumFractionDigits: 2 });
export const money = value => format.format(value) + " сум";

// Calculate in hundredths of a sum before comparing the total with the balance.
export function quote(price, quantity, stock, balance) {
  const count = Number(quantity);
  const valid = Number.isInteger(count) && count > 0 && count <= stock;
  const minor = Math.round(price * 100) * count;
  const precise = Number.isSafeInteger(minor);
  const total = valid && precise ? minor / 100 : null;
  const remaining = total != null && Number.isFinite(balance)
    ? (Math.round(balance * 100) - minor) / 100 : null;
  return { count, valid, total, remaining };
}
