import { ApiError, registerWorkspace, request, signIn, signOut } from "./api.mjs";
import { renderBusinessSetup } from "./setup.mjs";
import { renderOrders } from "./orders.mjs";
import { copy, getLanguage, hasLanguagePreference, setLanguage, t } from "./i18n.mjs";

const root = document.querySelector("#app");
const labels = {
  overview: "Overview",
  setup: "Business setup",
  conversations: "Conversations",
  customers: "Customers",
  catalog: "Catalog",
  orders: "Orders",
  billing: "Billing",
  settings: "Settings",
};
const views = Object.keys(labels);
const pageSize = 20;
const pageState = Object.create(null);
let currentUser = null;
const ordersState = { status: "CONFIRMED", from: "", to: "", page: 0 };

function element(tag, {
  className, type, name, value, required, autoComplete, minLength, ariaLabel, step, min, max, placeholder, disabled,
} = {}, content) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (type && (tag === "input" || tag === "button")) node.type = type;
  if (name) node.name = name;
  if (value !== undefined) node.value = value;
  if (required) node.required = true;
  if (autoComplete) node.autocomplete = autoComplete;
  if (minLength) node.minLength = minLength;
  if (step !== undefined) node.step = step;
  if (min !== undefined) node.min = min;
  if (max !== undefined) node.max = max;
  if (placeholder) node.placeholder = placeholder;
  if (disabled) node.disabled = true;
  if (ariaLabel) node.setAttribute("aria-label", ariaLabel);
  if (content instanceof Node) node.append(content);
  else if (content !== undefined) node.textContent = content;
  return node;
}

function appendField(form, labelText, name, options = {}) {
  const label = element("label", { className: "field" });
  label.append(document.createTextNode(t(labelText)));
  const input = element(options.tag || "input", {
    type: options.type || "text",
    name,
    value: options.value,
    required: options.required !== false,
    autoComplete: options.autoComplete,
    minLength: options.minLength,
    step: options.step,
    min: options.min,
    max: options.max,
    placeholder: options.placeholder,
  });
  if (options.tag === "select") {
    const choices = options.choices || [["LKR", "Sri Lankan Rupee (LKR)"]];
    for (const [choiceValue, choiceLabel] of choices) input.append(element("option", { value: choiceValue }, t(choiceLabel)));
    if (options.value) input.value = options.value;
  }
  label.append(input);
  form.append(label);
}

function notice(text, kind = "") {
  const node = element("p", { className: `notice ${kind}`.trim() }, t(text));
  node.setAttribute("role", kind === "error" ? "alert" : "status");
  return node;
}

function showSignInIfSessionExpired(error) {
  if (!(error instanceof ApiError) || error.status !== 401) return false;
  currentUser = null;
  renderAuth("login", "Your session ended. Please sign in again.");
  return true;
}

function hasAnyRole(...roles) {
  return roles.includes(currentUser?.role);
}

function canEditRecords(view) {
  return view === "customers"
    ? hasAnyRole("TENANT_OWNER", "ADMIN", "SALES_AGENT", "SUPPORT_AGENT")
    : hasAnyRole("TENANT_OWNER", "ADMIN", "CATALOG_MANAGER");
}

