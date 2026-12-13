import { createContext, useCallback, useContext, useMemo, useState } from "react";
import { configureAuth, login as apiLogin } from "./api";

// v2: sessions from before administrators were limited to the main organization are dropped (log in again).
const STORAGE_KEY = "catalog.auth.v2";
const AuthContext = createContext(null);

/** Reads the stored session; drops it if the JWT has expired or predates organizations. */
function loadSession() {
  try {
    const s = JSON.parse(localStorage.getItem(STORAGE_KEY));
    if (!s?.token || !s.organizationType) return null;
    const payload = JSON.parse(atob(s.token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")));
    if (payload.exp * 1000 < Date.now()) return null;
    return s;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => {
    const s = loadSession();
    configureAuth(s?.token ?? null, null);
    return s;
  });

  const logout = useCallback(() => {
    localStorage.removeItem(STORAGE_KEY);
    configureAuth(null, null);
    setSession(null);
  }, []);

  const login = useCallback(
    async (username, password) => {
      const res = await apiLogin(username, password);
      const s = {
        token: res.token,
        username: res.username,
        role: res.role,
        organizationId: res.organizationId,
        organizationName: res.organizationName,
        organizationType: res.organizationType,
      };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(s));
      configureAuth(s.token, logout);
      setSession(s);
    },
    [logout]
  );

  // A session restored from storage must also react to 401 responses.
  if (session) configureAuth(session.token, logout);

  const value = useMemo(() => {
    const isAdmin = session?.role === "ADMIN"; // administrator of the user's own organization
    const isMain = session?.organizationType === "MAIN"; // member of the main organization
    return {
      user: session,
      isAdmin,
      isMain,
      isPlatformAdmin: isAdmin && isMain,
      login,
      logout,
    };
  }, [session, login, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
