const TOKEN_KEY = 'fmc_token';
export const getToken = () => localStorage.getItem(TOKEN_KEY);

export async function api(path, { method = 'GET', json, form } = {}) {
  const headers = {};
  const token = getToken();
  if (token) headers.Authorization = 'Bearer ' + token;
  let body;
  if (json !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(json); }
  else if (form) body = form;
  let res;
  try { res = await fetch('/api' + path, { method, headers, body }); }
  catch { throw new Error('Cannot reach the server. Check that the gateway is running.'); }
  if (res.status === 204) return null;
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { }
  if (!res.ok) {
    if (res.status === 401 && token) window.dispatchEvent(new Event('fmc:logout'));
    const err = new Error((data && (data.message || data.error)) || `Request failed (${res.status})`);
    err.status = res.status;
    throw err;
  }
  return data;
}

let metaPromise;
export const loadMeta = () => (metaPromise ||= api('/incidents/meta').catch((e) => { metaPromise = null; throw e; }));