function renderAuth(mode = "login", message = "") {
  document.documentElement.lang = getLanguage();
  root.replaceChildren();
  const page = element("div", { className: "auth-page" });
  const aside = element("section", { className: "auth-aside" });
  const brand = element("div", { className: "brand" });
  brand.append(element("span", { className: "brand-mark" }, "O"), document.createTextNode("Orbisly"));
  aside.append(brand);
  const intro = element("div");
  intro.append(element("h1", {}, t("Your social commerce, in one workspace.")));
  intro.append(element("p", {}, t("Keep customer conversations, products, orders and payment reviews together. Your business rules stay yours.")));
  intro.append(notice("Test mode · registration invoices are simulated · no card details or real charges.", "test-note"));
  aside.append(intro);
  aside.append(element("small", {}, t("A configurable CRM for growing businesses.")));

  const main = element("section", { className: "auth-main" });
  const card = element("div", { className: "auth-card" });
  card.append(element("h2", {}, mode === "register" ? t("Create your workspace") : t("Welcome back")));
  card.append(element("p", {}, mode === "register" ? t("Set up your business account to get started.") : t("Sign in to open your business workspace.")));
  if (message) card.append(notice(message, "success"));

  const form = element("form");
  form.noValidate = false;
  if (mode === "register") {
    appendField(form, "Business name", "businessName", { autoComplete: "organization" });
    appendField(form, "Currency", "currency", { tag: "select" });
    appendField(form, "Your name", "ownerName", { autoComplete: "name" });
  }
  appendField(form, "Email", mode === "register" ? "ownerEmail" : "email", { type: "email", autoComplete: "email" });
  appendField(form, "Password", "password", {
    type: "password",
    autoComplete: mode === "register" ? "new-password" : "current-password",
    minLength: mode === "register" ? 12 : undefined,
  });
  if (mode === "register") {
    const paymentInfo = notice("Registration fee: LKR 2,500 · Simulated invoice only. You will not be asked for card details.");
    form.append(paymentInfo);
  }
  const submit = element("button", { className: "primary full", type: "submit" }, mode === "register" ? t("Create workspace") : t("Sign in"));
  form.append(submit);
  const feedback = element("div");
  feedback.setAttribute("aria-live", "polite");
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    feedback.replaceChildren();
    submit.disabled = true;
    submit.textContent = mode === "register" ? t("Creating workspace…") : t("Signing in…");
    try {
      const values = Object.fromEntries(new FormData(form).entries());
      if (mode === "register") {
        const result = await registerWorkspace(values);
        const amount = Number(result.registrationFee ?? result.amount ?? 2500);
        const currency = result.currency || values.currency;
        renderAuth("login", `Workspace created. Registration invoice ${currency} ${amount.toLocaleString()} is simulated (${result.paymentMode || "mock"}); no payment was taken. Sign in to continue.`);
      } else {
        const session = await signIn(values.email, values.password);
        currentUser = { email: session.email, role: session.role, tenantId: session.tenantId };
        renderShell();
        await loadView(hasAnyRole("TENANT_OWNER", "ADMIN") ? "setup" : "overview");
      }
    } catch (error) {
      feedback.append(notice(error instanceof ApiError ? error.message : "The service is unavailable. Please try again.", "error"));
      submit.disabled = false;
      submit.textContent = mode === "register" ? t("Create workspace") : t("Sign in");
    }
  });
  card.append(form, feedback);
  const toggle = element("button", { className: "link-button", type: "button" }, mode === "register" ? t("Already have a workspace? Sign in") : t("New to Orbisly? Create a workspace"));
  toggle.addEventListener("click", () => renderAuth(mode === "register" ? "login" : "register"));
  card.append(toggle);
  card.append(languagePicker(() => renderAuth(mode)));
  main.append(card);
  page.append(aside, main);
  root.append(page);
}

function renderShell() {
  root.replaceChildren();
  const layout = element("div", { className: "app-layout" });
  const sidebar = element("aside", { className: "sidebar" });
  const brand = element("div", { className: "brand" });
  brand.append(element("span", { className: "brand-mark" }, "O"), document.createTextNode("Orbisly"));
  sidebar.append(brand, element("div", { className: "workspace-label" }, `Workspace · ${currentUser.email}`));
  const nav = element("nav", { className: "nav-list", ariaLabel: "Main navigation" });
  for (const view of views) {
    if (view === "setup" && !hasAnyRole("TENANT_OWNER", "ADMIN")) continue;
    const button = element("button", { type: "button" }, t(labels[view]));
    button.dataset.view = view;
    button.addEventListener("click", () => loadView(view));
    nav.append(button);
  }
  sidebar.append(nav);
  const footer = element("div", { className: "sidebar-footer" });
  footer.append(element("span", {}, currentUser.email), element("span", {}, currentUser.role.replaceAll("_", " ")));
  sidebar.append(footer);

  const content = element("section", { className: "content" });
  const topbar = element("header", { className: "topbar" });
  const title = element("div");
  title.append(element("span", { className: "muted" }, t("Your workspace")), element("h1", {}, t("Overview")));
  const actions = element("div");
  actions.append(element("span", { className: "mode-badge" }, t("TEST MODE")), languagePicker(changeAppLanguage), createLogoutButton());
  topbar.append(title, actions);
  const panel = element("div", { className: "panel" });
  panel.id = "view-panel";
  content.append(topbar, notice("Payments are simulated. No card details are stored and no real charges are made."), panel);
  layout.append(sidebar, content);
  root.append(layout);
}

function createLogoutButton() {
  const logout = element("button", { type: "button", className: "secondary" }, t("Sign out"));
  logout.addEventListener("click", async () => {
    try { await signOut(); } catch { /* Local credentials are cleared even when the API is offline. */ }
    currentUser = null;
    renderAuth();
  });
  return logout;
}

function pageRows(payload) {
  return Array.isArray(payload) ? payload : Array.isArray(payload?.content) ? payload.content : [];
}

function pageCount(payload) {
  return Number.isInteger(payload?.totalElements) ? payload.totalElements : pageRows(payload).length;
}

function formatMoney(minor, currency = "LKR") {
  const value = Number(minor || 0) / 100;
  try { return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(value); }
  catch { return `${currency} ${value.toFixed(2)}`; }
}

