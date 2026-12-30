import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import {
  email,
  initKeycloak,
  isAuthenticated,
  login,
  loginWithGoogle,
  logout,
  register,
  roles,
  userId,
  username,
} from "./keycloak.ts";

type AuthState = {
  ready: boolean;
  failed: boolean;
  authenticated: boolean;
  moderator: boolean;
  userId?: string;
  name?: string;
  email?: string;
  login: () => Promise<void>;
  loginWithGoogle: () => Promise<void>;
  register: () => Promise<void>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [failed, setFailed] = useState(false);
  const [authenticated, setAuthenticated] = useState(false);
  const [id, setId] = useState<string>();
  const [name, setName] = useState<string>();
  const [mail, setMail] = useState<string>();
  const [moderator, setModerator] = useState(false);

  useEffect(() => {
    initKeycloak()
      .then(() => {
        setAuthenticated(isAuthenticated());
        setId(userId());
        setName(username());
        setMail(email());
        setModerator(roles().includes("MODERATOR"));
        setReady(true);
      })
      .catch(() => {
        setFailed(true);
        setReady(true);
      });
  }, []);

  const value: AuthState = {
    ready,
    failed,
    authenticated,
    moderator,
    userId: id,
    name,
    email: mail,
    login,
    loginWithGoogle,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const auth = useContext(AuthContext);
  if (!auth) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return auth;
}
