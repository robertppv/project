import { useState } from "react";
import { WRITE, READ } from "./api";
import useCategories from "./useCategories";
import CatalogTab from "./components/CatalogTab";
import UploadTab from "./components/UploadTab";
import DraftsTab from "./components/DraftsTab";

const TABS = {
  CATALOG: "catalog",
  UPLOAD: "upload",
  DRAFTS: "drafts",
};

export default function App() {
  const [tab, setTab] = useState(TABS.CATALOG);
  const [catalogRefresh, setCatalogRefresh] = useState(0);
  const { categoryName } = useCategories();

  function bumpCatalog() {
    setCatalogRefresh((n) => n + 1);
  }

  return (
    <div className="container pt-3">
      <h1 className="mb-3">🛍️ Product Catalog</h1>

      <ul className="nav nav-tabs mb-3">
        <li className="nav-item">
          <button
            className={`nav-link ${tab === TABS.CATALOG ? "active" : ""}`}
            onClick={() => setTab(TABS.CATALOG)}
          >
            Catalog
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${tab === TABS.UPLOAD ? "active" : ""}`}
            onClick={() => setTab(TABS.UPLOAD)}
          >
            Upload Images (AI)
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${tab === TABS.DRAFTS ? "active" : ""}`}
            onClick={() => setTab(TABS.DRAFTS)}
          >
            AI Proposals (Drafts)
          </button>
        </li>
      </ul>

      {/* Catalog stays mounted so its filter state survives tab switches; others mount on demand. */}
      <div style={{ display: tab === TABS.CATALOG ? "block" : "none" }}>
        <CatalogTab categoryName={categoryName} refreshKey={catalogRefresh} />
      </div>

      {tab === TABS.UPLOAD && <UploadTab />}

      {tab === TABS.DRAFTS && (
        <DraftsTab categoryName={categoryName} onApproved={bumpCatalog} active={true} />
      )}

      <footer className="text-muted my-4" style={{ fontSize: ".85rem" }}>
        Write API:{" "}
        <a href={`${WRITE}/swagger-ui.html`} target="_blank" rel="noreferrer">
          Swagger
        </a>{" "}
        · Read API:{" "}
        <a href={`${READ}/swagger-ui.html`} target="_blank" rel="noreferrer">
          Swagger
        </a>
      </footer>
    </div>
  );
}
