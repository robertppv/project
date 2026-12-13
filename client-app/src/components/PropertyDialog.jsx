import { useEffect, useState } from "react";
import { createProperty, updateProperty } from "../api";
import Alert from "./Alert";

const TYPES = [
  { value: "TEXT", label: "Text" },
  { value: "NUMBER", label: "Number" },
  { value: "LIST", label: "List (choose one option)" },
];

/**
 * Modal dialog to create or edit a property. `property` is null when creating.
 * The type is chosen at creation and cannot be changed afterwards.
 */
export default function PropertyDialog({ property, onClose, onSaved }) {
  const isNew = !property;
  const [label, setLabel] = useState(property?.label ?? "");
  const [type, setType] = useState(property?.type ?? "TEXT");
  const [optionsText, setOptionsText] = useState((property?.options ?? []).join("\n"));
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const onKey = (e) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  async function onSubmit(e) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    const body = {
      label: label.trim(),
      type,
      options: type === "LIST" ? optionsText.split("\n").map((o) => o.trim()).filter(Boolean) : [],
    };
    try {
      const saved = isNew ? await createProperty(body) : await updateProperty(property.id, body);
      onSaved(saved);
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <div className="modal d-block" tabIndex="-1" style={{ background: "rgba(0,0,0,0.5)" }} onClick={onClose}>
      <div className="modal-dialog" onClick={(e) => e.stopPropagation()}>
        <form className="modal-content" onSubmit={onSubmit}>
          <div className="modal-header">
            <h5 className="modal-title">{isNew ? "New property" : `Edit property #${property.id}`}</h5>
            <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />
          </div>

          <div className="modal-body">
            <label className="form-label">Label</label>
            <input
              className="form-control mb-3"
              value={label}
              onChange={(e) => setLabel(e.target.value)}
              maxLength={100}
              placeholder="e.g. Color"
              autoFocus
              required
            />

            <label className="form-label">Type</label>
            <select
              className="form-select mb-1"
              value={type}
              onChange={(e) => setType(e.target.value)}
              disabled={!isNew}
            >
              {TYPES.map((t) => (
                <option key={t.value} value={t.value}>
                  {t.label}
                </option>
              ))}
            </select>
            {!isNew && <div className="form-text mb-3">The type cannot be changed after creation.</div>}

            {type === "LIST" && (
              <>
                <label className="form-label mt-2">Options (one per line)</label>
                <textarea
                  className="form-control"
                  rows={5}
                  value={optionsText}
                  onChange={(e) => setOptionsText(e.target.value)}
                  placeholder={"Red\nGreen\nBlue"}
                />
                <div className="form-text">An option that products already use cannot be removed.</div>
              </>
            )}

            {error && (
              <div className="mt-3">
                <Alert type="danger">{error}</Alert>
              </div>
            )}
          </div>

          <div className="modal-footer">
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
