import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { loadMeta } from '../api.js';
import { useAuth } from '../auth.jsx';
import { ErrorNote } from '../components/ui.jsx';

const DEMO = [
  ['citizen1@demo.tn', 'Citizen: Amine Trabelsi (Tunis)'],
  ['citizen2@demo.tn', 'Citizen: Sarra Mejri (Tunis)'],
  ['tt.admin@demo.tn', 'Tunisie Telecom administrator'],
  ['tt.tech@demo.tn', 'Tunisie Telecom technician'],
  ['steg.admin@demo.tn', 'STEG administrator'],
  ['admin@demo.tn', 'Platform administrator'],
];

export default function AuthPage({ mode }) {
  const { login, register } = useAuth();
  const nav = useNavigate();
  const loc = useLocation();
  const [meta, setMeta] = useState(null);
  const [form, setForm] = useState({ fullName: '', email: '', password: '', governorate: 'Tunis' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const isLogin = mode === 'login';

  useEffect(() => { setError(''); }, [mode]);
  useEffect(() => { loadMeta().then(setMeta).catch(() => {}); }, []);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setError('');
    try {
      const user = isLogin ? await login(form.email, form.password) : await register(form);
      nav((loc.state && loc.state.from) || (user.role === 'CITIZEN' ? '/dashboard' : '/dashboard'), { replace: true });
    } catch (err) { setError(err.message); } finally { setBusy(false); }
  };

  return (
    <div className="row g-5">
      <div className="col-lg-6">
        <h1>{isLogin ? 'Log in' : 'Create an account'}</h1>
        <p className="text-muted">{isLogin ? 'Welcome back.' : 'Report problems and follow the response.'}</p>
        <ErrorNote error={error} />
        <form onSubmit={submit} className="d-grid gap-3" style={{ maxWidth: 420 }}>
          {!isLogin && (
            <div><label className="form-label" htmlFor="fn">Full name</label><input id="fn" className="form-control" required value={form.fullName} onChange={set('fullName')} autoComplete="name" /></div>
          )}
          <div><label className="form-label" htmlFor="em">Email</label><input id="em" type="email" className="form-control" required value={form.email} onChange={set('email')} autoComplete="email" /></div>
          <div>
            <label className="form-label" htmlFor="pw">Password</label>
            <input id="pw" type="password" className="form-control" required minLength={isLogin ? 1 : 8} value={form.password} onChange={set('password')} autoComplete={isLogin ? 'current-password' : 'new-password'} />
            {!isLogin && <div className="form-text">8 characters minimum.</div>}
          </div>
          {!isLogin && (
            <div>
              <label className="form-label" htmlFor="gv">Governorate</label>
              <select id="gv" className="form-select" value={form.governorate} onChange={set('governorate')}>
                {(meta ? meta.governorates : [{ name: 'Tunis' }]).map((g) => <option key={g.name}>{g.name}</option>)}
              </select>
            </div>
          )}
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Please wait…' : isLogin ? 'Log in' : 'Create account'}</button>
          <div className="small">
            {isLogin ? <>New here? <Link to="/register">Create an account</Link></> : <>Already registered? <Link to="/login">Log in</Link></>}
          </div>
        </form>
      </div>
      {isLogin && (
        <div className="col-lg-5">
          <div className="panel">
            <div className="panel-head"><h3 className="mb-0">Demo accounts</h3><span className="small text-muted">password: Demo1234!</span></div>
            <div className="panel-body d-grid gap-2">
              {DEMO.map(([email, label]) => (
                <button key={email} type="button" className="demo-btn" onClick={() => setForm({ ...form, email, password: 'Demo1234!' })}>
                  <strong>{label}</strong><br /><span className="text-muted">{email}</span>
                </button>
              ))}
              
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