function renderTable(panel, title, columns, rows, pageInfo = null) {
  panel.replaceChildren(element("h2", {}, t(title)));
  if (!rows.length) {
    panel.append(element("p", { className: "empty" }, t("Nothing here yet. Records created in your workspace will appear here.")));
  } else {
    const wrap = element("div", { className: "table-wrap" });
    const table = element("table");
    const head = element("thead");
    const headerRow = element("tr");
    for (const column of columns) headerRow.append(element("th", {}, t(column.label)));
    head.append(headerRow);
    const body = element("tbody");
    for (const row of rows) {
      const tr = element("tr");
      for (const column of columns) {
        const value = column.render ? column.render(row) : row[column.key];
        const cell = element("td");
        if (value instanceof Node) cell.append(value);
        else cell.textContent = value == null || value === "" ? "—" : String(value);
        tr.append(cell);
      }
      body.append(tr);
    }
    table.append(head, body);
    wrap.append(table);
    panel.append(wrap);
  }

  if (pageInfo && pageInfo.totalPages > 1) {
    const pager = element("div", { className: "pagination" });
    const previous = element("button", { className: "secondary", type: "button" }, t("Previous"));
    previous.disabled = pageInfo.page <= 0;
    previous.addEventListener("click", () => pageInfo.onChange(pageInfo.page - 1));
    const next = element("button", { className: "secondary", type: "button" }, t("Next"));
    next.disabled = pageInfo.page >= pageInfo.totalPages - 1;
    next.addEventListener("click", () => pageInfo.onChange(pageInfo.page + 1));
    pager.append(previous, element("span", { className: "muted" }, `Page ${pageInfo.page + 1} of ${pageInfo.totalPages}`), next);
    panel.append(pager);
  }
}

async function mountCreateForm(view, panel) {
  if (!["customers", "catalog", "orders"].includes(view)) return;
  const allowed = view === "orders"
    ? hasAnyRole("TENANT_OWNER", "ADMIN", "SALES_AGENT")
    : canEditRecords(view);
  if (!allowed) return;
  const details = element("details", { className: "create-panel" });
  const summary = element("summary", {}, {
    customers: t("Add customer"),
    catalog: t("Add product"),
    orders: t("Create draft order"),
  }[view]);
  const form = element("form", { className: "create-form" });
  const feedback = element("div");
  feedback.setAttribute("aria-live", "polite");
  details.append(summary, form, feedback);

  if (view === "customers") {
    appendField(form, "Customer name", "displayName", { autoComplete: "name" });
    appendField(form, "Email (optional)", "email", { type: "email", required: false, autoComplete: "email" });
    appendField(form, "Phone (optional)", "phone", { type: "tel", required: false, autoComplete: "tel" });
    appendField(form, "Preferred language", "preferredLanguage", {
      tag: "select", value: "en", choices: [["en", "English"], ["si", "Sinhala"], ["ta", "Tamil"]],
    });
  } else if (view === "catalog") {
    appendField(form, "Product name", "name");
    appendField(form, "Description (optional)", "description", { tag: "textarea", required: false });
    appendField(form, "Price in LKR", "price", { type: "number", min: "0", step: "0.01", placeholder: "0.00" });
    appendField(form, "SKU (optional)", "sku", { required: false });
    appendField(form, "Availability", "availabilityStatus", {
      tag: "select", value: "IN_STOCK", choices: [["IN_STOCK", "In stock"], ["OUT_OF_STOCK", "Out of stock"], ["PREORDER", "Preorder"], ["UNAVAILABLE", "Unavailable"]],
    });
  } else {
    appendField(form, "Customer", "customerId", { tag: "select", choices: [["", "Choose a customer"]] });
    appendField(form, "Product", "productId", { tag: "select", choices: [["", "Choose a product"]] });
    appendField(form, "Quantity", "quantity", { type: "number", min: "1", step: "1", value: "1" });
    const [customers, products] = await Promise.all([
      request("/customers/page?page=0&size=100"),
      request("/catalog/products/page?page=0&size=100"),
    ]);
    const customerSelect = form.elements.namedItem("customerId");
    const productSelect = form.elements.namedItem("productId");
    for (const customer of pageRows(customers)) {
      customerSelect.append(element("option", { value: customer.id }, customer.displayName));
    }
    for (const product of pageRows(products)) {
      if (["OUT_OF_STOCK", "UNAVAILABLE"].includes(product.availabilityStatus)) continue;
      productSelect.append(element("option", { value: product.id }, `${product.name} · ${formatMoney(product.priceMinor, product.currency)}`));
    }
    if (customerSelect.options.length === 1 || productSelect.options.length === 1) {
      feedback.append(notice("Add an available customer and product before creating an order."));
    }
  }

  const submit = element("button", { className: "primary", type: "submit" }, {
    customers: t("Save customer"),
    catalog: t("Save product"),
    orders: t("Create draft order"),
  }[view]);
  form.append(submit);
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    feedback.replaceChildren();
    submit.disabled = true;
    try {
      const values = Object.fromEntries(new FormData(form).entries());
      let resource;
      let payload;
      if (view === "customers") {
        resource = "/customers";
        payload = {
          displayName: values.displayName,
          email: values.email || null,
          phone: values.phone || null,
          preferredLanguage: values.preferredLanguage,
        };
      } else if (view === "catalog") {
        const priceMinor = Math.round(Number(values.price) * 100);
        if (!Number.isSafeInteger(priceMinor) || priceMinor < 0) throw new Error("Enter a valid LKR price.");
        resource = "/catalog/products";
        payload = {
          name: values.name,
          description: values.description || null,
          priceMinor,
          currency: "LKR",
          sku: values.sku || null,
          availabilityStatus: values.availabilityStatus,
        };
      } else {
        const quantity = Number(values.quantity);
        if (!Number.isSafeInteger(quantity) || quantity < 1) throw new Error("Enter a whole quantity greater than zero.");
        resource = "/orders";
        payload = { customerId: values.customerId, items: [{ productId: values.productId, quantity }] };
      }
      await request(resource, { method: "POST", body: payload });
      await loadView(view, 0);
      document.querySelector("#view-panel")?.prepend(notice(
        view === "orders" ? "Draft order created. No payment was charged." : "Saved to this workspace.",
        "success",
      ));
    } catch (error) {
      if (showSignInIfSessionExpired(error)) return;
      feedback.append(notice(error instanceof ApiError ? error.message : error.message || "Could not save this record.", "error"));
      submit.disabled = false;
    }
  });
  panel.append(details);
}

