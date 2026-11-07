const storageKey = "orbisly.ui-language";
let language = "en";
let chosen = false;
try {
  const saved = globalThis.localStorage?.getItem(storageKey);
  if (saved === "en" || saved === "si") { language = saved; chosen = true; }
} catch { /* The app remains usable when browser storage is unavailable. */ }

export function getLanguage() { return language; }
export function hasLanguagePreference() { return chosen; }
export function setLanguage(value) {
  if (value !== "en" && value !== "si") throw new Error("Unsupported app language");
  language = value; chosen = true;
  try { globalThis.localStorage?.setItem(storageKey, value); } catch { /* Session-only preference. */ }
  if (globalThis.document) document.documentElement.lang = value;
}
export function copy(en, si) { return language === "si" ? si : en; }

const sinhala = {
  "Overview": "දළ විස්තර", "Business setup": "ව්‍යාපාරය සකසන්න", "Conversations": "කතාබස්",
  "Customers": "පාරිභෝගිකයන්", "Catalog": "භාණ්ඩ", "Orders": "ඇණවුම්", "Billing": "බිල්පත්", "Settings": "සැකසුම්",
  "Your workspace": "ඔබේ වැඩ අවකාශය", "Sign out": "ඉවත් වන්න", "TEST MODE": "පරීක්ෂණ මාදිලිය",
  "Business name": "ව්‍යාපාරයේ නම", "Currency": "මුදල් ඒකකය", "Your name": "ඔබේ නම", "Email": "ඊමේල්",
  "Password": "මුරපදය", "Create workspace": "වැඩ අවකාශය සාදන්න", "Sign in": "ඇතුළු වන්න",
  "Create your workspace": "ඔබේ වැඩ අවකාශය සාදන්න", "Welcome back": "නැවත සාදරයෙන් පිළිගනිමු",
  "Set up your business account to get started.": "ආරම්භ කිරීමට ඔබේ ව්‍යාපාර ගිණුම සකසන්න.",
  "Sign in to open your business workspace.": "ඔබේ ව්‍යාපාර වැඩ අවකාශයට ඇතුළු වන්න.",
  "Already have a workspace? Sign in": "දැනටමත් ගිණුමක් තියෙනවාද? ඇතුළු වන්න",
  "New to Orbisly? Create a workspace": "Orbisly සඳහා අලුත්ද? ගිණුමක් සාදන්න",
  "Creating workspace…": "ගිණුම සාදමින්…", "Signing in…": "ඇතුළු වෙමින්…",
  "Your social commerce, in one workspace.": "ඔබේ online ව්‍යාපාරය එකම තැනකින්.",
  "Keep customer conversations, products, orders and payment reviews together. Your business rules stay yours.": "පාරිභෝගික කතාබස්, භාණ්ඩ, ඇණවුම් සහ ගෙවීම් එක තැනකින් කළමනාකරණය කරන්න.",
  "A configurable CRM for growing businesses.": "ඔබේ ව්‍යාපාරයට ගැළපෙන CRM එකක්.",
  "Test mode · registration invoices are simulated · no card details or real charges.": "පරීක්ෂණ මාදිලිය · බිල්පත් අනුකරණ පමණයි · සැබෑ අයකිරීම් නැත.",
  "Payments are simulated. No card details are stored and no real charges are made.": "ගෙවීම් අනුකරණ පමණයි. කාඩ්පත් දත්ත ගබඩා කිරීම හෝ සැබෑ අයකිරීම් සිදු නොවේ.",
  "Registration fee: LKR 2,500 · Simulated invoice only. You will not be asked for card details.": "ලියාපදිංචි ගාස්තුව: රු. 2,500 · පරීක්ෂණ බිල්පතක් පමණයි. කාඩ්පත් තොරතුරු ඉල්ලන්නේ නැත.",
  "Main navigation": "ප්‍රධාන මෙනුව", "Loading your workspace…": "ඔබේ වැඩ අවකාශය පූරණය වෙමින්…",
  "Loading settings…": "සැකසුම් පූරණය වෙමින්…", "Loading conversation…": "කතාබහ පූරණය වෙමින්…",
  "Nothing here yet. Records created in your workspace will appear here.": "තවම වාර්තා නැත. ඔබ එකතු කරන වාර්තා මෙතැන පෙන්වයි.",
  "Previous": "පෙර", "Next": "ඊළඟ", "Retry": "නැවත උත්සාහ කරන්න", "Save": "සුරකින්න", "Cancel": "අවලංගු කරන්න",
  "Add customer": "පාරිභෝගිකයෙකු එක් කරන්න", "Add product": "භාණ්ඩයක් එක් කරන්න", "Create draft order": "ඇණවුම් කෙටුම්පතක් සාදන්න",
  "Customer name": "පාරිභෝගිකයාගේ නම", "Email (optional)": "ඊමේල් (අත්‍යවශ්‍ය නැත)", "Phone (optional)": "දුරකථනය (අත්‍යවශ්‍ය නැත)",
  "Preferred language": "කැමති භාෂාව", "English": "English", "Sinhala": "සිංහල", "Tamil": "தமிழ்",
  "Product name": "භාණ්ඩයේ නම", "Description (optional)": "විස්තරය (අත්‍යවශ්‍ය නැත)", "Price in LKR": "මිල (රුපියල්)",
  "SKU (optional)": "භාණ්ඩ කේතය (අත්‍යවශ්‍ය නැත)", "Availability": "තොග තත්ත්වය", "Customer": "පාරිභෝගිකයා",
  "Product": "භාණ්ඩය", "Quantity": "ප්‍රමාණය", "Name": "නම", "Phone": "දුරකථනය", "Language": "භාෂාව",
  "Actions": "ක්‍රියා", "Edit": "වෙනස් කරන්න", "SKU": "භාණ්ඩ කේතය", "Price": "මිල", "Channel": "මාධ්‍යය", "Status": "තත්ත්වය",
  "Messages": "පණිවිඩ", "Open": "විවෘත කරන්න", "Order": "ඇණවුම", "Amount": "මුදල", "Payment": "ගෙවීම", "Review": "සමාලෝචනය",
  "Invoice": "බිල්පත", "Type": "වර්ගය", "Billing invoices": "බිල්පත්", "Products": "භාණ්ඩ",
  "Submit for review": "ගෙවීම පරීක්ෂා කිරීමට යවන්න", "Approve": "අනුමත කරන්න", "Reject": "ප්‍රතික්ෂේප කරන්න",
  "Back to conversations": "කතාබස් වෙත ආපසු", "No messages have been recorded yet.": "තවම පණිවිඩ වාර්තා වී නැත.",
  "Reply text (saved but not sent)": "පිළිතුර (සුරකියි; යවන්නේ නැත)", "Save unsent reply": "නොයැවූ පිළිතුර සුරකින්න",
  "Account profile": "ගිණුම් තොරතුරු", "Change display name": "පෙන්වන නම වෙනස් කරන්න", "Full name": "සම්පූර්ණ නම", "Save name": "නම සුරකින්න",
  "Change password": "මුරපදය වෙනස් කරන්න", "Current password": "දැනට ඇති මුරපදය", "New password (min 12 characters)": "අලුත් මුරපදය (අවම අක්ෂර 12)",
  "Manage your account profile and workspace billing.": "ඔබේ ගිණුම් තොරතුරු සහ බිල්පත් කළමනාකරණය කරන්න.",
  "Billing quick-actions": "බිල්පත් ක්‍රියා", "Display name updated.": "නම යාවත්කාලීන කළා.",
  "Your session ended. Please sign in again.": "ඔබේ සැසිය අවසන් වුණා. නැවත ඇතුළු වන්න.",
  "Your role does not have permission to view this section.": "මෙම කොටස බැලීමට ඔබට අවසර නැත.",
  "We could not load this section. Check the connection and try again.": "මෙම කොටස පූරණය කළ නොහැකි වුණා. සම්බන්ධතාවය පරීක්ෂා කර නැවත උත්සාහ කරන්න.",
  "Could not load settings. Check the connection and try again.": "සැකසුම් පූරණය කළ නොහැකි වුණා. නැවත උත්සාහ කරන්න.",
  "Live records from your tenant. This page does not use sample business data.": "මෙහි පෙන්වන්නේ ඔබේ ව්‍යාපාරයේ සුරැකි වාර්තායි.",
};
export function t(text) { return language === "si" ? sinhala[text] ?? text : text; }
