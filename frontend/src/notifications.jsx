import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api } from './api.js';
import { useAuth } from './auth.jsx';

const Ctx = createContext(null);
export const useNotifications = () => useContext(Ctx);

export function NotificationsProvider({ children }) {
  const { token } = useAuth();
  const [items, setItems] = useState([]);
  const [toast, setToast] = useState(null);
  const [live, setLive] = useState(false);

  useEffect(() => {
    if (!token) { setItems([]); setLive(false); return undefined; }
    api('/notifications').then(setItems).catch(() => {});
    const es = new EventSource('/api/notifications/stream?token=' + encodeURIComponent(token));
    es.onopen = () => setLive(true);
    es.onerror = () => setLive(false);
    es.addEventListener('notification', (e) => {
      const n = JSON.parse(e.data);
      setItems((prev) => (prev.some((x) => x.id === n.id) ? prev : [n, ...prev].slice(0, 50)));
      setToast(n);
      window.dispatchEvent(new CustomEvent('fmc:notification', { detail: n }));
    });
    return () => es.close();
  }, [token]);

  useEffect(() => {
    if (!toast) return undefined;
    const t = setTimeout(() => setToast(null), 7000);
    return () => clearTimeout(t);
  }, [toast]);

  const markRead = useCallback(async (id) => {
    setItems((p) => p.map((x) => (x.id === id ? { ...x, read: true } : x)));
    try { await api(`/notifications/${id}/read`, { method: 'POST' }); } catch { }
  }, []);
  const markAll = useCallback(async () => {
    setItems((p) => p.map((x) => ({ ...x, read: true })));
    try { await api('/notifications/read-all', { method: 'POST' }); } catch { }
  }, []);

  const value = useMemo(() => ({ items, unread: items.filter((x) => !x.read).length, live, toast, dismiss: () => setToast(null), markRead, markAll }),
    [items, live, toast, markRead, markAll]);
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useLiveRefresh(fn) {
  useEffect(() => {
    let timer;
    const h = () => { clearTimeout(timer); timer = setTimeout(fn, 800); };
    window.addEventListener('fmc:notification', h);
    return () => { window.removeEventListener('fmc:notification', h); clearTimeout(timer); };
  }, [fn]);
}