function mountEditForm(view, row, panel) {
  const details = element("details", { className: "create-panel edit-panel" });
  details.open = true;
  details.append(element("summary", {}, view === "customers" ? t("Edit customer") : t("Edit product")));
  const form = element("form", { className: "create-form" });
  const feedback = element("div");
  feedback.setAttribute("aria-live", "polite");
  if (view === "customers") {
    appendField(form, "Customer name", "displayName", { value: row.displayName, autoComplete: "name" });
    appendField(form, "Email (optional)", "email", { type: "email", required: false, value: row.email || "", autoComplete: "email" });
    appendField(form, "Phone (optional)", "phone", { type: "tel", required: false, value: row.phone || "", autoComplete: "tel" });
    appendField(form, "Preferred language", "preferredLanguage", {
      tag: "select", value: row.preferredLanguage,
      choices: [["en", "English"], ["si", "Sinhala"], ["ta", "Tamil"]],
    });
  } else {
    appendField(form, "Product name", "name", { value: row.name });
    appendField(form, "Description (optional)", "description", { tag: "textarea", required: false, value: row.description || "" });
    appendField(form, `Price in ${row.currency}`, "price", {
      type: "number", min: "0", step: "0.01", value: (Number(row.priceMinor || 0) / 100).toFixed(2),
    });
    appendField(form, "SKU (optional)", "sku", { required: false, value: row.sku || "" });
    appendField(form, "Availability", "availabilityStatus", {
      tag: "select", value: row.availabilityStatus,
      choices: [["IN_STOCK", "In stock"], ["OUT_OF_STOCK", "Out of stock"], ["PREORDER", "Preorder"], ["UNAVAILABLE", "Unavailable"]],
    });
  }
  const save = element("button", { className: "primary", type: "submit" }, t("Save changes"));
  form.append(save);
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    feedback.replaceChildren();
    save.disabled = true;
    try {
      const values = Object.fromEntries(new FormData(form).entries());
      let resource;
      let payload;
      if (view === "customers") {
        resource = `/customers/${encodeURIComponent(row.id)}`;
        payload = {
          displayName: values.displayName,
          email: values.email || "",
          phone: values.phone || "",
          preferredLanguage: values.preferredLanguage,
        };
      } else {
        const priceMinor = Math.round(Number(values.price) * 100);
        if (!Number.isSafeInteger(priceMinor) || priceMinor < 0) throw new Error("Enter a valid product price.");
        resource = `/catalog/products/${encodeURIComponent(row.id)}`;
        payload = {
          name: values.name,
          description: values.description || null,
          priceMinor,
          currency: row.currency,
          sku: values.sku || null,
          availabilityStatus: values.availabilityStatus,
          productUrl: row.productUrl || null,
          customAttributes: row.customAttributes || "{}",
        };
      }
      await request(resource, { method: "PATCH", body: payload });
      await loadView(view, pageState[view] || 0);
      document.querySelector("#view-panel")?.prepend(notice("Changes saved to this workspace.", "success"));
    } catch (error) {
      if (showSignInIfSessionExpired(error)) return;
      feedback.append(notice(error instanceof ApiError ? error.message : error.message || "Could not save these changes.", "error"));
      save.disabled = false;
    }
  });
  details.append(form, feedback);
  return details;
}

function showStats(panel, data) {
  panel.replaceChildren(element("h2", {}, t("Workspace overview")));
  panel.append(element("p", { className: "muted" }, t("Live records from your tenant. This page does not use sample business data.")));
  const stats = element("div", { className: "stats" });
  for (const [label, value] of data) {
    const card = element("article", { className: "panel" });
    card.append(element("span", { className: "stat-label" }, t(label)), element("strong", { className: "stat-value" }, String(value)));
    stats.append(card);
  }
  panel.append(stats);
}

