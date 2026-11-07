import assert from "node:assert/strict";
import test from "node:test";
import { ApiError, clearSession, registerWorkspace, request, signIn, signOut } from "./api.mjs";

const originalFetch = globalThis.fetch;

test.beforeEach(() => clearSession());
test.after(() => { globalThis.fetch = originalFetch; });

test("sign in sends credentials only to the same-origin auth endpoint", async () => {
  let captured;
  globalThis.fetch = async (url, options) => {
    captured = { url, options };
    return Response.json({ accessToken: "ephemeral-token", email: "owner@example.test", role: "TENANT_OWNER" });
  };
  const session = await signIn("owner@example.test", "correct-horse-battery");
  assert.equal(session.email, "owner@example.test");
  assert.equal(captured.url, "/api/v1/auth/login");
  assert.equal(captured.options.credentials, "same-origin");
  assert.equal(captured.options.headers.get("Authorization"), null);
  assert.deepEqual(JSON.parse(captured.options.body), {
    email: "owner@example.test",
    password: "correct-horse-battery",
  });
});

test("authenticated API calls attach the in-memory bearer token", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "session-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  let authorization;
  globalThis.fetch = async (_url, options) => {
    authorization = options.headers.get("Authorization");
    return Response.json({ content: [] });
  };
  await request("/customers/page?page=0&size=50");
  assert.equal(authorization, "Bearer session-token");
});

test("API refuses absolute paths so bearer credentials cannot be sent to another host", async () => {
  await assert.rejects(request("https://attacker.invalid/collect"), TypeError);
  await assert.rejects(request("//attacker.invalid/collect"), TypeError);
});

test("an expired session clears the in-memory token", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "session-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  globalThis.fetch = async () => Response.json({ message: "Unable to authenticate" }, { status: 401 });
  await assert.rejects(request("/customers"), (error) => error instanceof ApiError && error.status === 401);
  globalThis.fetch = async (_url, options) => {
    assert.equal(options.headers.get("Authorization"), null);
    return Response.json([]);
  };
  await request("/customers");
});

test("a protected request rotates an expired token once and retries", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "old-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  const seen = [];
  globalThis.fetch = async (url, options) => {
    seen.push([url, options.headers.get("Authorization")]);
    if (url.endsWith("/auth/refresh")) return Response.json({ accessToken: "new-token" });
    if (options.headers.get("Authorization") === "Bearer old-token") {
      return Response.json({ message: "Unable to authenticate" }, { status: 401 });
    }
    return Response.json({ content: [] });
  };

  await request("/customers/page?page=0&size=50");

  assert.deepEqual(seen, [
    ["/api/v1/customers/page?page=0&size=50", "Bearer old-token"],
    ["/api/v1/auth/refresh", "Bearer old-token"],
    ["/api/v1/customers/page?page=0&size=50", "Bearer new-token"],
  ]);
});

test("simultaneous expired requests share one refresh call", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "old-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  let refreshCount = 0;
  globalThis.fetch = async (url, options) => {
    if (url.endsWith("/auth/refresh")) {
      refreshCount += 1;
      await new Promise((resolve) => setTimeout(resolve, 10));
      return Response.json({ accessToken: "new-token" });
    }
    if (options.headers.get("Authorization") === "Bearer old-token") {
      return Response.json({ message: "Unable to authenticate" }, { status: 401 });
    }
    return Response.json({ content: [] });
  };

  await Promise.all([request("/customers"), request("/orders")]);

  assert.equal(refreshCount, 1);
});

test("a refresh completing after sign out cannot restore the old session", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "old-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  let releaseRefresh;
  let refreshStarted;
  const started = new Promise((resolve) => { refreshStarted = resolve; });
  const pendingRefresh = new Promise((resolve) => { releaseRefresh = resolve; });
  globalThis.fetch = async (url) => {
    if (url.endsWith("/auth/refresh")) {
      refreshStarted();
      return pendingRefresh;
    }
    if (url.endsWith("/auth/logout")) return new Response(null, { status: 204 });
    return Response.json({ message: "Unable to authenticate" }, { status: 401 });
  };

  const staleRequest = request("/customers");
  await started;
  await signOut();
  releaseRefresh(Response.json({ accessToken: "resurrected-token" }));
  await assert.rejects(staleRequest, /Session changed/);

  globalThis.fetch = async (_url, options) => {
    assert.equal(options.headers.get("Authorization"), null);
    return Response.json([]);
  };
  await request("/customers");
});

test("workspace registration does not attach a prior session token", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "session-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  let captured;
  globalThis.fetch = async (_url, options) => {
    captured = options;
    return Response.json({ paymentMode: "mock" }, { status: 201 });
  };
  await registerWorkspace({ businessName: "Test store", currency: "LKR" });
  assert.equal(captured.headers.get("Authorization"), null);
});

test("sign out clears the local session even if the server is offline", async () => {
  globalThis.fetch = async () => Response.json({ accessToken: "session-token" });
  await signIn("owner@example.test", "correct-horse-battery");
  globalThis.fetch = async () => { throw new Error("offline"); };
  await assert.rejects(signOut(), /offline/);
  globalThis.fetch = async (_url, options) => {
    assert.equal(options.headers.get("Authorization"), null);
    return Response.json([]);
  };
  await request("/customers");
});
