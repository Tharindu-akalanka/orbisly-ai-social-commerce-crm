import { copy, getLanguage } from "./i18n.mjs";

export function dateRange(from, to) {
  if (from && !/^\d{4}-\d{2}-\d{2}$/.test(from) || to && !/^\d{4}-\d{2}-\d{2}$/.test(to)) throw new Error("Invalid date");
  const start = from ? new Date(`${from}T00:00:00`) : null;
  const end = to ? new Date(`${to}T00:00:00`) : null;
  for (const [input, date] of [[from, start], [to, end]]) {
    if (date && `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}` !== input) throw new Error("Invalid date");
  }
  if (end) end.setDate(end.getDate() + 1);
  if (start && !Number.isFinite(start.getTime()) || end && !Number.isFinite(end.getTime()) || start && end && start >= end) throw new Error("Invalid date range");
  return { from: start?.toISOString(), to: end?.toISOString() };
}

export async function renderOrders(panel, ui, state) {
  const { request, element: el, appendField, notice, actionButton, renderTable, formatMoney, onSessionExpired, canManage, orderActions } = ui;
  const token = Symbol(); panel.ordersToken = token;
  const active = () => panel.isConnected && panel.dataset.view === "orders" && panel.ordersToken === token;
  const refresh = () => active() ? renderOrders(panel, ui, state) : Promise.resolve();
  panel.replaceChildren(el("h2", {}, copy("Orders", "ඇණවුම්")));
  const tabs = el("nav", { className: "order-tabs", ariaLabel: copy("Order sections", "ඇණවුම් කොටස්") });
  const sections = [
    ["CONFIRMED", copy("Confirmed orders", "තහවුරු කළ ඇණවුම්")],
    ["HANDED_TO_DELIVERY", copy("Handover to delivery company", "බෙදාහැරීමේ ආයතනයට භාරදුන්")],
    ["DELIVERED", copy("Delivered", "ලැබුණු ඇණවුම්")],
    ["NOT_DELIVERED", copy("Not delivered", "ලැබී නැති ඇණවුම්")],
    ["PAYMENT_REVIEW", copy("Payment review", "ගෙවීම් පරීක්ෂාව")],
    ["DRAFT", copy("Draft orders", "ඇණවුම් කෙටුම්පත්")],
    ["", copy("All orders", "සියලු ඇණවුම්")],
  ];
  for (const [status, label] of sections) {
    const button = actionButton(label, () => { state.status = status; state.page = 0; refresh(); }, state.status === status ? "primary" : "secondary");
    button.setAttribute("aria-current", status === state.status ? "page" : "false"); tabs.append(button);
  }
  panel.append(tabs);
  const filter = el("form", { className: "create-form date-filter" });
  appendField(filter, copy("From date", "ආරම්භක දිනය"), "from", { type: "date", required: false, value: state.from });
  appendField(filter, copy("To date (included)", "අවසන් දිනය (ඇතුළුව)"), "to", { type: "date", required: false, value: state.to });
  filter.append(el("button", { className: "secondary", type: "submit" }, copy("Apply date range", "දින පරාසය යොදන්න")),
    actionButton(copy("Clear dates", "දින ඉවත් කරන්න"), () => { state.from = ""; state.to = ""; state.page = 0; refresh(); }));
  const feedback = el("div"); feedback.setAttribute("aria-live", "polite");
  filter.addEventListener("submit", event => {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(filter).entries());
    try { dateRange(values.from, values.to); state.from = values.from; state.to = values.to; state.page = 0; refresh(); }
    catch { feedback.replaceChildren(notice(copy("Choose a valid date range with the start on or before the end.", "ආරම්භක දිනය අවසන් දිනයට පෙර හෝ එදිනම වන පරාසයක් තෝරන්න."), "error")); }
  });
  panel.append(filter, el("p", { className: "muted" }, copy(
    "Dates use the selected section's event: confirmation, courier handover, receipt, or non-delivery report. All orders uses the creation date. Older orders without that date are excluded when filtering.",
    "දින පෙරහන තෝරාගත් කොටසට අදාළ සිදුවීමේ දිනය භාවිත කරයි. සියලු ඇණවුම් සඳහා සෑදූ දිනය යොදයි. අදාළ දිනය නැති පරණ ඇණවුම් දින පෙරහනට ඇතුළත් නොවේ.")), feedback);
  const results = el("section"); panel.append(results);
  results.append(notice(copy("Loading orders…", "ඇණවුම් පූරණය වෙමින්…")));
  try {
    const range = dateRange(state.from, state.to);
    const query = new URLSearchParams({ page: state.page, size: "20" });
    if (state.status) query.set("status", state.status);
    if (range.from) query.set("from", range.from);
    if (range.to) query.set("to", range.to);
    const payload = await request(`/orders/sections?${query}`);
    if (!active()) return;
    if (!payload.content.length && state.page > 0) { state.page = 0; await refresh(); return; }
    const dateField = { CONFIRMED: "confirmedAt", HANDED_TO_DELIVERY: "handedOverAt", DELIVERED: "deliveredAt", NOT_DELIVERED: "notDeliveredAt" }[state.status] || "createdAt";
    renderTable(results, sections.find(([status]) => status === state.status)?.[1] || copy("Orders", "ඇණවුම්"), [
      { label: copy("Order", "ඇණවුම"), render: order => actionButton(`#${order.id.slice(0, 8)}`, () => openOrder(order.id)) },
      { label: copy("Products", "භාණ්ඩ"), render: order => order.items.map(item => `${item.productName}${item.variantName ? ` (${item.variantName})` : ""} × ${item.quantity}`).join(", ") },
      { label: copy("Amount", "මුදල"), render: order => formatMoney(order.totalMinor, order.currency) },
      { label: copy("Status", "තත්ත්වය"), render: order => sections.find(([status]) => status === order.status)?.[1] || order.status },
      { label: copy("Tracking number", "Tracking අංකය"), key: "trackingNumber" },
      { label: copy("Date", "දිනය"), render: order => formatDate(order[dateField]) },
      { label: copy("Actions", "ක්‍රියා"), render: order => orderActions(order) },
    ], payload.content, { page: state.page, totalPages: payload.totalPages || 1,
      onChange: next => { state.page = next; refresh(); } });
    if (active()) await ui.mountCreateForm?.();
  } catch (error) { showError(error, results); }

  async function openOrder(id) {
    try {
      const order = await request(`/orders/${id}`);
      if (!active()) return;
      results.replaceChildren(actionButton(copy("Back to orders", "ඇණවුම් වෙත ආපසු"), refresh),
        el("h3", {}, `${copy("Order", "ඇණවුම")} #${order.id.slice(0, 8)}`));
      for (const item of order.items) results.append(el("p", {}, `${item.productName}${item.variantName ? ` · ${item.variantName}` : ""} × ${item.quantity} · ${formatMoney(item.lineTotalMinor, order.currency)}`));
      results.append(el("p", {}, `${copy("Total", "එකතුව")}: ${formatMoney(order.totalMinor, order.currency)}`),
        el("p", {}, `${copy("Status", "තත්ත්වය")}: ${sections.find(([status]) => status === order.status)?.[1] || order.status}`));
      if (order.paymentEvidenceNote) results.append(el("p", {}, order.paymentEvidenceNote));
      if (order.trackingNumber) results.append(el("p", {}, `${order.courierName} · ${order.trackingNumber}`));
      const timeline = el("dl", { className: "order-timeline" });
      for (const [field, label] of [["createdAt", copy("Created", "සෑදූ දිනය")], ["confirmedAt", copy("Confirmed", "තහවුරු කළ දිනය")],
        ["handedOverAt", copy("Handed to courier", "බෙදාහැරීමට භාරදුන් දිනය")], ["deliveredAt", copy("Customer confirmed receipt", "ලැබුණු බව පාරිභෝගිකයා තහවුරු කළ දිනය")],
        ["notDeliveredAt", copy("Customer reported non-delivery", "නොලැබුණු බව පැවසූ දිනය")], ["deliveryFollowUpAt", copy("Delivery follow-up due", "ලැබුණාදැයි අසන දිනය")]]) {
        if (order[field]) timeline.append(el("dt", {}, label), el("dd", {}, formatDate(order[field])));
      }
      results.append(timeline, orderActions(order));
      const actionFeedback = el("div"); actionFeedback.setAttribute("aria-live", "polite");
      if (canManage && order.status === "CONFIRMED" && order.paymentStatus === "PAID") {
        const dispatch = el("form", { className: "create-form" });
        appendField(dispatch, copy("Delivery company", "බෙදාහැරීමේ ආයතනය"), "courierName");
        appendField(dispatch, copy("Tracking number", "Tracking අංකය"), "trackingNumber");
        for (const input of dispatch.querySelectorAll("input")) input.maxLength = 160;
        const save = el("button", { className: "primary", type: "submit" }, copy("Hand over to delivery company", "බෙදාහැරීමේ ආයතනයට භාරදෙන්න"));
        dispatch.append(save);
        dispatch.addEventListener("submit", async event => {
          event.preventDefault(); save.disabled = true;
          try {
            await request(`/orders/${id}/dispatch`, { method: "POST", body: Object.fromEntries(new FormData(dispatch).entries()) });
            state.status = "HANDED_TO_DELIVERY"; state.page = 0;
            await refresh();
          } catch (error) { showError(error, actionFeedback); save.disabled = false; }
        });
        results.append(dispatch);
      }
      if (canManage && ["HANDED_TO_DELIVERY", "NOT_DELIVERED"].includes(order.status)) {
        results.append(notice(copy("Record the customer's actual response. No response does not mean delivered or not delivered.",
          "පාරිභෝගිකයා ඇත්තටම පැවසූ පිළිතුර වාර්තා කරන්න. පිළිතුරක් නැති වීම ලැබුණු හෝ නොලැබුණු බවට තහවුරු කිරීමක් නොවේ.")));
        for (const received of order.status === "NOT_DELIVERED" ? [true] : [true, false]) {
          const button = actionButton(received ? copy("Customer says: received", "පාරිභෝගිකයා කියයි: ලැබුණා") : copy("Customer says: not received", "පාරිභෝගිකයා කියයි: ලැබුණේ නැහැ"), async () => {
            if (!window.confirm(copy("Has the customer explicitly confirmed this response for this order?", "මෙම ඇණවුම ගැන පාරිභෝගිකයා මෙම පිළිතුර පැහැදිලිව තහවුරු කළාද?"))) return;
            button.disabled = true;
            try {
              await request(`/orders/${id}/delivery-confirmation`, { method: "POST", body: { received } });
              state.status = received ? "DELIVERED" : "NOT_DELIVERED"; state.page = 0;
              await refresh();
            } catch (error) { showError(error, actionFeedback); button.disabled = false; }
          });
          results.append(button);
        }
      }
      results.append(actionFeedback, notice(copy("Customer messaging is not connected yet. Dispatch, review and follow-up notification requests are recorded for future delivery; no customer message has been sent.",
        "Customer messaging තවම සම්බන්ධ නැත. බෙදාහැරීම්, reviews සහ follow-ups සඳහා ඉල්ලීම් වාර්තා කරයි; පාරිභෝගිකයාට message එකක් යවා නැත.")));
    } catch (error) { showError(error, results); }
  }
  function showError(error, target) {
    if (onSessionExpired(error) || !active()) return;
    target.replaceChildren(notice(copy("Could not update or load this order. Check your connection and permissions, then reload.",
      "ඇණවුම පූරණය හෝ යාවත්කාලීන කළ නොහැකි වුණා. සම්බන්ධතාවය සහ අවසර පරීක්ෂා කර නැවත පූරණය කරන්න."), "error"),
      actionButton(copy("Reload orders", "ඇණවුම් නැවත පූරණය කරන්න"), refresh));
  }
}

function formatDate(value) {
  return value ? new Date(value).toLocaleString(getLanguage() === "si" ? "si-LK" : "en-LK") : "—";
}
