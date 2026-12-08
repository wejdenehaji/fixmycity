import { useState } from 'react';
import { Link, NavLink, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { isOrgRole, useAuth } from './auth.jsx';
import { useNotifications } from './notifications.jsx';
import { timeAgo } from './components/ui.jsx';
import PublicDashboard from './pages/PublicDashboard.jsx';
import ReportPage from './pages/ReportPage.jsx';
import IncidentPage from './pages/IncidentPage.jsx';
import CitizenDashboard from './pages/CitizenDashboard.jsx';
import OrgDashboard from './pages/OrgDashboard.jsx';
import AuthPage from './pages/AuthPage.jsx';

function Protected({ children, roles }) {
  const { user } = useAuth();
  const loc = useLocation();
  if (!user) return <Navigate to="/login" state={{ from: loc.pathname }} replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/dashboard" replace />;
  return children;
}

function Bell() {
  const { items, unread, live, markRead, markAll } = useNotifications();
  const [open, setOpen] = useState(false);
  const nav = useNavigate();
  const go = (n) => {
    markRead(n.id); setOpen(false);
    nav(n.type === 'DUPLICATE_SUGGESTED' || !n.incidentId ? '/dashboard' : `/incidents/${n.incidentId}`);
  };
  return (
    <div className="position-relative">
      <button className="bell" onClick={() => setOpen(!open)} aria-expanded={open} aria-label={`Notifications, ${unread} unread`}>
        Notifications{unread > 0 && <span className="bell-count">{unread}</span>}
        <span className={`live-dot ${live ? 'on' : ''}`} title={live ? 'Live updates connected' : 'Reconnecting…'} />
      </button>
      {open && (
        <div className="bell-panel" role="dialog" aria-label="Notifications">
          <div className="d-flex justify-content-between align-items-center px-3 py-2 border-bottom">
            <strong>Notifications</strong>
            <button className="btn btn-link btn-sm p-0" onClick={markAll} disabled={!unread}>Mark all as read</button>
          </div>
          {items.length === 0 && <p className="p-3 mb-0 text-muted">No notifications yet.</p>}
          <ul className="list-unstyled mb-0">
            {items.slice(0, 12).map((n) => (
              <li key={n.id}>
                <button className={`bell-item ${n.read ? '' : 'unread'}`} onClick={() => go(n)}>
                  <span className="fw-semibold">{n.title}</span>
                  <span className="d-block small">{n.message}</span>
                  <span className="d-block small text-muted">{timeAgo(n.createdAt)}</span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}

function Toast() {
  const { toast, dismiss } = useNotifications();
  const nav = useNavigate();
  if (!toast) return null;
  return (
    <div className="toast-live" role="status">
      <button className="btn-close float-end" onClick={dismiss} aria-label="Dismiss" />
      <div className="fw-semibold">{toast.title}</div>
      <div className="small mb-2">{toast.message}</div>
      <button className="btn btn-sm btn-primary" onClick={() => { dismiss(); nav(toast.type === 'DUPLICATE_SUGGESTED' || !toast.incidentId ? '/dashboard' : `/incidents/${toast.incidentId}`); }}>
        {toast.type === 'DUPLICATE_SUGGESTED' ? 'Review' : 'View incident'}
      </button>
    </div>
  );
}

export default function App() {
  const { user, logout } = useAuth();
  const nav = useNavigate();
  const isOrg = isOrgRole(user);
  return (
    <>
      <header className="site-header">
        <div className="container d-flex align-items-center flex-wrap gap-3">
          <Link to="/" className="brand">FixMyCity<span>Tunisia</span></Link>
          <nav className="d-flex gap-3 flex-grow-1">
            <NavLink to="/" end>Incidents</NavLink>
            {(!user || user.role === 'CITIZEN') && <NavLink to="/report">Report</NavLink>}
            {user && <NavLink to="/dashboard">{isOrg ? 'Organization desk' : 'My reports'}</NavLink>}
          </nav>
          <div className="d-flex align-items-center gap-3">
            {user ? (
              <>
                <Bell />
                <span className="small d-none d-md-inline text-muted">{user.fullName}</span>
                <button className="btn btn-sm btn-outline-dark" onClick={() => { logout(); nav('/'); }}>Log out</button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn btn-sm btn-outline-dark">Log in</Link>
                <Link to="/register" className="btn btn-sm btn-primary">Create account</Link>
              </>
            )}
          </div>
        </div>
      </header>
      <main className="container py-4">
        <Routes>
          <Route path="/" element={<PublicDashboard />} />
          <Route path="/incidents/:id" element={<IncidentPage />} />
          <Route path="/report" element={<Protected roles={['CITIZEN']}><ReportPage /></Protected>} />
          <Route path="/dashboard" element={<Protected>{isOrg ? <OrgDashboard /> : <CitizenDashboard />}</Protected>} />
          <Route path="/login" element={<AuthPage mode="login" />} />
          <Route path="/register" element={<AuthPage mode="register" />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      <footer className="site-footer">
        <div className="container small text-muted">Reports and responses are public. Exact addresses stay private.</div>
      </footer>
      <Toast />
    </>
  );
}
