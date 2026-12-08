import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { api } from '../api.js';
import { useNotifications, useLiveRefresh } from '../notifications.jsx';
import { Empty, ErrorNote, Loading, StatusLabel, categoryLabel, place, timeAgo } from '../components/ui.jsx';

const ROLE = { REPORTER: 'You reported', CONFIRMER: 'You confirmed', FOLLOWER: 'You follow' };
const PROCESSING = { SUBMITTED: 'Being processed', PENDING_ASSOCIATION: 'Waiting for your decision', LINKED: 'Published' };

export default function CitizenDashboard() {
  const loc = useLocation();
  const { items: notes, markRead } = useNotifications();
  const [reports, setReports] = useState(null);
  const [mine, setMine] = useState(null);
  const [suggestions, setSuggestions] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    try {
      const [r, m, s] = await Promise.all([api('/reports/mine'), api('/incidents/mine'), api('/incidents/suggestions/mine')]);
      setReports(r); setMine(m); setSuggestions(s); setError('');
    } catch (e) { setError(e.message); }
  }, []);
  useEffect(() => { load(); }, [load]);
  useLiveRefresh(load);

  const decide = async (s, accept) => {
    setBusy(true);
    try { await api(`/incidents/suggestions/${s.id}/${accept ? 'accept' : 'reject'}`, { method: 'POST' }); await load(); }
    catch (e) { setError(e.message); } finally { setBusy(false); }
  };

  return (
    <>
      <div className="d-flex justify-content-between align-items-end flex-wrap gap-2 mb-3">
        <h1 className="mb-0">My reports</h1>
        <Link to="/report" className="btn btn-primary">New report</Link>
      </div>
      {loc.state && loc.state.justReported && (
        <div className="alert alert-success" role="status">Report sent. You will be notified when it is public.</div>
      )}
      <ErrorNote error={error} onRetry={load} />

      {suggestions.length > 0 && (
        <section className="panel mb-4" style={{ borderLeft: '4px solid #8a6200' }}>
          <div className="panel-head"><h2 className="mb-0">Same problem?</h2></div>
          {suggestions.map((s) => (
            <div key={s.id} className="panel-body border-bottom">
              <p className="mb-2">“{s.reportTitle}” looks like <Link to={`/incidents/${s.candidateIncidentId}`}>#{s.candidateIncidentId} {s.candidateTitle}</Link>.</p>
              <div className="d-flex gap-2">
                <button className="btn btn-primary btn-sm" disabled={busy} onClick={() => decide(s, true)}>Same problem</button>
                <button className="btn btn-outline-dark btn-sm" disabled={busy} onClick={() => decide(s, false)}>Publish separately</button>
              </div>
            </div>
          ))}
        </section>
      )}

      <div className="row g-4">
        <div className="col-lg-7">
          <section className="panel mb-4">
            <div className="panel-head"><h2 className="mb-0">Submitted</h2></div>
            {reports === null && <Loading />}
            {reports && reports.length === 0 && <Empty title="No reports yet"><Link to="/report">Report a problem</Link></Empty>}
            {reports && reports.map((r) => (
              <div key={r.id} className="feed-row">
                <span className="t">{r.title}</span>
                <span className="small fw-semibold">{PROCESSING[r.status]}</span>
                <span className="m">{categoryLabel(r.category)} · {place(r)} · {timeAgo(r.createdAt)}{r.incidentId && <> · <Link to={`/incidents/${r.incidentId}`}>Open incident #{r.incidentId}</Link></>}</span>
              </div>
            ))}
          </section>
          <section className="panel">
            <div className="panel-head"><h2 className="mb-0">Following</h2></div>
            {mine === null && <Loading />}
            {mine && mine.length === 0 && <Empty title="Nothing followed" />}
            {mine && mine.map((m) => (
              <Link key={m.summary.id} to={`/incidents/${m.summary.id}`} className="feed-row">
                <span className="t">{m.summary.title}</span><StatusLabel status={m.summary.status} />
                <span className="m">{m.roles.map((r) => ROLE[r]).join(', ')} · updated {timeAgo(m.summary.updatedAt)}</span>
              </Link>
            ))}
          </section>
        </div>
        <div className="col-lg-5">
          <section className="panel sticky-col">
            <div className="panel-head"><h2 className="mb-0">Notifications</h2></div>
            {notes.length === 0 && <Empty title="No notifications" />}
            {notes.slice(0, 10).map((n) => (
              <Link key={n.id} to={n.type === 'DUPLICATE_SUGGESTED' || !n.incidentId ? '/dashboard' : `/incidents/${n.incidentId}`} onClick={() => markRead(n.id)}
                className="feed-row" style={n.read ? undefined : { background: 'var(--accent-tint)' }}>
                <span className="t" style={{ fontSize: '.95rem' }}>{n.title}</span><span className="small text-muted">{timeAgo(n.createdAt)}</span>
                <span className="m">{n.message}</span>
              </Link>
            ))}
          </section>
        </div>
      </div>
    </>
  );
}
