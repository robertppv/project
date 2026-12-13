import { useEffect, useRef, useState } from "react";
import { getCatalog, exportCatalogUrl, importExcel, imageUrl } from "../api";
import Alert from "./Alert";

export default function CatalogTab({ categoryName, refreshKey }) {
  const [products, setProducts] = useState([]);
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [importMsg, setImportMsg] = useState(null);
  const fileRef = useRef(null);

  async function load() {
    setLoading(true);
    setError(null);
    try {
      setProducts(await getCatalog(search.trim()));
    } catch (e) {
      setError("Failed to load catalog: " + e.message);
    } finally {
      setLoading(false);
    }
  }

  // Reload on mount and whenever the parent bumps refreshKey (e.g. after an approval).
  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [refreshKey]);

  function onExport() {
    window.location.href = exportCatalogUrl(search.trim());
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
        <button className="btn btn-outline-secondary" onClick={load}>
          Filter
        </button>
        <button className="btn btn-success" onClick={onExport}>
          ⬇ Export Excel
        </button>
        <div className="ms-auto d-flex align-items-center gap-2">
          <input
            type="file"
            accept=".xlsx"
            ref={fileRef}
            className="form-control"
            style={{ maxWidth: 260 }}
          />
          <button className="btn btn-primary" onClick={onImport}>
            ⬆ Import Excel
          </button>
        </div>
      </div>

      {importMsg && <Alert type={importMsg.type}>{importMsg.text}</Alert>}
      {error && <Alert type="danger">{error}</Alert>}

      <div className="table-responsive">
        <table className="table table-striped align-middle bg-white">
          <thead>
            <tr>
              <th>ID</th>
              <th>Image</th>
              <th>Name</th>
              <th>Description</th>
              <th>Price</th>
              <th>Stock</th>
              <th>Category</th>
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
            {!loading && products.length === 0 && (
              <tr>
                <td colSpan={7} className="text-muted">
                  No products yet.
                </td>
              </tr>
            )}
            {!loading &&
              products.map((p) => {
                const img = imageUrl(p.imageUrl);
                return (
                  <tr key={p.id}>
                    <td>{p.id}</td>
                    <td>
                      {img ? (
                        <img
                          className="product-img"
                          src={img}
                          alt=""
                          onError={(e) => (e.currentTarget.style.visibility = "hidden")}
                        />
                      ) : (
                        <div className="product-img" />
                      )}
                    </td>
                    <td>{p.name}</td>
                    <td>{p.description}</td>
                    <td>{p.price != null ? Number(p.price).toFixed(2) : "-"}</td>
                    <td>{p.stockQuantity ?? "-"}</td>
                    <td>{categoryName(p.categoryId)}</td>
                  </tr>
                );
              })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
