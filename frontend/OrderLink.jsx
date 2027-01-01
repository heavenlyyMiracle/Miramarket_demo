import React from "react";
import { ChevronRight } from "lucide-react";
import { catalogPath } from "./catalogRoute.js";

export default function OrderLink({ orderId, navigate, side, page, children }) {
  const destination = {mode:"orders", orderId, side, page};
  return <a className="order-link" href={catalogPath(destination)} onClick={event => {
    if (event.button || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    navigate(destination);
  }}>{children || "Заказ №" + orderId}<ChevronRight /></a>;
}
