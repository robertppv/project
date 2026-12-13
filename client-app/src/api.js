// Centralized API layer. Reads backend URLs from the runtime config (window.APP_CONFIG),
// falling back to localhost defaults when running under `npm run dev`.
const cfg = window.APP_CONFIG || {};
export const WRITE = cfg.WRITE_SERVICE_URL || "http://localhost:8081";
export const READ = cfg.READ_SERVICE_URL || "http://localhost:8082";

// ---------- auth state (kept in sync by AuthContext) ----------
let authToken = null;
let onUnauthorized = () => {};

export function configureAuth(token, unauthorizedHandler) {
  authToken = token;
  onUnauthorized = unauthorizedHandler || (() => {});
}

/** fetch() with the Authorization header. A 401 means the session expired: log out. */
async function request(url, options = {}) {
  const headers = { ...(options.headers || {}) };
  if (authToken) headers.Authorization = `Bearer ${authToken}`;
  const res = await fetch(url, { ...options, headers });
  if (res.status === 401) onUnauthorized();
  return res;
}

/** Turns a failed response into an Error carrying the server's message when there is one. */
async function failure(res) {
  let message = `HTTP ${res.status}`;
  try {
    const body = await res.json();
    if (body?.message) message = body.message;
  } catch {
    // no JSON body
  }
  return new Error(message);
}

async function asJson(res) {
  if (!res.ok) throw await failure(res);
  return res.json();
}

async function asEmpty(res) {
  if (!res.ok) throw await failure(res);
}

function jsonRequest(method, url, body) {
  return request(url, {
    method,
    headers: { "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

/** Build a full write-service URL for a (possibly relative) image content path. */
export function imageUrl(path) {
  if (!path) return null;
  if (path.startsWith("http")) return path;
  // Older products stored the former internal path; image bytes are now served from /api/images.
  const publicPath = path.replace("/api/internal/images/", "/api/images/");
  return `${WRITE}${publicPath}`;
}

// ---------- login ----------
export async function login(username, password) {
  const res = await fetch(`${WRITE}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  if (res.status === 401) throw new Error("Invalid username or password.");
  if (!res.ok) throw new Error(`Login failed (HTTP ${res.status}).`);
  return res.json();
}

// ---------- accounts (platform admin) ----------
export const getAccounts = () => request(`${WRITE}/api/admin/users`).then(asJson);

// ---------- organizations ----------
export const getOrganizations = () => request(`${WRITE}/api/organizations`).then(asJson);

export const createOrganization = (name) =>
  jsonRequest("POST", `${WRITE}/api/organizations`, { name }).then(asJson);

export const renameOrganization = (id, name) =>
  jsonRequest("PUT", `${WRITE}/api/organizations/${id}`, { name }).then(asJson);

export const deleteOrganization = (id) =>
  request(`${WRITE}/api/organizations/${id}`, { method: "DELETE" }).then(asEmpty);

export const getMembers = (orgId) =>
  request(`${WRITE}/api/organizations/${orgId}/members`).then(asJson);

export const addMember = (orgId, member) =>
  jsonRequest("POST", `${WRITE}/api/organizations/${orgId}/members`, member).then(asJson);

export const updateMemberRole = (orgId, userId, role) =>
  jsonRequest("PUT", `${WRITE}/api/organizations/${orgId}/members/${userId}/role`, { role }).then(asJson);

export const removeMember = (orgId, userId) =>
  request(`${WRITE}/api/organizations/${orgId}/members/${userId}`, { method: "DELETE" }).then(asEmpty);

// ---------- categories ----------
export const getCategories = () => request(`${WRITE}/api/categories`).then(asJson);

export const createCategory = (category) =>
  jsonRequest("POST", `${WRITE}/api/categories`, category).then(asJson);

export const updateCategory = (id, category) =>
  jsonRequest("PUT", `${WRITE}/api/categories/${id}`, category).then(asJson);

// ---------- properties (assignable to categories) ----------
export const getProperties = () => request(`${WRITE}/api/properties`).then(asJson);

export const createProperty = (property) => jsonRequest("POST", `${WRITE}/api/properties`, property).then(asJson);

export const updateProperty = (id, property) =>
  jsonRequest("PUT", `${WRITE}/api/properties/${id}`, property).then(asJson);

export const deleteProperty = (id) => request(`${WRITE}/api/properties/${id}`, { method: "DELETE" }).then(asEmpty);

export const deleteCategory = (id) => request(`${WRITE}/api/categories/${id}`, { method: "DELETE" }).then(asEmpty);

/** Stored values of a product's properties: [{ propertyId, value }]. */
export const getProductPropertyValues = (id) =>
  request(`${WRITE}/api/products/${encodeURIComponent(id)}/property-values`).then(asJson);

// ---------- single product (write side) ----------
export const getProduct = (id) => request(`${WRITE}/api/products/${encodeURIComponent(id)}`).then(asJson);

export const deleteProduct = (id) =>
  request(`${WRITE}/api/products/${encodeURIComponent(id)}`, { method: "DELETE" }).then(asEmpty);

export function changeProductImage(id, file) {
  const fd = new FormData();
  fd.append("file", file);
  return request(`${WRITE}/api/products/${encodeURIComponent(id)}/image`, { method: "PUT", body: fd }).then(asJson);
}

export const updateProduct = (id, product) =>
  jsonRequest("PUT", `${WRITE}/api/products/${encodeURIComponent(id)}`, product).then(asJson);

// ---------- catalog (read side) ----------
function catalogQuery(name, ids) {
  const params = new URLSearchParams();
  if (name) params.set("name", name);
  if (ids?.length) params.set("ids", ids.join(","));
  const qs = params.toString();
  return qs ? `?${qs}` : "";
}

export const getCatalog = (name) => request(`${READ}/api/catalog${catalogQuery(name)}`).then(asJson);

/** Downloads the .xlsx. A plain navigation cannot send the Authorization header, so use fetch + blob. */
export async function downloadCatalog(name, ids) {
  const res = await request(`${READ}/api/catalog/export${catalogQuery(name, ids)}`);
  if (!res.ok) throw await failure(res);
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = "catalog.xlsx";
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

// ---------- excel import (write side) ----------
export function importExcel(file) {
  const fd = new FormData();
  fd.append("file", file);
  return request(`${WRITE}/api/products/import`, { method: "POST", body: fd }).then(asJson);
}

// ---------- image upload ----------
export function uploadImages(files) {
  const fd = new FormData();
  for (const f of files) fd.append("files", f);
  return request(`${WRITE}/api/images/upload`, { method: "POST", body: fd }).then(asJson);
}

// ---------- drafts ----------
export const getPendingDrafts = () => request(`${WRITE}/api/drafts?pendingOnly=true`).then(asJson);
export const approveDraft = (id) => request(`${WRITE}/api/drafts/${id}/approve`, { method: "POST" }).then(asJson);
export const rejectDraft = (id) => request(`${WRITE}/api/drafts/${id}/reject`, { method: "POST" }).then(asJson);
