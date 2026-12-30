import Keycloak from "keycloak-js";
import { setAccessTokenGetter } from "../api/client.ts";

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL ?? "http://localhost:8080",
  realm: "interviewpulse",
  clientId: "interviewpulse-frontend",
});

let initPromise: Promise<boolean> | undefined;

export function initKeycloak() {
  initPromise ??= keycloak
    .init({
      onLoad: "check-sso",
      pkceMethod: "S256",
      checkLoginIframe: false,
    })
    .then((authenticated) => {
      setAccessTokenGetter(async () => {
        if (!keycloak.authenticated || !keycloak.token) {
          return undefined;
        }
        await keycloak.updateToken(30);
        return keycloak.token;
      });
      return authenticated;
    });
  return initPromise;
}

export function login() {
  return keycloak.login({ redirectUri: window.location.href });
}

export function loginWithGoogle() {
  return keycloak.login({ idpHint: "google", redirectUri: window.location.href });
}

export function register() {
  return keycloak.register({ redirectUri: window.location.href });
}

export function logout() {
  return keycloak.logout({ redirectUri: window.location.origin });
}

export function userId() {
  const parsed = keycloak.tokenParsed;
  return typeof parsed?.sub === "string" ? parsed.sub : undefined;
}

export function username() {
  const parsed = keycloak.tokenParsed;
  return typeof parsed?.preferred_username === "string" ? parsed.preferred_username : undefined;
}

export function email() {
  const parsed = keycloak.tokenParsed;
  return typeof parsed?.email === "string" ? parsed.email : undefined;
}

export function roles() {
  return keycloak.tokenParsed?.realm_access?.roles ?? [];
}

export function isAuthenticated() {
  return Boolean(keycloak.authenticated);
}
