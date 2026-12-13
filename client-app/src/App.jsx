import { Navigate, Outlet, Route, Routes } from "react-router-dom";
import { useAuth } from "./AuthContext";
import Layout from "./components/Layout";
import CatalogPage from "./pages/CatalogPage";
import UploadPage from "./pages/UploadPage";
import DraftsPage from "./pages/DraftsPage";
import OrganizationsPage from "./pages/OrganizationsPage";
import OrganizationDetailPage from "./pages/OrganizationDetailPage";
import AccountsPage from "./pages/AccountsPage";
import CategoriesPage from "./pages/CategoriesPage";
import PropertiesPage from "./pages/PropertiesPage";
import ProductEdit from "./pages/ProductEdit";
import Login from "./pages/Login";

/**
 * Pages behind the login. `level` narrows who may enter:
 *   "platform" - the administrator of the main organization only (settings pages)
 */
function RequireAuth({ level }) {
  const { user, isPlatformAdmin } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (level === "platform" && !isPlatformAdmin) return <Navigate to="/" replace />;
  return <Outlet />;
}

/** The login page bounces to the catalog when already logged in. */
function GuestOnly() {
  const { user } = useAuth();
  return user ? <Navigate to="/" replace /> : <Outlet />;
}

export default function App() {
  return (
    <Routes>
      <Route element={<GuestOnly />}>
        <Route path="/login" element={<Login />} />
      </Route>

      {/* Every member works with their own organization's catalog. */}
      <Route element={<RequireAuth />}>
        <Route element={<Layout />}>
          <Route path="/" element={<CatalogPage />} />
          <Route path="/upload" element={<UploadPage />} />
          <Route path="/drafts" element={<DraftsPage />} />
          <Route path="/:id" element={<ProductEdit />} />
        </Route>
      </Route>

      {/* Settings: same layout, but the sidebar only shows the configuration tabs. Platform admin only. */}
      <Route element={<RequireAuth level="platform" />}>
        <Route element={<Layout />}>
          <Route path="/settings" element={<Navigate to="/settings/organizations" replace />} />
          <Route path="/settings/organizations" element={<OrganizationsPage />} />
          <Route path="/settings/organizations/:orgId" element={<OrganizationDetailPage />} />
          <Route path="/settings/accounts" element={<AccountsPage />} />
          <Route path="/settings/categories" element={<CategoriesPage />} />
          <Route path="/settings/properties" element={<PropertiesPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
