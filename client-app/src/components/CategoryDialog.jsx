import { useEffect, useState } from "react";
import { createCategory, deleteCategory, updateCategory } from "../api";
import Alert from "./Alert";

/**
 * Modal dialog to create or edit a category: name, description and which properties it has.
 * `category` is null when creating. Uses Bootstrap's modal styles without its JavaScript.
 */
export default function CategoryDialog({ category, properties, onClose, onSaved, onDeleted }) {
  const isNew = !category;
  const [name, setName] = useState(category?.name ?? "");
  const [description, setDescription] = useState(category?.description ?? "");
  const [selected, setSelected] = useState(() => new Set(category?.propertyIds ?? []));
  const [query, setQuery] = useState("");
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  // Escape closes the dialog.
  useEffect(() => {
    const onKey = (e) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  function toggle(id) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  async function onSubmit(e) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    const body = { name: name.trim(), description, propertyIds: [...selected] };
    try {
      const saved = isNew ? await createCategory(body) : await updateCategory(category.id, body);
      onSaved(saved);
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  async function onDelete() {
    if (!window.confirm(`Delete the category "${category.name}"?`)) return;
    setSaving(true);
    setError(null);
    try {
      await deleteCategory(category.id);
      onDeleted(category);
    } catch (err) {
      // e.g. the category is still used by products
      setError(err.message);
      setSaving(false);
    }
  }

  const q = query.trim().toLowerCase();
  const visible = properties.filter((p) => p.label.toLowerCase().includes(q));

  return (
    <div className="modal d-block" tabIndex="-1" style={{ background: "rgba(0,0,0,0.5)" }} onClick={onClose}>
      <div className="modal-dialog modal-dialog-scrollable" onClick={(e) => e.stopPropagation()}>
        <form className="modal-content" onSubmit={onSubmit}>
          <div className="modal-header">
            <h5 className="modal-title">{isNew ? "New category" : `Edit category #${category.id}`}</h5>
            <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />
          </div>

          <div className="modal-body">
            <label className="form-label">Name</label>
            <input
              className="form-control mb-3"
              value={name}
              onChange={(e) => setName(e.target.value)}
              maxLength={255}
              autoFocus
              required
            />

            <label className="form-label">Description</label>
            <textarea
              className="form-control mb-3"
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              maxLength={1000}
            />

            <div className="d-flex align-items-center mb-2">
              <label className="form-label mb-0">Properties</label>
              <span className="badge text-bg-secondary ms-2">{selected.size} selected</span>
            </div>
            <input
              className="form-control form-control-sm mb-2"
              placeholder="Search properties…"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
            <div className="border rounded" style={{ maxHeight: 220, overflowY: "auto" }}>
              {properties.length === 0 && (
                <div className="p-2 text-muted small">No properties exist yet. Create some in the Properties tab.</div>
              )}
              {properties.length > 0 && visible.length === 0 && <div className="p-2 text-muted small">No match.</div>}
              {visible.map((p) => (
                <label key={p.id} className="d-flex align-items-center gap-2 px-2 py-1 border-bottom mb-0">
                  <input
                    type="checkbox"
                    className="form-check-input mt-0"
                    checked={selected.has(p.id)}
                    onChange={() => toggle(p.id)}
                  />
                  {p.label}
                </label>
              ))}
            </div>

            {error && (
              <div className="mt-3">
                <Alert type="danger">{error}</Alert>
              </div>
            )}
          </div>

          <div className="modal-footer">
            {!isNew && (
              <button type="button" className="btn btn-outline-danger me-auto" onClick={onDelete} disabled={saving}>
                Delete
              </button>
            )}
            <button type="button" className="btn btn-outline-secondary" onClick={onClose}>
              Cancel
            </button>
            <button className="btn btn-primary" disabled={saving}>
              {saving ? "Saving…" : "Save"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
