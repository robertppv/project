import { NavLink, Outlet, useLocation } from "react-router-dom";
import { FiSettings } from "react-icons/fi";
import { useAuth } from "../AuthContext";
import Sidebar from "./Sidebar";

/** Vertical navigation on the left, page content on the right. Admins get a settings icon at the top right. */
export default function Layout() {
  const { isPlatformAdmin } = useAuth();
  const inSettings = useLocation().pathname.startsWith("/settings");

  return (
    <div className="app-shell">
      <Sidebar />
      <main className="app-main">
        {isPlatformAdmin && (
          <div className="topbar">
            <NavLink
              to="/settings"
              className={`settings-link ${inSettings ? "active" : ""}`}
              title="Settings"
              aria-label="Settings"
            >
              <FiSettings />
            </NavLink>
          </div>
        )}
        <Outlet />
      </main>
    </div>
  );
}
