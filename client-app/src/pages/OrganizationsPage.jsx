import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { createOrganization, deleteOrganization, getOrganizations } from "../api";
import { useAuth } from "../AuthContext";
import Alert from "../components/Alert";

export default function OrganizationsPage() {
  const { isPlatformAdmin } = useAuth();
  const [orgs, setOrgs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [msg, setMsg] = useState(null);
  const [name, setName] = useState("");

  async function load() {
    setLoading(true);
    try {
      setOrgs(await getOrganizations());
    } catch (e) {
      setMsg({ type: "danger", text: "Failed to load organizations: " + e.message });
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function onCreate(e) {
    e.preventDefault();
    setMsg(null);
    try {
      await createOrganization(name);
      setName("");
      setMsg({ type: "success", text: "Supplier organization created. Open it to add its users." });
      await load();
    } catch (err) {
      setMsg({ type: "danger", text: err.message });
    }
  }

  async function onDelete(org) {
    if (!window.confirm(`Delete organization "${org.name}"?`)) return;
    setMsg(null);
    try {
      await deleteOrganization(org.id);
      await load();
    } catch (err) {
      setMsg({ type: "danger", text: err.message });
    }
  }

  return (
    <div>
      <h3 className="mb-3">Organizations</h3>

      {isPlatformAdmin && (
        <form onSubmit={onCreate} className="card bg-white mb-4">
          <div className="card-body d-flex flex-wrap gap-2 align-items-end">
            <div className="flex-grow-1" style={{ maxWidth: 360 }}>
              <label className="form-label">New supplier organization</label>
              <input
                className="form-control"
                value={name}
                onChange={(e) => setName(e.target.value)}
                maxLength={100}
                placeholder="Organization name"
                required
              />
            </div>
            <button className="btn btn-primary">Create</button>
          </div>
        </form>
      )}

      {msg && <Alert type={msg.type}>{msg.text}</Alert>}

      <div className="table-responsive">
        <table className="table table-striped align-middle bg-white">
          <thead>
            <tr>
              <th>Name</th>
              <th>Type</th>
              <th>Members</th>
              <th>Products</th>
              <th>Created</th>
              <th></th>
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
            {!loading &&
              orgs.map((o) => (
                <tr key={o.id}>
                  <td>{o.name}</td>
                  <td>
                    <span className={`badge ${o.type === "MAIN" ? "text-bg-primary" : "text-bg-info"}`}>
                      {o.type}
                    </span>
                  </td>
                  <td>{o.memberCount}</td>
                  <td>{o.productCount}</td>
                  <td>{new Date(o.createdAt).toLocaleDateString()}</td>
                  <td className="text-end">
                    <Link to={`/settings/organizations/${o.id}`} className="btn btn-sm btn-outline-primary me-2">
                      Manage
                    </Link>
                    {isPlatformAdmin && o.type === "SUPPLIER" && (
                      <button className="btn btn-sm btn-outline-danger" onClick={() => onDelete(o)}>
                        Delete
                      </button>
                    )}
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
