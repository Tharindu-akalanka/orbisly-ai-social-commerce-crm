import { copy, getLanguage } from "./i18n.mjs";

export async function renderBusinessSetup(panel, ui) {
  const { request, element: el, appendField, notice, actionButton, navigate, onSessionExpired } = ui;
  const active = () => panel.isConnected && panel.dataset.view === "setup";
  const [progress, learning, allFacts] = await Promise.all([
    request("/business-setup"), request("/business-learning"), request("/business-knowledge/facts"),
  ]);
  if (!active()) return;
  panel.replaceChildren();
  panel.append(el("h2", {}, copy("Let's set up your business", "ඔබේ ව්‍යාපාරය සකසමු")));
  panel.append(el("p", { className: "muted" }, copy(
    "Tell your assistant how your business works. Add products, then connect your customer channels.",
    "ඔබේ ව්‍යාපාරය ගැන assistantට කියා දෙන්න. භාණ්ඩ එකතු කර පාරිභෝගිකයන්ගේ messages ලැබෙන මාධ්‍ය සම්බන්ධ කරන්න.")));
  const steps = el("ol", { className: "setup-steps" });
  const stepLabels = [
    [Boolean(progress.profile?.description?.trim()), copy("Business details", "ව්‍යාපාර විස්තර")],
    [progress.activeProductCount > 0, copy("Products", "භාණ්ඩ")],
    [progress.businessFactCount > 0, copy("Business memories", "ව්‍යාපාර මතක")],
    [false, copy("Customer channels", "පාරිභෝගික මාධ්‍ය")],
  ];
  for (const [done, label] of stepLabels) steps.append(el("li", { className: done ? "step-complete" : "" },
    `${done ? "✓" : "○"} ${label}`));
  panel.append(steps);

  const details = el("details", { className: "create-panel" });
  details.open = !progress.profile?.description;
  details.append(el("summary", {}, copy("1. Business details", "1. ව්‍යාපාර විස්තර")));
  const form = el("form", { className: "create-form" });
  appendField(form, copy("Business name", "ව්‍යාපාරයේ නම"), "businessName", { value: progress.profile?.businessName || "" });
  appendField(form, copy("What does your business do?", "ඔබේ ව්‍යාපාරයෙන් කරන්නේ මොනවාද?"), "description", {
    tag: "textarea", value: progress.profile?.description || "", minLength: 3,
  });
  appendField(form, copy("Usual reply style", "සාමාන්‍ය කතා කරන රටාව"), "replyTone", {
    tag: "select", value: progress.profile?.replyTone || "friendly",
    choices: [["friendly", copy("Friendly", "සුහද")], ["professional", copy("Professional", "වෘත්තීය")],
      ["casual", copy("Casual", "සැහැල්ලු")], ["formal", copy("Formal", "විධිමත්")]],
  });
  const profileFeedback = el("div");
  const saveProfile = el("button", { type: "submit", className: "primary" }, copy("Save business details", "ව්‍යාපාර විස්තර සුරකින්න"));
  form.append(saveProfile);
  form.addEventListener("submit", async event => {
    event.preventDefault(); saveProfile.disabled = true; profileFeedback.replaceChildren();
    try {
      const values = Object.fromEntries(new FormData(form).entries());
      await request("/business-profile", { method: "PUT", body: { ...values,
        supportedLanguages: progress.profile?.supportedLanguages || '["en","si"]',
        customRules: progress.profile?.customRules || "{}", enabledActions: progress.profile?.enabledActions || "[]",
      } });
      await refresh();
    } catch (error) { showError(error, profileFeedback); saveProfile.disabled = false; }
  });
  details.append(form, profileFeedback); panel.append(details);
  const catalog = el("section", { className: "setup-card" });
  catalog.append(el("h3", {}, copy("2. Products and stock", "2. භාණ්ඩ සහ තොග")),
    el("p", {}, copy("Keep prices, variants and stock up to date so replies use your current information.",
      "නිවැරදි replies සඳහා මිල, භාණ්ඩ වර්ග සහ තොග විස්තර යාවත්කාලීනව තබන්න.")),
    actionButton(copy("Manage products", "භාණ්ඩ කළමනාකරණය කරන්න"), () => navigate("catalog")));
  panel.append(catalog);

  const chat = el("section", { className: "setup-card learning-chat" });
  chat.append(el("h3", {}, copy("3. Teach your business assistant", "3. ඔබේ business assistantට කියා දෙන්න")));
  chat.append(notice(learning.mode === "GEMINI"
    ? copy("Powered by Gemini. Only memories you approve are saved as business knowledge.",
      "Gemini භාවිත කරයි. ව්‍යාපාර දැනුම ලෙස සුරකින්නේ ඔබ අනුමත කරන මතක පමණයි.")
    : copy("Guided setup mode. Gemini is not enabled; these are preset questions, not live AI replies.",
      "ප්‍රශ්න අනුව යන setup මාදිලිය. Gemini සක්‍රීය නැත; මේවා පෙර සකස් කළ ප්‍රශ්නයි.")));
  const history = el("ol", { className: "message-list learning-history" });
  const welcome = copy("Tell me about your business: what do you sell, and what makes it special? I'll ask a few questions, including examples of how you reply to customers.",
    "ඔබේ ව්‍යාපාරය ගැන කියන්න: විකුණන්නේ මොනවාද? විශේෂත්වය මොකක්ද? ඔබ customersලාට reply කරන රටාව ගැනත් ප්‍රශ්න කිහිපයක් අහන්නම්.");
  history.append(el("li", { className: "message inbound" }, welcome));
  for (const turn of learning.transcript) {
    const item = el("li", { className: `message ${turn.role === "user" ? "outbound" : "inbound"}` });
    item.append(el("strong", {}, turn.role === "user" ? copy("You", "ඔබ") : "Orbisly"), el("p", {}, turn.text));
    history.append(item);
  }
  chat.append(history);
  const chatFeedback = el("div"); chatFeedback.setAttribute("aria-live", "polite");
  const messageForm = el("form", { className: "reply-form" });
  appendField(messageForm, copy("Your message", "ඔබේ පණිවිඩය"), "message", { tag: "textarea" });
  messageForm.querySelector("textarea").maxLength = 4000;
  const send = el("button", { className: "primary", type: "submit", disabled: !learning.ready }, copy("Send", "යවන්න"));
  messageForm.append(send);
  messageForm.addEventListener("submit", async event => {
    event.preventDefault(); send.disabled = true; chatFeedback.replaceChildren();
    chatFeedback.append(notice(copy("Thinking…", "පිළිතුර සකසමින්…")));
    try {
      await request("/business-learning/messages", { method: "POST", body: {
        version: learning.version, language: getLanguage(), message: new FormData(messageForm).get("message").trim(),
      } });
      await refresh();
    } catch (error) { chatFeedback.replaceChildren(); showError(error, chatFeedback); send.disabled = !learning.ready; }
  });
  if (!learning.ready) chat.append(notice(copy("The assistant needs server setup. Your saved memories remain available.",
    "Assistant සඳහා server setup අවශ්‍යයි. සුරැකි මතක තවමත් භාවිත කළ හැකියි.")));
  chat.append(messageForm, chatFeedback);
  if (learning.transcript.length) chat.append(actionButton(copy("Start a new chat (keep saved memories)", "සුරැකි මතක තබා අලුත් chat එකක් පටන් ගන්න"), async () => {
    if (!window.confirm(copy("Clear this learning chat and unsaved suggestions? Saved business memories will be kept.",
      "මෙම chat එක සහ සුරැකි නැති යෝජනා ඉවත් කරන්නද? සුරැකි ව්‍යාපාර මතක තබාගනී."))) return;
    try { await request("/business-learning/reset", { method: "POST", body: { version: learning.version } }); await refresh(); }
    catch (error) { showError(error, chatFeedback); }
  }));
  panel.append(chat);

  if (learning.pendingFacts.length) {
    const memories = el("section", { className: "setup-card memory-proposals" });
    memories.append(el("h3", {}, copy("Suggested business memories", "යෝජිත ව්‍යාපාර මතක")),
      el("p", {}, copy("Check these details before saving. New memories do not replace older policies; archive outdated ones below.",
        "සුරකින්න පෙර තොරතුරු පරීක්ෂා කරන්න. අලුත් මතක පරණ ප්‍රතිපත්ති වෙනුවට ස්වයංක්‍රීයව යෙදෙන්නේ නැත; පරණ ඒවා පහතින් ඉවත් කරන්න.")));
    const memoryForm = el("form");
    learning.pendingFacts.forEach((fact, index) => {
      const label = el("label", { className: "memory-choice" });
      const checkbox = el("input", { type: "checkbox", name: "memory", value: index });
      label.append(checkbox, el("strong", {}, fact.title), el("p", {}, fact.detail)); memoryForm.append(label);
    });
    const save = el("button", { className: "primary", type: "submit" }, copy("Remember selected details", "තෝරාගත් විස්තර මතක තබාගන්න"));
    const feedback = el("div"); feedback.setAttribute("aria-live", "polite");
    memoryForm.append(save);
    memoryForm.addEventListener("submit", async event => {
      event.preventDefault(); feedback.replaceChildren();
      const indexes = new FormData(memoryForm).getAll("memory").map(Number);
      if (!indexes.length) { feedback.append(notice(copy("Select at least one memory.", "අවම වශයෙන් එක් මතකයක් තෝරන්න."), "error")); return; }
      save.disabled = true;
      try { await request("/business-learning/memories", { method: "POST", body: { version: learning.version, indexes } }); await refresh(); }
      catch (error) { showError(error, feedback); save.disabled = false; }
    });
    memories.append(memoryForm, actionButton(copy("Discard suggestions", "යෝජනා ඉවත් කරන්න"), async () => {
      try { await request("/business-learning/discard", { method: "POST", body: { version: learning.version } }); await refresh(); }
      catch (error) { showError(error, feedback); }
    }), feedback); panel.append(memories);
  }

  const saved = el("section", { className: "setup-card" });
  saved.append(el("h3", {}, copy("Saved business memories", "සුරැකි ව්‍යාපාර මතක")));
  const savedFeedback = el("div"); savedFeedback.setAttribute("aria-live", "polite");
  const activeFacts = allFacts.filter(fact => fact.status === "ACTIVE" && !fact.productId);
  if (!activeFacts.length) saved.append(el("p", {}, copy("Approved business details and reply styles will appear here.",
    "අනුමත කළ ව්‍යාපාර විස්තර සහ කතා රටාව මෙතැන පෙන්වයි.")));
  for (const fact of activeFacts) {
    const item = el("details", { className: "create-panel" });
    item.append(el("summary", {}, fact.factKey), el("p", {}, fact.factValue),
      actionButton(copy("Archive this memory", "මෙම මතකය භාවිතයෙන් ඉවත් කරන්න"), async () => {
        try { await request(`/business-knowledge/facts/${fact.id}/archive`, { method: "POST" }); await refresh(); }
        catch (error) { showError(error, savedFeedback); }
      }));
    saved.append(item);
  }
  saved.append(savedFeedback); panel.append(saved);

  const channels = el("section", { className: "setup-card" });
  channels.append(el("h3", {}, copy("4. Connect your customer channels", "4. පාරිභෝගික මාධ්‍ය සම්බන්ධ කරන්න")),
    el("p", {}, copy("Choose a channel. We'll explain the next steps; you won't need developer keys or technical settings.",
      "මාධ්‍යයක් තෝරන්න. ඊළඟ පියවර කියාදෙන්නම්; developer keys හෝ තාක්ෂණික සැකසුම් ඔබට අවශ්‍ය නැත.")));
  for (const channel of progress.channels) {
    const name = channel.provider === "WHATSAPP" ? "WhatsApp" : "Messenger";
    const card = el("details", { className: "create-panel channel-guide" });
    card.append(el("summary", {}, `${name} · ${copy("Not connected", "සම්බන්ධ කර නැත")}`));
    const list = el("ol");
    for (const text of [
      copy("Sign in with Meta using the account that manages your business.", "ඔබේ ව්‍යාපාරය කළමනාකරණය කරන Meta ගිණුමෙන් ඇතුළු වන්න."),
      channel.provider === "WHATSAPP" ? copy("Select your business and WhatsApp number. Verify the number if Meta asks.",
        "ව්‍යාපාරය සහ WhatsApp අංකය තෝරන්න. Meta ඉල්ලුවොත් අංකය තහවුරු කරන්න.")
        : copy("Choose your Facebook Page and allow Orbisly to manage its messages.", "ඔබේ Facebook Page එක තෝරා messages කළමනාකරණයට Orbislyට අවසර දෙන්න."),
      copy("Return to Orbisly and check that the connection is working.", "Orbisly වෙත ආපසු පැමිණ connection එක වැඩ කරන බව පරීක්ෂා කරන්න."),
    ]) list.append(el("li", {}, text));
    card.append(list, notice(copy("Connection setup is not available in this build yet. Orbisly's Meta setup must be completed before you can continue.",
      "මෙම build එකේ තවම connection setup ලබාගත නොහැකියි. ඉදිරියට යාමට Orbisly පැත්තේ Meta setup සම්පූර්ණ කළ යුතුයි.")));
    if (channel.status === "SAVED_NOT_LIVE") card.append(notice(copy("Saved account details exist, but live messaging is not enabled.",
      "ගිණුම් විස්තර සුරැකිව ඇතත් සැබෑ messages යැවීම සක්‍රීය නැත.")));
    channels.append(card);
  }
  panel.append(channels);

  async function refresh() { if (active()) await renderBusinessSetup(panel, ui); }
  function showError(error, target) {
    if (onSessionExpired(error) || !active()) return;
    target.append(notice(error.status === 409
      ? copy("This chat changed or reached its limit. Reload to continue; review pending memories or start a new chat if needed.",
        "මෙම chat එක වෙනස් වී ඇත හෝ සීමාවට පැමිණ ඇත. නැවත පූරණය කර මතක පරීක්ෂා කරන්න හෝ අලුත් chat එකක් පටන් ගන්න.")
      : error.status === 503 ? copy("The assistant is unavailable. Your saved memories are safe. Please try again later.",
        "Assistant දැනට ලබාගත නොහැකියි. සුරැකි මතක ආරක්ෂිතයි. පසුව නැවත උත්සාහ කරන්න.")
      : copy("Could not save this change. Check the connection and try again.", "වෙනස සුරැකීමට නොහැකි වුණා. සම්බන්ධතාවය පරීක්ෂා කර නැවත උත්සාහ කරන්න."), "error"));
    if (error.status === 409) target.append(actionButton(copy("Reload chat", "Chat එක නැවත පූරණය කරන්න"), refresh));
  }
}
