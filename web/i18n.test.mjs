import assert from "node:assert/strict";
import test from "node:test";
import { copy, getLanguage, hasLanguagePreference, setLanguage, t } from "./i18n.mjs";

test("English and Sinhala preferences switch UI copy without rewriting business data", () => {
  setLanguage("si");
  assert.equal(getLanguage(), "si"); assert.ok(hasLanguagePreference());
  assert.equal(t("Orders"), "ඇණවුම්"); assert.equal(copy("Save", "සුරකින්න"), "සුරකින්න");
  assert.equal(t("A customer's own product description"), "A customer's own product description");
  setLanguage("en"); assert.equal(t("Orders"), "Orders");
  assert.throws(() => setLanguage("unsupported"));
  assert.equal(getLanguage(), "en");
});
