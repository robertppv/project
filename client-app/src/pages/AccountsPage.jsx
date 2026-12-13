import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getAccounts } from "../api";
import Alert from "../components/Alert";

export default function AccountsPage() {
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  async function load() {
    setLoading(true);
    setError(null);
    try {
      setAccounts(await getAccounts());
    } catch (e) {
      setError("Failed to load accounts: " + e.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  const admins = accounts.filter((a) => a.role === "ADMIN").length;
  const orgCount = new Set(accounts.map((a) => a.organizationId)).size;

  return (
    <div>
      <div className="d-flex align-items-center mb-3">
        <h3 className="mb-0">Accounts</h3>
        <button className="btn btn-sm btn-outline-secondary ms-3" onClick={load}>
          Refresh
        </button>
      </div>

      <div className="row g-3 mb-4">
        {[
          ["Total accounts", accounts.length],
          ["Organization admins", admins],
          ["Members", accounts.length - admins],
          ["Organizations", orgCount],
        ].map(([label, value]) => (
          <div className="col-6 col-md-3" key={label}>
            <div className="card bg-white">
              <div className="card-body">
                <div className="text-muted small">{label}</div>
                <div className="fs-3">{value}</div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {error && <Alert type="danger">{error}</Alert>}

      <div className="table-responsive">
        <table className="table table-striped align-middle bg-white">
          <thead>
            <tr>
              <th>ID</th>
              <th>Username</th>
              <th>Email</th>
              <th>Organization</th>
              <th>Role</th>
              <th>Created</th>
            </tr>
          </thead>
          <tbody>
            {loading && (
              <tr>
                <td colSpan={6} className="text-muted">
                  Loading…
                </td>
              </tr>
            )}
            {!loading && accounts.length === 0 && (
              <tr>
                <td colSpan={6} className="text-muted">
                  No accounts.
                </td>
              </tr>
            )}
            {!loading &&
              accounts.map((a) => (
                <tr key={a.id}>
                  <td>{a.id}</td>
                  <td>{a.username}</td>
                  <td>{a.email}</td>
                  <td>
                    {a.organizationId ? (
                      <Link to={`/settings/organizations/${a.organizationId}`}>{a.organizationName}</Link>
                    ) : (
                      "-"
                    )}{" "}
                    {a.organizationType && (
                      <span className={`badge ${a.organizationType === "MAIN" ? "text-bg-primary" : "text-bg-info"}`}>
                        {a.organizationType}
                      </span>
                    )}
                  </td>
                  <td>
                    <span className={`badge ${a.role === "ADMIN" ? "text-bg-danger" : "text-bg-secondary"}`}>
                      {a.role}
                    </span>
                  </td>
                  <td>{new Date(a.createdAt).toLocaleString()}</td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
