import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { FiArrowLeft } from "react-icons/fi";
import {
  addMember,
  getMembers,
  getOrganizations,
  removeMember,
  renameOrganization,
  updateMemberRole,
} from "../api";
import { useAuth } from "../AuthContext";
import Alert from "../components/Alert";

const EMPTY_MEMBER = { username: "", email: "", password: "", role: "USER" };

export default function OrganizationDetailPage() {
  const orgId = Number(useParams().orgId);
  const { user } = useAuth();

  const [org, setOrg] = useState(null);
  const [members, setMembers] = useState([]);
  const [name, setName] = useState("");
  const [form, setForm] = useState(EMPTY_MEMBER);
  const [msg, setMsg] = useState(null);
  const [loadError, setLoadError] = useState(null);

  async function load() {
    try {
      const [orgs, list] = await Promise.all([getOrganizations(), getMembers(orgId)]);
      const found = orgs.find((o) => o.id === orgId);
      if (!found) throw new Error("Organization not found");
      setOrg(found);
      setName(found.name);
      setMembers(list);
      setLoadError(null);
    } catch (e) {
      setLoadError(e.message);
    }
  }

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [orgId]);

  /** Runs a mutation, shows its error (if any) and refreshes the page data. */
  async function run(action, successText) {
    setMsg(null);
    try {
      await action();
      if (successText) setMsg({ type: "success", text: successText });
      await load();
      return true;
    } catch (e) {
      setMsg({ type: "danger", text: e.message });
      return false;
    }
  }

  function onRename(e) {
    e.preventDefault();
    run(() => renameOrganization(orgId, name), "Organization renamed.");
  }

  async function onAdd(e) {
    e.preventDefault();
    const ok = await run(() => addMember(orgId, form), `Account "${form.username}" created.`);
    if (ok) setForm(EMPTY_MEMBER);
  }

  function onRole(member, role) {
    run(() => updateMemberRole(orgId, member.id, role), `${member.username} is now ${role}.`);
  }

  function onRemove(member) {
    if (!window.confirm(`Remove ${member.username}? This deletes the account.`)) return;
    run(() => removeMember(orgId, member.id), `${member.username} removed.`);
  }

  if (loadError) {
    return (
      <div>
        <Link to="/settings/organizations" className="btn btn-sm btn-outline-secondary mb-3">
          <FiArrowLeft className="icon me-1" />Back
        </Link>
        <Alert type="danger">{loadError}</Alert>
      </div>
    );
  }
  if (!org) return <p className="text-muted">Loading…</p>;

  return (
    <div style={{ maxWidth: 900 }}>
      <Link to="/settings/organizations" className="btn btn-sm btn-outline-secondary mb-3">
        <FiArrowLeft className="icon me-1" />Back
      </Link>
      <h3 className="mb-1">
        {org.name}{" "}
        <span className={`badge fs-6 ${org.type === "MAIN" ? "text-bg-primary" : "text-bg-info"}`}>{org.type}</span>
      </h3>
      <p className="text-muted">
        {org.memberCount} member(s) · {org.productCount} product(s)
        {org.type === "SUPPLIER" && " · Members of a supplier manage the products of this organization."}
      </p>

      {msg && <Alert type={msg.type}>{msg.text}</Alert>}

      <form onSubmit={onRename} className="card bg-white mb-4">
        <div className="card-body d-flex flex-wrap gap-2 align-items-end">
          <div className="flex-grow-1" style={{ maxWidth: 360 }}>
            <label className="form-label">Organization name</label>
            <input className="form-control" value={name} onChange={(e) => setName(e.target.value)} maxLength={100} required />
          </div>
          <button className="btn btn-outline-primary" disabled={name.trim() === org.name}>
            Rename
          </button>
        </div>
      </form>

      <h5>Members</h5>
      <div className="table-responsive mb-4">
        <table className="table table-striped align-middle bg-white">
          <thead>
            <tr>
              <th>Username</th>
              <th>Email</th>
              <th>Role</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {members.map((m) => {
              const isSelf = m.username.toLowerCase() === user.username.toLowerCase();
              return (
                <tr key={m.id}>
                  <td>{m.username}</td>
                  <td>{m.email}</td>
                  <td>
                    {org.type === "MAIN" ? (
                      <select
                        className="form-select form-select-sm"
                        style={{ width: 120 }}
                        value={m.role}
                        onChange={(e) => onRole(m, e.target.value)}
                      >
                        <option value="USER">USER</option>
                        <option value="ADMIN">ADMIN</option>
                      </select>
                    ) : (
                      <span className="badge text-bg-secondary">{m.role}</span>
                    )}
                  </td>
                  <td className="text-end">
                    <button
                      className="btn btn-sm btn-outline-danger"
                      onClick={() => onRemove(m)}
                      disabled={isSelf}
                      title={isSelf ? "You cannot remove your own account" : ""}
                    >
                      Remove
                    </button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      <form onSubmit={onAdd} className="card bg-white">
        <div className="card-body">
          <h5 className="card-title">Add a member</h5>
          <div className="row g-2">
            <div className="col-md-3">
              <input
                className="form-control"
                placeholder="Username"
                value={form.username}
                onChange={(e) => setForm({ ...form, username: e.target.value })}
                minLength={3}
                maxLength={50}
                required
              />
            </div>
            <div className="col-md-3">
              <input
                type="email"
                className="form-control"
                placeholder="Email"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                required
              />
            </div>
            <div className="col-md-3">
              <input
                type="password"
                className="form-control"
                placeholder="Password (min. 6)"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                minLength={6}
                required
              />
            </div>
            <div className="col-md-2">
              {org.type === "MAIN" ? (
                <select
                  className="form-select"
                  value={form.role}
                  onChange={(e) => setForm({ ...form, role: e.target.value })}
                >
                  <option value="USER">USER</option>
                  <option value="ADMIN">ADMIN</option>
                </select>
              ) : (
                // Administrators can only be created in the main organization.
                <input className="form-control" value="USER" disabled aria-label="Role" />
              )}
            </div>
            <div className="col-md-1">
              <button className="btn btn-primary w-100">Add</button>
            </div>
          </div>
        </div>
      </form>
    </div>
  );
}
