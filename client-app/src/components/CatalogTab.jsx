import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { FiDownload, FiTrash2, FiUpload } from "react-icons/fi";
import { getCatalog, downloadCatalog, importExcel, deleteProduct, imageUrl } from "../api";
import Alert from "./Alert";

/**
 * Product grid of the user's own organization. Ticking products shows an action bar
 * (export the selection, delete the selection).
 */
export default function CatalogTab({ categoryName }) {
  const [products, setProducts] = useState([]);
  const [search, setSearch] = useState("");
  const [selected, setSelected] = useState(() => new Set());
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [importMsg, setImportMsg] = useState(null);
  const [actionMsg, setActionMsg] = useState(null);
  const [busy, setBusy] = useState(false);
  const fileRef = useRef(null);

  async function load() {
    setLoading(true);
    setError(null);
    try {
      const list = await getCatalog(search.trim());
      setProducts(list);
      // keep only the selected products that are still listed
      const ids = new Set(list.map((p) => p.id));
      setSelected((prev) => new Set([...prev].filter((id) => ids.has(id))));
    } catch (e) {
      setError("Failed to load catalog: " + e.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function toggle(id) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  const selectAll = () => setSelected(new Set(products.map((p) => p.id)));
  const clearSelection = () => setSelected(new Set());

  /** Exports the ticked products, or the whole (filtered) catalog when nothing is ticked. */
  async function onExport(onlySelected) {
    try {
      await downloadCatalog(search.trim(), onlySelected ? [...selected] : undefined);
    } catch (e) {
      setError("Export failed: " + e.message);
    }
  }

  async function onDeleteSelected() {
    const count = selected.size;
    if (!window.confirm(`Delete ${count} selected product${count === 1 ? "" : "s"}? This cannot be undone.`)) return;
    setBusy(true);
    setActionMsg(null);
    const ids = [...selected];
    const results = await Promise.allSettled(ids.map((id) => deleteProduct(id)));
    const failed = results.filter((r) => r.status === "rejected");
    const deleted = ids.length - failed.length;

    // Drop the deleted products right away; the read model catches up through RabbitMQ.
    const gone = new Set(ids.filter((_, i) => results[i].status === "fulfilled"));
    setProducts((prev) => prev.filter((p) => !gone.has(p.id)));
    setSelected(new Set(ids.filter((_, i) => results[i].status === "rejected")));
    setActionMsg(
      failed.length
        ? { type: "warning", text: `Deleted ${deleted}, failed ${failed.length}: ${failed[0].reason.message}` }
        : { type: "success", text: `Deleted ${deleted} product${deleted === 1 ? "" : "s"}.` }
    );
    setBusy(false);
    setTimeout(load, 1200);
  }

  async function onImport() {
    const file = fileRef.current?.files?.[0];
    if (!file) {
      setImportMsg({ type: "warning", text: "Please choose an .xlsx file first." });
      return;
    }
    setImportMsg({ type: "info", text: "Importing…" });
    try {
      const r = await importExcel(file);
      let text = `Import done: ${r.created} created, ${r.updated} updated.`;
      if (r.errors?.length) text += ` Errors: ${r.errors.join("; ")}`;
      setImportMsg({ type: r.errors?.length ? "warning" : "success", text });
      if (fileRef.current) fileRef.current.value = "";
      setTimeout(load, 800); // let the read model catch up
    } catch (e) {
      setImportMsg({ type: "danger", text: "Import failed: " + e.message });
    }
  }

  return (
    <div>
      <div className="d-flex flex-wrap gap-2 align-items-center mb-3">
        <input
          className="form-control"
          style={{ maxWidth: 220 }}
          placeholder="Filter by name…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && load()}
        />
        <button className="btn btn-outline-secondary" onClick={() => load()}>
          Filter
        </button>
        <button className="btn btn-success" onClick={() => onExport(false)}>
          <FiDownload className="icon me-1" />
          Export all
        </button>
        <div className="ms-auto d-flex align-items-center gap-2">
          <input type="file" accept=".xlsx" ref={fileRef} className="form-control" style={{ maxWidth: 240 }} />
          <button className="btn btn-primary" onClick={onImport}>
            <FiUpload className="icon me-1" />
            Import Excel
          </button>
        </div>
      </div>

      {selected.size > 0 && (
        <div className="selection-bar d-flex flex-wrap align-items-center gap-2 mb-3">
          <strong>{selected.size} selected</strong>
          <button className="btn btn-sm btn-link" onClick={selectAll}>
            Select all ({products.length})
          </button>
          <button className="btn btn-sm btn-link" onClick={clearSelection}>
            Clear
          </button>
          <div className="ms-auto d-flex gap-2">
            <button className="btn btn-sm btn-success" onClick={() => onExport(true)} disabled={busy}>
              <FiDownload className="icon me-1" />
              Export to Excel
            </button>
            <button className="btn btn-sm btn-danger" onClick={onDeleteSelected} disabled={busy}>
              <FiTrash2 className="icon me-1" />
              Delete
            </button>
          </div>
        </div>
      )}

      {actionMsg && <Alert type={actionMsg.type}>{actionMsg.text}</Alert>}
      {importMsg && <Alert type={importMsg.type}>{importMsg.text}</Alert>}
      {error && <Alert type="danger">{error}</Alert>}

      {loading && <p className="text-muted">Loading…</p>}
      {!loading && products.length === 0 && <p className="text-muted">No products yet.</p>}

      <div className="row row-cols-2 row-cols-md-3 row-cols-xl-4 row-cols-xxl-5 g-3">
        {!loading &&
          products.map((p) => {
            const img = imageUrl(p.imageUrl);
            const isSelected = selected.has(p.id);
            return (
              <div className="col" key={p.id}>
                <div className="position-relative h-100">
                  {/* The checkbox sits outside the Link so ticking it does not open the product. */}
                  <input
                    type="checkbox"
                    className="form-check-input product-select"
                    checked={isSelected}
                    onChange={() => toggle(p.id)}
                    aria-label={`Select ${p.name}`}
                  />
                  <Link
                    to={`/${p.id}`}
                    className={`card h-100 product-card text-reset text-decoration-none ${
                      isSelected ? "selected" : ""
                    }`}
                  >
                    <div className="product-card-img">
                      {img ? (
                        <img
                          src={img}
                          alt={p.name}
                          onError={(e) => (e.currentTarget.style.visibility = "hidden")}
                        />
                      ) : (
                        <span className="text-muted small">No image</span>
                      )}
                    </div>
                    <div className="card-body text-center p-2">
                      <h6 className="card-title mb-1">{p.name}</h6>
                      <div className="small text-muted">
                        {p.price != null ? Number(p.price).toFixed(2) : "-"} · {categoryName(p.categoryId)}
                      </div>
                    </div>
                  </Link>
                </div>
              </div>
            );
          })}
      </div>
    </div>
  );
}
