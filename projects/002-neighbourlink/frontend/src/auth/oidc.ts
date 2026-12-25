const authority = (import.meta.env.VITE_OIDC_AUTHORITY ?? 'http://localhost:8180').replace(/\/$/, '');
const realm = import.meta.env.VITE_OIDC_REALM ?? 'neighbourlink';
const clientId = import.meta.env.VITE_OIDC_CLIENT_ID ?? 'neighbourlink-api';
const redirectUri = import.meta.env.VITE_OIDC_REDIRECT_URI ?? `${window.location.origin}/`;
const storageKey = 'neighbourlink.access_token';
let callbackInFlight: Promise<boolean> | null = null;

function randomValue(bytes = 32): string {
  const data = crypto.getRandomValues(new Uint8Array(bytes));
  return Array.from(data, value => value.toString(16).padStart(2, '0')).join('');
}
function base64Url(data: ArrayBuffer): string {
  const bytes = new Uint8Array(data);
  let binary = '';
  bytes.forEach(value => { binary += String.fromCharCode(value); });
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
}
function decodeJwtPayload(token: string): Record<string, unknown> {
  const encoded = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  return JSON.parse(atob(encoded.padEnd(Math.ceil(encoded.length / 4) * 4, '='))) as Record<string, unknown>;
}
function endpoint(path: string): string {
  return `${authority}/realms/${encodeURIComponent(realm)}/protocol/openid-connect/${path}`;
}

export async function login(): Promise<void> {
  const verifier = randomValue(48);
  const state = randomValue(16);
  const nonce = randomValue(16);
  const challenge = base64Url(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier)));
  sessionStorage.setItem('neighbourlink.pkce_verifier', verifier);
  sessionStorage.setItem('neighbourlink.oauth_state', state);
  sessionStorage.setItem('neighbourlink.oauth_nonce', nonce);
  const url = new URL(endpoint('auth'));
  url.search = new URLSearchParams({
    client_id: clientId,
    redirect_uri: redirectUri,
    response_type: 'code',
    scope: 'openid profile email',
    code_challenge: challenge,
    code_challenge_method: 'S256',
    state,
    nonce,
  }).toString();
  window.location.assign(url.toString());
}

export function completeLogin(): Promise<boolean> {
  if (!callbackInFlight) callbackInFlight = finishLogin().finally(() => { callbackInFlight = null; });
  return callbackInFlight;
}

async function finishLogin(): Promise<boolean> {
  const current = new URL(window.location.href);
  const code = current.searchParams.get('code');
  if (!code) {
    const error = current.searchParams.get('error');
    if (error) throw new Error(current.searchParams.get('error_description') ?? error);
    return false;
  }
  const state = current.searchParams.get('state');
  const expectedState = sessionStorage.getItem('neighbourlink.oauth_state');
  const verifier = sessionStorage.getItem('neighbourlink.pkce_verifier');
  if (!state || !expectedState || state !== expectedState || !verifier) {
    throw new Error('Sign-in verification failed. Please try again.');
  }
  const body = new URLSearchParams({
    grant_type: 'authorization_code',
    client_id: clientId,
    redirect_uri: redirectUri,
    code,
    code_verifier: verifier,
  });
  const response = await fetch(endpoint('token'), {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body,
  });
  if (!response.ok) throw new Error(`Sign-in failed (${response.status}).`);
  const tokens = await response.json() as { access_token: string; id_token?: string };
  if (!tokens.access_token || !tokens.id_token) throw new Error('Identity provider did not return the required tokens.');
  const expectedNonce = sessionStorage.getItem('neighbourlink.oauth_nonce');
  if (tokens.id_token && expectedNonce) {
    const idClaims = decodeJwtPayload(tokens.id_token) as { nonce?: string };
    if (idClaims.nonce !== expectedNonce) throw new Error('Sign-in nonce validation failed.')
  }
  sessionStorage.setItem(storageKey, tokens.access_token);
  if (tokens.id_token) sessionStorage.setItem('neighbourlink.id_token', tokens.id_token);
  ['neighbourlink.oauth_state', 'neighbourlink.pkce_verifier', 'neighbourlink.oauth_nonce'].forEach(key => sessionStorage.removeItem(key));
  window.history.replaceState({}, document.title, current.pathname);
  return true;
}

export function accessToken(): string | null {
  const token = sessionStorage.getItem(storageKey);
  if (!token) return null;
  try {
    const payload = decodeJwtPayload(token) as { exp?: number };
    if (payload.exp && payload.exp * 1000 <= Date.now()) {
      sessionStorage.removeItem(storageKey);
      return null;
    }
  } catch {
    sessionStorage.removeItem(storageKey);
    return null;
  }
  return token;
}

export type IdentityClaims = { sub?: string; preferred_username?: string; name?: string; email?: string; realm_access?: { roles?: string[] }; tenant_id?: string };
export function identity(): IdentityClaims | null {
  const token = accessToken();
  if (!token) return null;
  try { return decodeJwtPayload(token) as IdentityClaims; }
  catch { return null; }
}

export function logout(): void {
  sessionStorage.removeItem(storageKey);
  sessionStorage.removeItem('neighbourlink.id_token');
  const url = new URL(endpoint('logout'));
  url.search = new URLSearchParams({ client_id: clientId, post_logout_redirect_uri: redirectUri }).toString();
  window.location.assign(url.toString());
}
