import { useState } from "react";
import { FiShoppingBag } from "react-icons/fi";
import { useAuth } from "../AuthContext";
import Alert from "../components/Alert";

export default function Login() {
  const { login } = useAuth();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function onSubmit(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(username, password);
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <div className="container" style={{ maxWidth: 420, paddingTop: "10vh" }}>
      <h2 className="mb-3 text-center d-flex align-items-center justify-content-center gap-2">
        <FiShoppingBag /> Product Catalog
      </h2>
      <form onSubmit={onSubmit} className="card bg-white">
        <div className="card-body">
          <h5 className="card-title mb-3">Log in</h5>
          <label className="form-label">Username</label>
          <input
            className="form-control mb-3"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoFocus
            required
          />
          <label className="form-label">Password</label>
          <input
            type="password"
            className="form-control mb-3"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
          {error && <Alert type="danger">{error}</Alert>}
          <button className="btn btn-primary w-100" disabled={busy}>
            {busy ? "Logging in…" : "Log in"}
          </button>
        </div>
      </form>
    </div>
  );
}
