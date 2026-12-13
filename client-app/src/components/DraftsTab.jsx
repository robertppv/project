import { useEffect, useState } from "react";
import { getPendingDrafts, approveDraft, rejectDraft, imageUrl } from "../api";
import Alert from "./Alert";

export default function DraftsTab({ categoryName, onApproved, active }) {
  const [drafts, setDrafts] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  async function load() {
    setLoading(true);
    setError(null);
    try {
      setDrafts(await getPendingDrafts());
    } catch (e) {
      setError("Failed to load drafts: " + e.message);
    } finally {
      setLoading(false);
    }
  }

  // Refresh whenever this tab becomes active.
  useEffect(() => {
    if (active) load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [active]);

  async function onApprove(id) {
    try {
      await approveDraft(id);
      await load();
      onApproved?.(); // tell the parent to refresh the catalog
    } catch (e) {
      alert("Approve failed: " + e.message);
    }
  }

  async function onReject(id) {
    try {
      await rejectDraft(id);
      await load();
    } catch (e) {
      alert("Reject failed: " + e.message);
    }
  }

  return (
    <div>
      <div className="d-flex align-items-center mb-3">
        <h5 className="mb-0">Pending AI proposals</h5>
        <button className="btn btn-sm btn-outline-secondary ms-3" onClick={load}>
          Refresh
        </button>
      </div>

      {error && <Alert type="danger">{error}</Alert>}

      {loading && <p className="text-muted">Loading…</p>}

      {!loading && drafts.length === 0 && (
        <p className="text-muted">
          No pending proposals. Upload some images to generate drafts.
        </p>
      )}

      <div className="row g-3">
        {drafts.map((d) => {
          const img = d.imageId ? imageUrl(`/api/internal/images/${d.imageId}/content`) : null;
          return (
            <div className="col-md-4" key={d.id}>
              <div className="card h-100 bg-white">
                <div className="card-body">
                  {img ? (
                    <img
                      className="draft-img mb-2"
                      src={img}
                      alt=""
                      onError={(e) => (e.currentTarget.style.visibility = "hidden")}
                    />
                  ) : (
                    <div className="draft-img mb-2" />
                  )}
                  <h5 className="card-title">{d.proposedName}</h5>
                  <p className="card-text small text-muted">{d.proposedDescription}</p>
                  <p className="mb-1">
                    <strong>Price:</strong> {Number(d.proposedPrice).toFixed(2)}
                  </p>
                  <p className="mb-2">
                    <strong>Category:</strong> {categoryName(d.categoryId)}
                  </p>
                  <div className="d-flex gap-2">
                    <button className="btn btn-success btn-sm" onClick={() => onApprove(d.id)}>
                      Approve
                    </button>
                    <button
                      className="btn btn-outline-danger btn-sm"
                      onClick={() => onReject(d.id)}
                    >
                      Reject
                    </button>
                  </div>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
