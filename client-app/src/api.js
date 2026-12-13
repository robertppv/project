// Centralized API layer. Reads backend URLs from the runtime config (window.APP_CONFIG),
// falling back to localhost defaults when running under `npm run dev`.
const cfg = window.APP_CONFIG || {};
export const WRITE = cfg.WRITE_SERVICE_URL || "http://localhost:8081";
export const READ = cfg.READ_SERVICE_URL || "http://localhost:8082";

async function asJson(res) {
  if (!res.ok) {
    throw new Error(`HTTP ${res.status}`);
  }
  return res.json();
}

/** Build a full write-service URL for a (possibly relative) image content path. */
export function imageUrl(path) {
  if (!path) return null;
  return path.startsWith("http") ? path : `${WRITE}${path}`;
}

// ---------- categories ----------
export function getCategories() {
  return fetch(`${WRITE}/api/categories`).then(asJson);
}

// ---------- catalog (read side) ----------
export function getCatalog(name) {
  const qs = name ? `?name=${encodeURIComponent(name)}` : "";
  return fetch(`${READ}/api/catalog${qs}`).then(asJson);
}

export function exportCatalogUrl(name) {
  const qs = name ? `?name=${encodeURIComponent(name)}` : "";
  return `${READ}/api/catalog/export${qs}`;
}

// ---------- excel import (write side) ----------
export function importExcel(file) {
  const fd = new FormData();
  fd.append("file", file);
  return fetch(`${WRITE}/api/products/import`, { method: "POST", body: fd }).then(asJson);
}

// ---------- image upload ----------
export function uploadImages(files) {
  const fd = new FormData();
  for (const f of files) fd.append("files", f);
  return fetch(`${WRITE}/api/images/upload`, { method: "POST", body: fd }).then(asJson);
}

// ---------- drafts ----------
export function getPendingDrafts() {
  return fetch(`${WRITE}/api/drafts?pendingOnly=true`).then(asJson);
}

export function approveDraft(id) {
  return fetch(`${WRITE}/api/drafts/${id}/approve`, { method: "POST" }).then(asJson);
}

export function rejectDraft(id) {
  return fetch(`${WRITE}/api/drafts/${id}/reject`, { method: "POST" }).then(asJson);
}
