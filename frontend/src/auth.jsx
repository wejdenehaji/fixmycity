import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api } from './api.js';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }) {
  const [state, setState] = useState(() => {
    try { return { token: localStorage.getItem('fmc_token'), user: JSON.parse(localStorage.getItem('fmc_user') || 'null') }; }
    catch { return { token: null, user: null }; }
  });

  const store = (res) => {
    localStorage.setItem('fmc_token', res.token);
    localStorage.setItem('fmc_user', JSON.stringify(res.user));
    setState({ token: res.token, user: res.user });
    return res.user;
  };
  const login = useCallback(async (email, password) => store(await api('/auth/login', { method: 'POST', json: { email, password } })), []);
  const register = useCallback(async (payload) => store(await api('/auth/register', { method: 'POST', json: payload })), []);
  const logout = useCallback(() => {
    localStorage.removeItem('fmc_token'); localStorage.removeItem('fmc_user');
    setState({ token: null, user: null });
  }, []);

  useEffect(() => {
    window.addEventListener('fmc:logout', logout);
    return () => window.removeEventListener('fmc:logout', logout);
  }, [logout]);

  const value = useMemo(() => ({ ...state, login, register, logout }), [state, login, register, logout]);
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export const isOrgRole = (u) => u && ['ORGANIZATION_ADMIN', 'TECHNICIAN', 'PLATFORM_ADMIN'].includes(u.role);
