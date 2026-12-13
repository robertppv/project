import { useEffect, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { FiArrowLeft, FiCamera, FiCheck, FiEdit2, FiLoader, FiRotateCcw, FiSave, FiX } from "react-icons/fi";
import {
  changeProductImage,
  getCategories,
  getProduct,
  getProductPropertyValues,
  getProperties,
  updateProduct,
  imageUrl,
} from "../api";
import Alert from "../components/Alert";

/**
 * Product editor. Two columns: the left third holds the picture, the name (edited with the pencil icon),
 * the category, price, stock and description; the right two thirds hold the properties of the chosen category.
 * Everything except the picture is saved together with the Save button. Save and Discard sit in the top row next
 * to "Back to catalog" and only appear once something differs from what is stored. Neither leaves the page:
 * Save stores the changes, Discard puts the stored values back.
 */
export default function ProductEdit() {
  const { id } = useParams();

  const [form, setForm] = useState(null);
  const [initial, setInitial] = useState(null); // what is stored: { form, values }, to detect changes
  const [categories, setCategories] = useState([]);
  const [properties, setProperties] = useState([]);
  const [values, setValues] = useState({}); // propertyId -> value (string)
  const [loadError, setLoadError] = useState(null);
  const [msg, setMsg] = useState(null); // errors and warnings, shown under the toolbar
  const [flash, setFlash] = useState(null); // short green confirmation shown in the toolbar
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [editingName, setEditingName] = useState(false);
  const [nameDraft, setNameDraft] = useState("");
  const fileRef = useRef(null);

  useEffect(() => {
    setForm(null);
    setInitial(null);
    setLoadError(null);
    setEditingName(false);
    Promise.all([getProduct(id), getCategories(), getProperties(), getProductPropertyValues(id)])
      .then(([p, cats, props, stored]) => {
        setCategories(cats);
        setProperties(props);
        const storedValues = Object.fromEntries(stored.map((v) => [v.propertyId, v.value]));
        const loaded = {
          name: p.name ?? "",
          description: p.description ?? "",
          price: p.price ?? 0,
          stockQuantity: p.stockQuantity ?? 0,
          categoryId: p.categoryId ?? "",
          imageUrl: p.imageUrl ?? "",
        };
        setValues(storedValues);
        setForm(loaded);
        setInitial({ form: loaded, values: storedValues });
      })
      .catch((e) => setLoadError(`Product ${id} could not be loaded (${e.message}).`));
  }, [id]);

  function set(field, value) {
    setForm((f) => ({ ...f, [field]: value }));
  }

  // ---- name (pencil icon) ----
  function startEditName() {
    setNameDraft(form.name);
    setEditingName(true);
  }

  function applyName() {
    if (!nameDraft.trim()) return; // the name is required
    set("name", nameDraft.trim());
    setEditingName(false);
  }

  function onNameKey(e) {
    if (e.key === "Enter") {
      e.preventDefault(); // do not submit the whole form
      applyName();
    } else if (e.key === "Escape") {
      setEditingName(false);
    }
  }

  /** The picture is saved on the server as soon as a file is chosen (independent of the Save button). */
  async function onImageChosen(e) {
    const file = e.target.files?.[0];
    e.target.value = ""; // allow choosing the same file again later
    if (!file) return;
    setUploading(true);
    setMsg(null);
    try {
      const updated = await changeProductImage(id, file);
      set("imageUrl", updated.imageUrl ?? "");
      // The picture is already stored, so it is not a pending change.
      setInitial((i) => ({ ...i, form: { ...i.form, imageUrl: updated.imageUrl ?? "" } }));
      setFlash("Image updated");
    } catch (err) {
      setMsg({ type: "danger", text: "Image upload failed: " + err.message });
    } finally {
      setUploading(false);
    }
  }

  /** Throws the unsaved edits away: the form goes back to what is stored. The page stays open. */
  function onDiscard() {
    setForm(initial.form);
    setValues(initial.values);
    setEditingName(false);
    setMsg(null);
  }

  async function onSave(e) {
    e?.preventDefault();
    if (!dirty || saving) return;
    if (editingName) {
      setMsg({ type: "warning", text: "Confirm or cancel the name change first (check or X icon)." });
      return;
    }
    if (!form.name.trim()) {
      setMsg({ type: "warning", text: "Name is required." });
      return;
    }
    setSaving(true);
    setMsg(null);
    try {
      await updateProduct(id, {
        name: form.name.trim(),
        description: form.description,
        price: Number(form.price),
        stockQuantity: parseInt(form.stockQuantity, 10) || 0,
        categoryId: form.categoryId === "" ? null : Number(form.categoryId),
        imageUrl: form.imageUrl || null,
        // Only the properties of the selected category are sent; saved together with the product.
        propertyValues: Object.fromEntries(shownProperties.map((p) => [p.id, values[p.id] ?? ""])),
      });
      // What is stored now: the form as saved, plus the values of the properties that were sent.
      const savedValues = { ...initial.values };
      shownProperties.forEach((p) => {
        savedValues[p.id] = values[p.id] ?? "";
      });
      setInitial({ form: { ...form, name: form.name.trim() }, values: savedValues });
      setFlash("Saved");
    } catch (err) {
      setMsg({ type: "danger", text: "Save failed: " + err.message });
    } finally {
      setSaving(false);
    }
  }

  const img = form ? imageUrl(form.imageUrl) : null;

  // Properties of the category currently selected in the form (it may differ from the saved one).
  const selectedCategory = form ? categories.find((c) => String(c.id) === String(form.categoryId)) : null;
  const shownProperties = (selectedCategory?.propertyIds ?? [])
    .map((pid) => properties.find((p) => p.id === pid))
    .filter(Boolean)
    .sort((a, b) => a.label.localeCompare(b.label));

  // Something differs from what is stored: a field, or a value of a property that is currently shown.
  const dirty =
    !!form &&
    !!initial &&
    (["name", "description", "price", "stockQuantity", "categoryId", "imageUrl"].some(
      (k) => String(form[k] ?? "") !== String(initial.form[k] ?? "")
    ) ||
      shownProperties.some((p) => (values[p.id] ?? "") !== (initial.values[p.id] ?? "")));

  // The green confirmation fades out by itself, and goes away as soon as the form is edited again.
  useEffect(() => {
    if (!flash) return undefined;
    const timer = setTimeout(() => setFlash(null), 3000);
    return () => clearTimeout(timer);
  }, [flash]);

  useEffect(() => {
    if (dirty) setFlash(null);
  }, [dirty]);

  function setValue(propertyId, value) {
    setValues((prev) => ({ ...prev, [propertyId]: value }));
  }

  function renderInput(p) {
    const value = values[p.id] ?? "";
    if (p.type === "LIST") {
      return (
        <select className="form-select" value={value} onChange={(e) => setValue(p.id, e.target.value)}>
          <option value="">—</option>
          {/* keep a stored value visible even if it is no longer an option */}
          {value && !p.options.includes(value) && <option value={value}>{value}</option>}
          {p.options.map((o) => (
            <option key={o} value={o}>
              {o}
            </option>
          ))}
        </select>
      );
    }
    return (
      <input
        className="form-control"
        type={p.type === "NUMBER" ? "number" : "text"}
        step={p.type === "NUMBER" ? "any" : undefined}
        maxLength={p.type === "TEXT" ? 500 : undefined}
        value={value}
        onChange={(e) => setValue(p.id, e.target.value)}
      />
    );
  }

  return (
    <div style={{ maxWidth: 1200 }}>
      <div className="edit-toolbar d-flex align-items-center gap-2 mb-3">
        <Link to="/" className="btn btn-sm btn-outline-secondary">
          <FiArrowLeft className="icon me-1" />
          Back to catalog
        </Link>
        {/* Save / Discard while there are changes; the green confirmation appears in the same spot. */}
        <div className="ms-auto d-flex align-items-center gap-2">
          {flash && (
            <span className="text-success fw-semibold d-flex align-items-center gap-1" role="status">
              <FiCheck />
              {flash}
            </span>
          )}
          {dirty && (
            <>
              <button type="button" className="btn btn-sm btn-outline-secondary" onClick={onDiscard} disabled={saving}>
                <FiRotateCcw className="icon me-1" />
                Discard
              </button>
              <button type="button" className="btn btn-sm btn-primary" onClick={onSave} disabled={saving}>
                <FiSave className="icon me-1" />
                {saving ? "Saving…" : "Save"}
              </button>
            </>
          )}
        </div>
      </div>

      {msg && <Alert type={msg.type}>{msg.text}</Alert>}
      {loadError && <Alert type="danger">{loadError}</Alert>}
      {!form && !loadError && <p className="text-muted">Loading…</p>}

      {form && (
        <form onSubmit={onSave}>
          <div className="row g-4">
            {/* ---------- left column: 1/3 ---------- */}
            <div className="col-md-4">
              <div className="card bg-white">
                <div className="card-body">
                  <div className="position-relative">
                    <div className="product-card-img rounded">
                      {img ? (
                        <img
                          key={img}
                          src={img}
                          alt={form.name}
                          onError={(e) => (e.currentTarget.style.visibility = "hidden")}
                        />
                      ) : (
                        <span className="text-muted small">No image</span>
                      )}
                    </div>
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/gif,image/webp"
                      ref={fileRef}
                      onChange={onImageChosen}
                      hidden
                    />
                    <button
                      type="button"
                      className="change-image-btn"
                      title="Change image"
                      aria-label="Change image"
                      onClick={() => fileRef.current?.click()}
                      disabled={uploading}
                    >
                      {uploading ? <FiLoader className="spin" /> : <FiCamera />}
                    </button>
                  </div>

                  {/* name with its edit icon */}
                  <div className="d-flex align-items-center gap-2 mt-3">
                    {editingName ? (
                      <>
                        <input
                          className="form-control"
                          value={nameDraft}
                          onChange={(e) => setNameDraft(e.target.value)}
                          onKeyDown={onNameKey}
                          aria-label="Product name"
                          autoFocus
                        />
                        <button
                          type="button"
                          className="btn btn-success btn-sm"
                          title="Apply"
                          aria-label="Apply name"
                          onClick={applyName}
                          disabled={!nameDraft.trim()}
                        >
                          <FiCheck />
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline-secondary btn-sm"
                          title="Cancel"
                          aria-label="Cancel name change"
                          onClick={() => setEditingName(false)}
                        >
                          <FiX />
                        </button>
                      </>
                    ) : (
                      <>
                        <h4 className="mb-0 flex-grow-1 text-break">{form.name}</h4>
                        <button
                          type="button"
                          className="icon-btn"
                          title="Edit name"
                          aria-label="Edit name"
                          onClick={startEditName}
                        >
                          <FiEdit2 />
                        </button>
                      </>
                    )}
                  </div>

                  <label className="form-label mt-3">Category</label>
                  <select
                    className="form-select"
                    value={form.categoryId}
                    onChange={(e) => set("categoryId", e.target.value)}
                  >
                    <option value="">— none —</option>
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>

                  <div className="row g-3 mt-0">
                    <div className="col-6">
                      <label className="form-label">Price</label>
                      <input
                        type="number"
                        min="0"
                        step="0.01"
                        className="form-control"
                        value={form.price}
                        onChange={(e) => set("price", e.target.value)}
                        required
                      />
                    </div>
                    <div className="col-6">
                      <label className="form-label">Stock</label>
                      <input
                        type="number"
                        min="0"
                        step="1"
                        className="form-control"
                        value={form.stockQuantity}
                        onChange={(e) => set("stockQuantity", e.target.value)}
                        required
                      />
                    </div>
                  </div>

                  <label className="form-label mt-3">Description</label>
                  <textarea
                    className="form-control"
                    rows={4}
                    value={form.description}
                    onChange={(e) => set("description", e.target.value)}
                  />
                </div>
              </div>
            </div>

            {/* ---------- right column: 2/3 ---------- */}
            <div className="col-md-8">
              <div className="card bg-white h-100">
                <div className="card-body">
                  <h5 className="mb-3">Properties</h5>
                  {!selectedCategory && (
                    <p className="text-muted mb-0">Select a category to fill in its properties.</p>
                  )}
                  {selectedCategory && shownProperties.length === 0 && (
                    <p className="text-muted mb-0">
                      The category "{selectedCategory.name}" has no properties. They are configured in
                      Settings → Categories.
                    </p>
                  )}
                  <div className="row g-3">
                    {shownProperties.map((p) => (
                      <div className="col-sm-6" key={p.id}>
                        <label className="form-label">
                          {p.label}
                          {p.type === "NUMBER" && <span className="text-muted small"> (number)</span>}
                        </label>
                        {renderInput(p)}
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          </div>

        </form>
      )}
    </div>
  );
}