function actionButton(label, handler, className = "secondary") {
  const button = element("button", { className, type: "button" }, t(label));
  button.addEventListener("click", handler);
  return button;
}

function orderActions(order) {
  if (order.status === "DRAFT") {
    if (!hasAnyRole("TENANT_OWNER", "ADMIN", "SALES_AGENT")) return "—";
    return actionButton("Submit for review", () => updateOrder(order, "submit"));
  }
  if (order.status === "PAYMENT_REVIEW" && hasAnyRole("TENANT_OWNER", "ADMIN")) {
    const controls = element("div", { className: "row-actions" });
    controls.append(
      actionButton("Approve", () => updateOrder(order, "APPROVE")),
      actionButton("Reject", () => updateOrder(order, "REJECT")),
    );
    return controls;
  }
  return "—";
}

async function updateOrder(order, action) {
  const panel = document.querySelector("#view-panel");
  if (action === "submit") {
    if (!window.confirm("Submit this draft to the manual payment review queue? This does not charge a card.")) return;
  } else if (!window.confirm(`Record a manual ${action.toLowerCase()} decision? This updates the CRM only and does not contact a payment gateway.`)) {
    return;
  }
  let reason = null;
  if (action === "REJECT") reason = window.prompt("Reason for rejection (optional):");
  try {
    if (action === "submit") {
      await request(`/orders/${order.id}/submit-payment-review`, { method: "POST" });
    } else {
      await request(`/orders/${order.id}/payment-action/${action.toLowerCase()}`, {
        method: "POST",
        body: { reason: reason || null },
      });
    }
    await loadView("orders", pageState.orders || 0);
  } catch (error) {
    if (showSignInIfSessionExpired(error)) return;
    panel.append(notice(error instanceof ApiError ? error.message : "The order could not be updated.", "error"));
  }
}

async function openConversation(conversation) {
  const panel = document.querySelector("#view-panel");
  panel.replaceChildren(element("p", { className: "loading-state" }, t("Loading conversation…")));
  try {
    const messages = await request(`/conversations/${conversation.id}/messages`);
    panel.replaceChildren();
    const toolbar = element("div", { className: "toolbar" });
    toolbar.append(element("div", {}, element("h2", {}, `${conversation.channel} conversation`)));
    toolbar.append(actionButton("Back to conversations", () => loadView("conversations")));
    panel.append(toolbar, element("p", { className: "muted" }, `Status: ${conversation.status} · Customer: ${conversation.customerId}`));
    panel.append(notice("Replies saved here are CRM records only. WhatsApp/Messenger delivery is not connected; no customer will receive them."));
    const history = element("ol", { className: "message-list" });
    for (const message of messages) {
      const item = element("li", { className: `message ${message.direction === "OUTBOUND" ? "outbound" : "inbound"}` });
      item.append(
        element("strong", {}, `${message.direction} · ${message.deliveryStatus || "RECORDED"}`),
        element("p", {}, message.body || "Attachment message"),
        element("small", {}, new Date(message.createdAt).toLocaleString()),
      );
      history.append(item);
    }
    if (!messages.length) history.append(element("li", { className: "empty" }, t("No messages have been recorded yet.")));
    panel.append(history);

    if (!hasAnyRole("TENANT_OWNER", "ADMIN", "SALES_AGENT", "SUPPORT_AGENT")) {
      panel.append(notice("Your workspace role can view this conversation but cannot add a reply."));
      return;
    }

    const form = element("form", { className: "reply-form" });
    appendField(form, "Reply text (saved but not sent)", "body", { tag: "textarea", minLength: 1 });
    const save = element("button", { className: "primary", type: "submit" }, t("Save unsent reply"));
    form.append(save);
    const aiFeedback = element("div");
    aiFeedback.setAttribute("aria-live", "polite");
    const suggest = actionButton(copy("Generate AI reply", "AI පිළිතුරක් සකසන්න"), async () => {
      const latest = [...messages].reverse().find(message => message.direction === "INBOUND" && message.body);
      if (!latest) {
        aiFeedback.replaceChildren(notice(copy("No customer text message is available to reply to.", "පිළිතුරු දීමට පාරිභෝගික පණිවිඩයක් නැත.")));
        return;
      }
      suggest.disabled = true;
      aiFeedback.replaceChildren(notice(copy("Preparing a reply from your business data…", "ඔබේ ව්‍යාපාර දත්ත අනුව පිළිතුර සකසමින්…")));
      try {
        const reply = await request("/ai/preview", { method: "POST", body: {
          message: latest.body, conversationId: conversation.id,
        } });
        if (!panel.isConnected || panel.dataset.view !== "conversations" || !form.isConnected) return;
        form.elements.body.value = reply.suggestedReply;
        aiFeedback.replaceChildren(notice(reply.mode === "gemini"
          ? copy("Gemini draft ready. Review before saving. Customer delivery is not connected yet.",
            "Gemini කෙටුම්පත සූදානම්. සුරකින්න පෙර පරීක්ෂා කරන්න. පාරිභෝගිකයාට යැවීම තවම සම්බන්ධ නැත.")
          : copy("Mock suggestion only. No live AI provider was used.", "පරීක්ෂණ යෝජනාවක් පමණයි. සැබෑ AI provider භාවිත කළේ නැත.")));
      } catch (error) {
        if (showSignInIfSessionExpired(error)) return;
        aiFeedback.replaceChildren(notice(copy("Could not generate a reply. You can still type a reply manually.", "AI පිළිතුර සකස් කළ නොහැකි වුණා. ඔබට පිළිතුර ලියන්න පුළුවන්."), "error"));
      } finally { suggest.disabled = false; }
    });
    form.append(suggest, aiFeedback);
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      save.disabled = true;
      try {
        const body = new FormData(form).get("body").trim();
        if (!body) throw new Error("Enter reply text first.");
        await request(`/conversations/${conversation.id}/messages`, {
          method: "POST",
          body: { direction: "OUTBOUND", messageType: "TEXT", body },
        });
        await openConversation(conversation);
      } catch (error) {
        if (showSignInIfSessionExpired(error)) return;
        save.disabled = false;
        panel.prepend(notice(error instanceof ApiError ? error.message : error.message || "Reply could not be saved.", "error"));
      }
    });
    panel.append(form);
  } catch (error) {
    if (showSignInIfSessionExpired(error)) return;
    panel.replaceChildren(notice(error instanceof ApiError ? error.message : "Conversation could not be loaded.", "error"));
    panel.append(actionButton("Back to conversations", () => loadView("conversations")));
  }
}

