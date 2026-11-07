const API_ROOT = "/api/v1";
let accessToken = null;
let refreshInFlight = null;
let sessionGeneration = 0;

export class ApiError extends Error {
  constructor(message, status, fieldErrors = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function clearSession() {
  accessToken = null;
  refreshInFlight = null;
  sessionGeneration += 1;
}

export async function request(path, { method = "GET", body, headers = {}, anonymous = false, skipRefresh = false } = {}) {
  if (typeof path !== "string" || !path.startsWith("/") || path.startsWith("//")) {
    throw new TypeError("API paths must be same-origin relative paths");
  }

  const send = () => {
    const requestHeaders = new Headers(headers);
    requestHeaders.set("Accept", "application/json");
    if (body !== undefined) requestHeaders.set("Content-Type", "application/json");
    if (accessToken && !anonymous) requestHeaders.set("Authorization", `Bearer ${accessToken}`);
    return fetch(`${API_ROOT}${path}`, {
      method,
      credentials: "same-origin",
      headers: requestHeaders,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  };

  let response = await send();
  if (response.status === 401 && accessToken && !anonymous && !skipRefresh && path !== "/auth/refresh") {
    await refreshSession();
    response = await send();
  }
  if (response.status === 401) clearSession();
  const payload = response.status === 204 ? null : await response.json().catch(() => null);
  if (!response.ok) {
    throw new ApiError(
      payload?.message || "The request could not be completed.",
      response.status,
      payload?.fieldErrors || {},
    );
  }
  return payload;
}

export async function refreshSession() {
  if (!accessToken) throw new ApiError("Unable to authenticate", 401);
  if (!refreshInFlight) {
    const generation = sessionGeneration;
    const refresh = request("/auth/refresh", { method: "POST", skipRefresh: true })
      .then((session) => {
        if (generation !== sessionGeneration) throw new ApiError("Session changed", 401);
        accessToken = session.accessToken;
        return session;
      })
      .finally(() => {
        if (refreshInFlight === refresh) refreshInFlight = null;
      });
    refreshInFlight = refresh;
  }
  return refreshInFlight;
}

export async function signIn(email, password) {
  clearSession();
  const session = await request("/auth/login", { method: "POST", body: { email, password }, anonymous: true });
  accessToken = session.accessToken;
  sessionGeneration += 1;
  return session;
}

export async function registerWorkspace(details) {
  return request("/tenants", { method: "POST", body: details, anonymous: true });
}

export async function signOut() {
  try {
    if (accessToken) await request("/auth/logout", { method: "POST" });
  } finally {
    clearSession();
  }
}
