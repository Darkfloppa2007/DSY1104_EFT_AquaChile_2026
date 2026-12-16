const TOKEN_KEY = "acuachile_jwt_token";
const USER_KEY = "acuachile_jwt_user";

export function saveSession(token, usuario) {
  sessionStorage.setItem(TOKEN_KEY, token);
  sessionStorage.setItem(USER_KEY, JSON.stringify(usuario));
}

export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function getCurrentUser() {
  const raw = sessionStorage.getItem(USER_KEY);
  return raw ? JSON.parse(raw) : null;
}

export function clearSession() {
  sessionStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
}

export function isAuthenticated() {
  return Boolean(getToken());
}