async function loadSettingsView(panel) {
  panel.replaceChildren(element("p", { className: "loading-state" }, t("Loading settings…")));
  try {
    const profile = await request("/account");
    panel.replaceChildren(element("h2", {}, t("Settings")));
    const languageCard = element("section", { className: "setup-card" });
    languageCard.append(element("h3", {}, copy("App language", "App එකේ භාෂාව")),
      element("p", {}, copy("Choose English or Sinhala. This changes the app interface, not your customers' language.",
        "English හෝ සිංහල තෝරන්න. මෙයින් app එකේ භාෂාව වෙනස් වේ; පාරිභෝගිකයන්ගේ භාෂාව වෙනස් නොවේ.")),
      languagePicker(changeAppLanguage));
    panel.append(languageCard);
    panel.append(element("p", { className: "muted" }, t("Manage your account profile and workspace billing.")));

    // ── Profile card ──────────────────────────────────────────────────
    const profileCard = element("section", { className: "panel" });
    profileCard.append(element("h3", {}, t("Account profile")));
    profileCard.append(element("p", {}, `Email: ${profile.email}`));
    profileCard.append(element("p", {}, `Role: ${(profile.role || "").replaceAll("_", " ")}`));
    profileCard.append(element("p", {}, `Status: ${profile.status || "ACTIVE"}`));

    // Display name edit form
    const nameDetails = element("details", { className: "create-panel" });
    nameDetails.append(element("summary", {}, t("Change display name")));
    const nameForm = element("form", { className: "create-form" });
    const nameFeedback = element("div");
    nameFeedback.setAttribute("aria-live", "polite");
    appendField(nameForm, "Full name", "fullName", { value: profile.fullName, autoComplete: "name" });
    const saveNameBtn = element("button", { className: "primary", type: "submit" }, t("Save name"));
    nameForm.append(saveNameBtn);
    nameForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      nameFeedback.replaceChildren();
      saveNameBtn.disabled = true;
      try {
        const fullName = new FormData(nameForm).get("fullName").trim();
        if (!fullName) throw new Error("Enter a name.");
        await request("/account", { method: "PATCH", body: { fullName } });
        nameFeedback.append(notice("Display name updated.", "success"));
        currentUser = { ...currentUser };
      } catch (error) {
        if (showSignInIfSessionExpired(error)) return;
        nameFeedback.append(notice(error instanceof ApiError ? error.message : error.message || "Could not update name.", "error"));
      } finally {
        saveNameBtn.disabled = false;
      }
    });
    nameDetails.append(nameForm, nameFeedback);
    profileCard.append(nameDetails);

    // Password change form
    const pwDetails = element("details", { className: "create-panel" });
    pwDetails.append(element("summary", {}, t("Change password")));
    const pwForm = element("form", { className: "create-form" });
    const pwFeedback = element("div");
    pwFeedback.setAttribute("aria-live", "polite");
    appendField(pwForm, "Current password", "currentPassword", { type: "password", autoComplete: "current-password" });
    appendField(pwForm, "New password (min 12 characters)", "newPassword", { type: "password", autoComplete: "new-password", minLength: 12 });
    const savePwBtn = element("button", { className: "primary", type: "submit" }, t("Change password"));
    pwForm.append(savePwBtn);
    pwForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      pwFeedback.replaceChildren();
      savePwBtn.disabled = true;
      try {
        const values = Object.fromEntries(new FormData(pwForm).entries());
        if ((values.newPassword || "").length < 12) throw new Error("New password must be at least 12 characters.");
        await request("/account", { method: "PATCH", body: { currentPassword: values.currentPassword, newPassword: values.newPassword } });
        pwFeedback.append(notice("Password changed. All other sessions have been signed out.", "success"));
        pwForm.reset();
      } catch (error) {
        if (showSignInIfSessionExpired(error)) return;
        pwFeedback.append(notice(error instanceof ApiError ? error.message : error.message || "Could not change password.", "error"));
      } finally {
        savePwBtn.disabled = false;
      }
    });
    pwDetails.append(pwForm, pwFeedback);
    profileCard.append(pwDetails);
    panel.append(profileCard);

    // ── Billing quick-actions (owner/admin only) ───────────────────────
    if (hasAnyRole("TENANT_OWNER", "ADMIN")) {
      const billingCard = element("section", { className: "panel" });
      billingCard.append(element("h3", {}, t("Billing quick-actions")));
      billingCard.append(notice("Invoices are simulated. No card details are stored and no real charges are made.", "test-note"));
      const billingFeedback = element("div");
      billingFeedback.setAttribute("aria-live", "polite");

      const monthlyBtn = element("button", { className: "secondary", type: "button" }, t("Generate monthly invoice (LKR 2,000)"));
      monthlyBtn.addEventListener("click", async () => {
        billingFeedback.replaceChildren();
        monthlyBtn.disabled = true;
        try {
          const inv = await request("/billing/invoices/monthly", { method: "POST" });
          billingFeedback.append(notice(`Monthly invoice ${inv.invoiceNumber} created — ${inv.currency} ${inv.amount} (${inv.status}).`, "success"));
        } catch (error) {
          if (showSignInIfSessionExpired(error)) return;
          billingFeedback.append(notice(error instanceof ApiError ? error.message : "Could not create monthly invoice.", "error"));
        } finally {
          monthlyBtn.disabled = false;
        }
      });

      const nextCycleBtn = element("button", { className: "secondary", type: "button" }, t("Generate next-cycle invoice (base + AI usage)"));
      nextCycleBtn.addEventListener("click", async () => {
        billingFeedback.replaceChildren();
        nextCycleBtn.disabled = true;
        try {
          const inv = await request("/billing/invoices/next-cycle", { method: "POST" });
          billingFeedback.append(notice(`Next-cycle invoice ${inv.invoiceNumber} created — ${inv.currency} ${inv.amount} for period ${inv.billingPeriod} (${inv.status}).`, "success"));
        } catch (error) {
          if (showSignInIfSessionExpired(error)) return;
          billingFeedback.append(notice(error instanceof ApiError ? error.message : "Could not create next-cycle invoice.", "error"));
        } finally {
          nextCycleBtn.disabled = false;
        }
      });

      const btnRow = element("div", { className: "row-actions" });
      btnRow.append(monthlyBtn, nextCycleBtn);
      billingCard.append(btnRow, billingFeedback);
      panel.append(billingCard);
    }
  } catch (error) {
    if (showSignInIfSessionExpired(error)) return;
    panel.replaceChildren(notice("Could not load settings. Check the connection and try again.", "error"));
  }
}

