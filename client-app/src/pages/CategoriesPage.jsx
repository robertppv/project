import { useEffect, useState } from "react";
import { FiPlus } from "react-icons/fi";
import { getCategories, getProperties } from "../api";
import Alert from "../components/Alert";
import CategoryDialog from "../components/CategoryDialog";

export default function CategoriesPage() {
  const [categories, setCategories] = useState([]);
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [query, setQuery] = useState("");
  const [msg, setMsg] = useState(null);
  // undefined = dialog closed, null = creating, object = editing that category
  const [dialog, setDialog] = useState(undefined);

  async function load() {
    try {
      const [cats, props] = await Promise.all([getCategories(), getProperties()]);
      setCategories(cats);
      setProperties(props);
    } catch (e) {
      setMsg({ type: "danger", text: "Failed to load categories: " + e.message });
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  const labelOf = (id) => properties.find((p) => p.id === id)?.label ?? `#${id}`;

  async function onDeleted(category) {
    setDialog(undefined);
    setMsg({ type: "success", text: `Category "${category.name}" deleted.` });
    await load();
  }

  async function onSaved(saved) {
    setDialog(undefined);
    setMsg({ type: "success", text: `Category "${saved.name}" saved.` });
    await load();
  }

  const q = query.trim().toLowerCase();
  const visible = categories.filter(
    (c) =>
      c.name.toLowerCase().includes(q) ||
      (c.description ?? "").toLowerCase().includes(q) ||
      (c.propertyIds ?? []).some((id) => labelOf(id).toLowerCase().includes(q))
  );

  return (
    <div style={{ maxWidth: 1000 }}>
      <div className="d-flex align-items-center mb-3">
        <h3 className="mb-0">Categories</h3>
        <button className="btn btn-primary ms-auto" onClick={() => setDialog(null)}>
          <FiPlus className="icon me-1" />New category
        </button>
      </div>

      <input
        className="form-control mb-3"
        style={{ maxWidth: 320 }}
        placeholder="Search categories or properties…"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />

      {msg && <Alert type={msg.type}>{msg.text}</Alert>}

      <div className="table-responsive">
        <table className="table table-hover align-middle bg-white">
          <thead>
            <tr>
              <th style={{ width: 70 }}>ID</th>
              <th>Name</th>
              <th>Description</th>
              <th>Properties</th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={4} className="text-muted">
                  Loading…
                </td>
              </tr>
            )}
            {!loading && visible.length === 0 && (
              <tr>
                <td colSpan={4} className="text-muted">
                  No categories found.
                </td>
              </tr>
            )}
            {visible.map((c) => (
              <tr key={c.id} className="clickable-row" onClick={() => setDialog(c)}>
                <td>{c.id}</td>
                <td className="fw-semibold">{c.name}</td>
                <td className="text-muted">{c.description}</td>
                <td>
                  {(c.propertyIds ?? []).length === 0 ? (
                    <span className="text-muted small">none</span>
                  ) : (
                    [...c.propertyIds]
                      .map((id) => ({ id, label: labelOf(id) }))
                      .sort((a, b) => a.label.localeCompare(b.label))
                      .map((p) => (
                        <span key={p.id} className="badge text-bg-light border me-1">
                          {p.label}
                        </span>
                      ))
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {dialog !== undefined && (
        <CategoryDialog
          key={dialog?.id ?? "new"}
          category={dialog}
          properties={properties}
          onClose={() => setDialog(undefined)}
          onSaved={onSaved}
          onDeleted={onDeleted}
        />
      )}
    </div>
  );
}
