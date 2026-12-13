import { NavLink, useLocation, useNavigate } from "react-router-dom";
import { FiArrowLeft, FiSettings, FiShoppingBag } from "react-icons/fi";
import { WRITE, READ } from "../api";
import { useAuth } from "../AuthContext";

export default function Sidebar() {
  const { user, isAdmin, isMain, logout } = useAuth();
  const navigate = useNavigate();
  const inSettings = useLocation().pathname.startsWith("/settings");

  function onLogout() {
    logout();
    navigate("/login");
  }

  const link = ({ isActive }) => `nav-link-item ${isActive ? "active" : ""}`;

  return (
    <aside className="sidebar">
      <div className="brand d-flex align-items-center gap-2">
        {inSettings ? <FiSettings /> : <FiShoppingBag />}
        {inSettings ? "Settings" : "Product Catalog"}
      </div>

      {inSettings ? (
        // Configuration tabs only.
        <nav>
          <NavLink to="/" end className="nav-link-item">
            <FiArrowLeft className="icon me-2" />
            Back to catalog
          </NavLink>
          <NavLink to="/settings/organizations" className={link}>
            Organizations
          </NavLink>
          <NavLink to="/settings/accounts" className={link}>
            Accounts
          </NavLink>
          <NavLink to="/settings/categories" className={link}>
            Categories
          </NavLink>
          <NavLink to="/settings/properties" className={link}>
            Properties
          </NavLink>
        </nav>
      ) : (
        <nav>
          <NavLink to="/" end className={link}>
            Catalog
          </NavLink>
          <NavLink to="/upload" className={link}>
            Upload Images (AI)
          </NavLink>
          <NavLink to="/drafts" className={link}>
            AI Proposals
          </NavLink>
        </nav>
      )}

      <div className="sidebar-footer">
        <div className="fw-semibold text-white">{user.username}</div>
        <div className="mb-2">
          {user.organizationName}{" "}
          <span className={`badge ${isMain ? "text-bg-primary" : "text-bg-info"}`}>
            {isMain ? "MAIN" : "SUPPLIER"}
          </span>{" "}
          <span className={`badge ${isAdmin ? "text-bg-danger" : "text-bg-secondary"}`}>{user.role}</span>
        </div>
        <div className="mb-2">
          <a href={`${WRITE}/swagger-ui.html`} target="_blank" rel="noreferrer">
            Write API
          </a>
          {" · "}
          <a href={`${READ}/swagger-ui.html`} target="_blank" rel="noreferrer">
            Read API
          </a>
        </div>
        <button className="btn btn-sm btn-outline-light w-100" onClick={onLogout}>
          Log out
        </button>
      </div>
    </aside>
  );
}