async function loadView(view, page = pageState[view] || 0) {
  pageState[view] = page;
  const panel = document.querySelector("#view-panel");
  const heading = document.querySelector(".topbar h1");
  panel.dataset.view = view;
  const navButtons = document.querySelectorAll("[data-view]");
  heading.textContent = t(labels[view]);
  for (const button of navButtons) button.setAttribute("aria-current", button.dataset.view === view ? "page" : "false");
  panel.replaceChildren(element("p", { className: "loading-state" }, t("Loading your workspace…")));
  const endpoints = {
    conversations: ["/conversations/page", "Conversations", [
      { label: "Channel", key: "channel" }, { label: "Status", key: "status" }, { label: "Customer", key: "customerId" },
      { label: "Messages", render: (row) => actionButton("Open", () => openConversation(row)) },
    ]],
    customers: ["/customers/page", "Customers", [
      { label: "Name", key: "displayName" }, { label: "Email", key: "email" }, { label: "Phone", key: "phone" }, { label: "Language", key: "preferredLanguage" },
      { label: "Actions", render: (row) => canEditRecords("customers") ? actionButton("Edit", () => {
        const viewPanel = document.querySelector("#view-panel");
        viewPanel?.querySelector(".edit-panel")?.remove();
        if (viewPanel) viewPanel.prepend(mountEditForm("customers", row, viewPanel));
      }) : "—" },
    ]],
    catalog: ["/catalog/products/page", "Catalog", [
      { label: "Product", key: "name" }, { label: "SKU", key: "sku" }, { label: "Price", render: (row) => formatMoney(row.priceMinor, row.currency) }, { label: "Availability", key: "availabilityStatus" },
      { label: "Actions", render: (row) => canEditRecords("catalog") ? actionButton("Edit", () => {
        const viewPanel = document.querySelector("#view-panel");
        viewPanel?.querySelector(".edit-panel")?.remove();
        if (viewPanel) viewPanel.prepend(mountEditForm("catalog", row, viewPanel));
      }) : "—" },
    ]],
    orders: ["/orders/page", "Orders", [
      { label: "Order", render: (row) => `#${String(row.id).slice(0, 8)}` }, { label: "Amount", render: (row) => formatMoney(row.totalMinor, row.currency) }, { label: "Status", key: "status" }, { label: "Payment", key: "paymentStatus" },
      { label: "Review", render: (row) => orderActions(row) },
    ]],
    billing: ["/billing/invoices", "Billing invoices", [
      { label: "Invoice", key: "invoiceNumber" }, { label: "Type", key: "invoiceType" }, { label: "Amount", render: (row) => `${row.currency} ${row.amount}` }, { label: "Status", key: "status" },
    ]],
  };

  try {
    if (view === "settings") {
      await loadSettingsView(panel);
      return;
    }
    if (view === "orders") {
      await renderOrders(panel, {
        request, element, appendField, notice, actionButton, renderTable, formatMoney,
        onSessionExpired: showSignInIfSessionExpired,
        canManage: hasAnyRole("TENANT_OWNER", "ADMIN"), orderActions,
        mountCreateForm: () => mountCreateForm("orders", panel),
      }, ordersState);
      return;
    }
    if (view === "setup") {
      if (!hasAnyRole("TENANT_OWNER", "ADMIN")) {
        panel.replaceChildren(notice("Only the business owner or an admin can change business setup.", "error"));
        return;
      }
      await renderBusinessSetup(panel, {
        request, element, appendField, notice, actionButton,
        navigate: loadView,
        onSessionExpired: showSignInIfSessionExpired,
      });
      return;
    }
    if (view === "overview") {
      const [conversations, customers, products, orders] = await Promise.all([
        request(`/conversations/page?page=0&size=${pageSize}`),
        request(`/customers/page?page=0&size=${pageSize}`),
        request(`/catalog/products/page?page=0&size=${pageSize}`),
        request(`/orders/page?page=0&size=${pageSize}`),
      ]);
      showStats(panel, [
        ["Conversations", pageCount(conversations)],
        ["Customers", pageCount(customers)],
        ["Products", pageCount(products)],
        ["Orders", pageCount(orders)],
      ]);
      return;
    }
    const [path, title, columns] = endpoints[view];
    const payload = view === "billing"
      ? await request(path)
      : await request(`${path}?page=${page}&size=${pageSize}`);
    renderTable(panel, title, columns, pageRows(payload), view === "billing" ? null : {
      page,
      totalPages: payload.totalPages || 1,
      onChange: (nextPage) => loadView(view, nextPage),
    });
    await mountCreateForm(view, panel);
  } catch (error) {
    if (showSignInIfSessionExpired(error)) return;
    panel.replaceChildren(notice(
      error instanceof ApiError && error.status === 403
        ? "Your role does not have permission to view this section."
        : "We could not load this section. Check the connection and try again.",
      "error",
    ));
    const retry = element("button", { className: "secondary" }, t("Retry"));
    retry.addEventListener("click", () => loadView(view));
    panel.append(retry);
  }
}

