import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { useLiveRefresh } from '../notifications.jsx';
import { Empty, ErrorNote, Loading, StatusLabel, categoryLabel, fmtHours, place, timeAgo } from '../components/ui.jsx';

const TABS = [
  { key: 'new', label: 'Needs action', test: (s) => ['REPORTED', 'UNDER_VERIFICATION', 'COMMUNITY_CONFIRMED', 'SENT_TO_ORGANIZATION', 'REOPENED'].includes(s) },
  { key: 'ack', label: 'Acknowledged', test: (s) => s === 'ACKNOWLEDGED' },
  { key: 'prog', label: 'In progress', test: (s) => s === 'IN_PROGRESS' },
  { key: 'done', label: 'Resolved', test: (s) => s === 'RESOLVED' },
  { key: 'all', label: 'All', test: () => true },
];

export default function OrgDashboard() {
  const { user } = useAuth();
  const [org, setOrg] = useState(null);
  const [rows, setRows] = useState(null);
  const [stats, setStats] = useState(null);
  const [tab, setTab] = useState('new');
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    try {
      const [r, s] = await Promise.all([api('/incidents/org/mine'), api('/incidents/org/stats')]);
      setRows(r); setStats(s); setError('');
    } catch (e) { setError(e.message); }
  }, []);
  useEffect(() => { api('/organizations/me').then(setOrg).catch(() => {}); load(); }, [load]);
  useLiveRefresh(load);

  const counts = useMemo(() => Object.fromEntries(TABS.map((t) => [t.key, rows ? rows.filter((r) => t.test(r.summary.status)).length : 0])), [rows]);
  const shown = rows ? rows.filter((r) => TABS.find((t) => t.key === tab).test(r.summary.status)) : null;
  const canAck = user.role === 'ORGANIZATION_ADMIN' || user.role === 'PLATFORM_ADMIN';
  const ackable = (s) => ['REPORTED', 'UNDER_VERIFICATION', 'COMMUNITY_CONFIRMED', 'SENT_TO_ORGANIZATION', 'REOPENED'].includes(s);

  const acknowledge = async (id) => {
    setBusyId(id);
    try { await api(`/incidents/${id}/acknowledge`, { method: 'POST', json: {} }); await load(); }
    catch (e) { setError(e.message); } finally { setBusyId(null); }
  };

  return (
    <>
      <h1 className="mb-1">{org ? org.name : 'Organization desk'}</h1>
      <p className="text-muted">{user.role === 'TECHNICIAN' ? 'Assigned to you' : 'Your incidents. Updates are public.'}</p>
      <ErrorNote error={error} onRetry={load} />

      {stats && (
        <div className="stat-strip mb-4">
          <div><div className="v">{stats.open}</div><div className="l">open</div></div>
          <div><div className="v">{stats.resolved}</div><div className="l">resolved</div></div>
          <div><div className="v">{fmtHours(stats.avgAcknowledgeHours)}</div><div className="l">first response</div></div>
          <div><div className="v">{fmtHours(stats.avgResolutionHours)}</div><div className="l">to resolve</div></div>
        </div>
      )}

      <div className="tabs mb-3" role="tablist">
        {TABS.map((t) => <button key={t.key} role="tab" aria-selected={tab === t.key} className={tab === t.key ? 'on' : ''} onClick={() => setTab(t.key)}>{t.label} ({counts[t.key]})</button>)}
      </div>

      <div className="panel" style={{ overflowX: 'auto' }}>
        {shown === null && !error && <Loading />}
        {shown && shown.length === 0 && <Empty title="Nothing here" />}
        {shown && shown.length > 0 && (
          <table className="table-civic">
            <thead><tr><th>Status</th><th>Incident</th><th>Affected</th><th>Technician</th><th>Reported</th><th /></tr></thead>
            <tbody>
              {shown.map((r) => (
                <tr key={r.summary.id}>
                  <td><StatusLabel status={r.summary.status} /></td>
                  <td><Link to={`/incidents/${r.summary.id}`} className="fw-semibold">{r.summary.title}</Link>
                    <div className="small text-muted">{categoryLabel(r.summary.category)} · {place(r.summary)}{r.street ? ` · ${r.street}` : ''}</div></td>
                  <td>{r.summary.reportCount + r.summary.confirmationCount}</td>
                  <td>{r.assignedTechnicianName || <span className="text-muted">none</span>}</td>
                  <td>{timeAgo(r.summary.createdAt)}</td>
                  <td className="text-end">
                    {canAck && ackable(r.summary.status)
                      ? <button className="btn btn-primary btn-sm" disabled={busyId === r.summary.id} onClick={() => acknowledge(r.summary.id)}>Acknowledge</button>
                      : <Link className="btn btn-outline-dark btn-sm" to={`/incidents/${r.summary.id}`}>Open</Link>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}
