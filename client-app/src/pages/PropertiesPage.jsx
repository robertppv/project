import { useEffect, useState } from "react";
import { FiPlus } from "react-icons/fi";
import { deleteProperty, getProperties } from "../api";
import Alert from "../components/Alert";
import PropertyDialog from "../components/PropertyDialog";

const TYPE_LABEL = { TEXT: "Text", NUMBER: "Number", LIST: "List" };

export default function PropertiesPage() {
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [query, setQuery] = useState("");
  const [msg, setMsg] = useState(null);
  // undefined = dialog closed, null = creating, object = editing that property
  const [dialog, setDialog] = useState(undefined);

  async function load() {
    try {
      setProperties(await getProperties());
    } catch (e) {
      setMsg({ type: "danger", text: "Failed to load properties: " + e.message });
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function onSaved(saved) {
    setDialog(undefined);
    setMsg({ type: "success", text: `Property "${saved.label}" saved.` });
    await load();
  }

  async function onDelete(p) {
    const plural = (n, one, many) => `${n} ${n === 1 ? one : many}`;
    const text =
      `Delete "${p.label}"?\n\nIt will be removed from ${plural(p.categoryCount, "category", "categories")} ` +
      `and ${plural(p.valueCount, "product value", "product values")} will be deleted. This cannot be undone.`;
    if (!window.confirm(text)) return;
    setMsg(null);
    try {
      await deleteProperty(p.id);
      setMsg({ type: "success", text: `Property "${p.label}" deleted.` });
      await load();
    } catch (err) {
      setMsg({ type: "danger", text: err.message });
    }
  }

  const q = query.trim().toLowerCase();
  const visible = properties.filter(
    (p) => p.label.toLowerCase().includes(q) || p.options.some((o) => o.toLowerCase().includes(q))
  );

  return (
    <div style={{ maxWidth: 1000 }}>
      <div className="d-flex align-items-center mb-3">
        <h3 className="mb-0">Properties</h3>
        <button className="btn btn-primary ms-auto" onClick={() => setDialog(null)}>
          <FiPlus className="icon me-1" />New property
        </button>
      </div>

      <input
        className="form-control mb-3"
        style={{ maxWidth: 320 }}
        placeholder="Search properties…"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />

      {msg && <Alert type={msg.type}>{msg.text}</Alert>}

      <div className="table-responsive">
        <table className="table table-striped align-middle bg-white">
          <thead>
            <tr>
              <th style={{ width: 70 }}>ID</th>
              <th>Label</th>
              <th style={{ width: 100 }}>Type</th>
              <th>Options</th>
              <th style={{ width: 130 }}>Categories</th>
              <th style={{ width: 130 }}>Product values</th>
              <th style={{ width: 160 }}></th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={7} className="text-muted">
                  Loading…
                </td>
              </tr>
            )}
            {!loading && visible.length === 0 && (
              <tr>
                <td colSpan={7} className="text-muted">
                  {properties.length === 0 ? "No properties yet. Create the first one." : "No match."}
                </td>
              </tr>
            )}
            {visible.map((p) => (
              <tr key={p.id}>
                <td>{p.id}</td>
                <td className="fw-semibold">{p.label}</td>
                <td>
                  <span className="badge text-bg-secondary">{TYPE_LABEL[p.type] ?? p.type}</span>
                </td>
                <td>
                  {p.options.map((o) => (
                    <span key={o} className="badge text-bg-light border me-1">
                      {o}
                    </span>
                  ))}
                </td>
                <td>{p.categoryCount}</td>
                <td>{p.valueCount}</td>
                <td className="text-end">
                  <button className="btn btn-sm btn-outline-primary me-2" onClick={() => setDialog(p)}>
                    Edit
                  </button>
                  <button className="btn btn-sm btn-outline-danger" onClick={() => onDelete(p)}>
                    Delete
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {dialog !== undefined && (
        <PropertyDialog
          key={dialog?.id ?? "new"}
          property={dialog}
          onClose={() => setDialog(undefined)}
          onSaved={onSaved}
        />
      )}
    </div>
  );
}