function languagePicker(onChange) {
  const label = element("label", { className: "language-picker" });
  label.append(document.createTextNode(copy("Language", "භාෂාව")));
  const select = element("select", { ariaLabel: copy("App language", "App එකේ භාෂාව") });
  select.append(element("option", { value: "en" }, t("English")), element("option", { value: "si" }, t("සිංහල")));
  select.value = getLanguage();
  select.addEventListener("change", () => {
    setLanguage(select.value);
    onChange();
  });
  label.append(select);
  return label;
}

function changeAppLanguage() {
  const view = document.querySelector("#view-panel")?.dataset.view || "setup";
  document.documentElement.lang = getLanguage();
  renderShell();
  loadView(view);
}

function renderLanguageChoice() {
  document.documentElement.lang = getLanguage();
  const page = element("section", { className: "language-welcome auth-card" });
  page.append(element("h1", {}, "Orbisly"), element("h2", {}, t("Choose your language / ඔබේ භාෂාව තෝරන්න")),
    element("p", {}, t("You can change this later in Settings. / පසුව සැකසුම් තුළින් මෙය වෙනස් කළ හැකියි.")));
  for (const [code, label] of [["en", "Continue in English"], ["si", "සිංහලෙන් ඉදිරියට යන්න"]]) {
    page.append(actionButton(label, () => { setLanguage(code); renderAuth(); }, "primary full"));
  }
  root.replaceChildren(page);
}

if (hasLanguagePreference()) renderAuth();
else renderLanguageChoice();
