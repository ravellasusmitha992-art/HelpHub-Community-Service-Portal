const key = 'hh';
const roles = new Set(['ADMIN','USER','DONOR','VOLUNTEER','NGO']);

export function validSession(value) {
  return Boolean(value && typeof value === 'object'
    && typeof value.token === 'string' && value.token.trim()
    && typeof value.fullName === 'string' && value.fullName.trim()
    && typeof value.email === 'string' && value.email.trim()
    && roles.has(value.role));
}

export function loadSession(storage = () => globalThis.localStorage) {
  try {
    const value = JSON.parse(storage().getItem(key));
    return validSession(value) ? value : null;
  } catch {
    return null;
  }
}

export function saveSession(value, storage = () => globalThis.localStorage) {
  if (!validSession(value)) throw new Error('The server returned an invalid login response.');
  const {token,fullName,email,role} = value;
  try { storage().setItem(key,JSON.stringify({token,fullName,email,role})); }
  catch { /* Login remains usable when browser storage is unavailable. */ }
}

export function clearSession(storage = () => globalThis.localStorage) {
  try { storage().removeItem(key); }
  catch { /* Always allow the in-memory session to end. */ }
}
