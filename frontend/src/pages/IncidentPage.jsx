import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { STATUSES } from '../constants.js';
import { useAuth } from '../auth.jsx';
import { useLiveRefresh } from '../notifications.jsx';
import IncidentMap from '../components/IncidentMap.jsx';
import { ErrorNote, Loading, StatusLabel, categoryLabel, fmtDateTime, place, timeAgo } from '../components/ui.jsx';

const NEXT = {
  REPORTED: ['UNDER_VERIFICATION', 'ACKNOWLEDGED'], UNDER_VERIFICATION: ['ACKNOWLEDGED'], COMMUNITY_CONFIRMED: ['ACKNOWLEDGED'],
  SENT_TO_ORGANIZATION: ['UNDER_VERIFICATION', 'ACKNOWLEDGED'], ACKNOWLEDGED: ['IN_PROGRESS', 'RESOLVED'], IN_PROGRESS: ['RESOLVED'],
  REOPENED: ['ACKNOWLEDGED', 'IN_PROGRESS'], RESOLVED: [],
};

export default function IncidentPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const [d, setD] = useState(null);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const [busy, setBusy] = useState(false);
  const [note, setNote] = useState('');
  const [status, setStatus] = useState('');
  const [statusNote, setStatusNote] = useState('');
  const [techs, setTechs] = useState([]);
  const [tech, setTech] = useState('');
  const [reason, setReason] = useState('');

  const load = useCallback(() => api(`/incidents/${id}`).then((x) => { setD(x); setError(''); }).catch((e) => setError(e.message)), [id]);
  useEffect(() => { setD(null); load(); }, [load, user]);
  useLiveRefresh(load);

  useEffect(() => {
    if (d && d.viewer.canAdminister) api(`/organizations/${d.organizationId}/technicians`).then(setTechs).catch(() => {});
  }, [d && d.viewer.canAdminister, d && d.organizationId]);

  const act = async (fn, okMsg) => {
    setBusy(true); setError(''); setMsg('');
    try { const r = await fn(); if (r && r.summary) setD(r); else await load(); setMsg(okMsg); }
    catch (e) { setError(e.message); } finally { setBusy(false); }
  };

  if (!d) return error ? <ErrorNote error={error} onRetry={load} /> : <Loading label="Loading incident…" />;
  const s = d.summary, v = d.viewer, p = d.privateInfo;
  const options = NEXT[s.status] || [];
  const supporters = s.reportCount + s.confirmationCount;

  return (
    <div className="row g-4">
      <div className="col-lg-8">
        <p className="small mb-2"><Link to="/">← All incidents</Link></p>
        <div className="d-flex flex-wrap gap-2 align-items-center mb-2">
          <StatusLabel status={s.status} />
          <span className="small text-muted">{categoryLabel(s.category)} · Incident #{s.id} · reported {timeAgo(s.createdAt)}</span>
        </div>
        <h1 className="mb-2">{s.title}</h1>
        <p className="text-muted mb-3">{place(s)} · Handled by <strong className="text-body">{s.organizationName}</strong></p>
        <ErrorNote error={error} />
        {msg && <div className="alert alert-success py-2" role="status">{msg}</div>}
        <p style={{ maxWidth: '68ch', whiteSpace: 'pre-line' }}>{d.description}</p>
        {d.photoUrl && <img className="photo mb-3" src={d.photoUrl} alt="Evidence submitted by a citizen" />}

        <h2 className="mt-4">History</h2>
        <ul className="timeline mt-3">
          {[...d.timeline].reverse().map((t) => (
            <li key={t.id} className={t.kind.toLowerCase()}>
              <div className="small text-muted">{fmtDateTime(t.createdAt)} · {t.actorName}</div>
              {t.kind === 'STATUS' && <div><StatusLabel status={t.toStatus} /></div>}
              {t.message && <div style={{ maxWidth: '66ch' }}>{t.message}</div>}
            </li>
          ))}
        </ul>
      </div>

      <div className="col-lg-4 d-grid gap-3 align-content-start">
        <div className="panel">
          <div className="panel-body">
            <div className="serif" style={{ fontSize: '1.8rem', lineHeight: 1 }}>{supporters}</div>
            <div className="small text-muted mb-3">{supporters === 1 ? 'citizen affected' : 'citizens affected'}</div>
            {!v.authenticated && <p className="small mb-0"><Link to="/login" state={{ from: `/incidents/${id}` }}>Log in</Link> to confirm or follow.</p>}
            {v.authenticated && user.role === 'CITIZEN' && (
              <div className="d-grid gap-2">
                {v.reporter && <div className="small">You reported this incident.</div>}
                {v.confirmed && <div className="small">You confirmed this incident.</div>}
                {v.canConfirm && <button className="btn btn-primary" disabled={busy} onClick={() => act(() => api(`/incidents/${id}/confirm`, { method: 'POST', json: {} }), 'Confirmed.')}>Confirm</button>}
                {!v.canConfirm && !v.reporter && !v.confirmed && s.status !== 'RESOLVED' && <div className="small text-muted">Only residents of {s.governorate} can confirm.</div>}
                <button className="btn btn-outline-dark" disabled={busy} onClick={() => act(() => api(`/incidents/${id}/follow`, { method: v.following ? 'DELETE' : 'POST' }), v.following ? 'Unfollowed.' : 'Following.')}>
                  {v.following ? 'Unfollow' : 'Follow'}
                </button>
              </div>
            )}
          </div>
        </div>

        {v.canReopen && (
          <div className="panel"><div className="panel-body">
            <h3>Back again?</h3>
            <textarea className="form-control mb-2" rows={2} placeholder="What is wrong?" value={reason} onChange={(e) => setReason(e.target.value)} />
            <button className="btn btn-outline-dark" disabled={busy || !reason.trim()} onClick={() => act(() => api(`/incidents/${id}/reopen`, { method: 'POST', json: { reason } }), 'Reopened.')}>Reopen incident</button>
          </div></div>
        )}

        {p && (
          <div className="panel">
            <div className="panel-head"><h3 className="mb-0">Private details</h3><span className="small text-muted">Private</span></div>
            <div className="panel-body small">
              <div><strong>Street:</strong> {p.street || 'not provided'}</div>
              <div><strong>GPS:</strong> {p.latitude != null ? `${p.latitude}, ${p.longitude}` : 'not provided'}</div>
              <div><strong>Technician:</strong> {p.assignedTechnicianName || 'not assigned'}</div>
            </div>
          </div>
        )}

        {v.canManage && (
          <div className="panel">
            <div className="panel-head"><h3 className="mb-0">Respond</h3></div>
            <div className="panel-body d-grid gap-3">
              {v.canAdminister && options.includes('ACKNOWLEDGED') && (
                <button className="btn btn-primary" disabled={busy} onClick={() => act(() => api(`/incidents/${id}/acknowledge`, { method: 'POST', json: {} }), 'Acknowledged.')}>Acknowledge</button>
              )}
              {options.length > 0 && (
                <div>
                  <label className="form-label" htmlFor="ns">Change status</label>
                  <select id="ns" className="form-select mb-2" value={status} onChange={(e) => setStatus(e.target.value)}>
                    <option value="">Next status</option>
                    {options.filter((o) => v.canAdminister || o !== 'ACKNOWLEDGED').map((o) => <option key={o} value={o}>{STATUSES[o].label}</option>)}
                  </select>
                  <textarea className="form-control mb-2" rows={2} placeholder={status === 'RESOLVED' ? 'Resolution note (required)' : 'Note (optional)'} value={statusNote} onChange={(e) => setStatusNote(e.target.value)} />
                  <button className="btn btn-outline-dark" disabled={busy || !status || (status === 'RESOLVED' && !statusNote.trim())}
                    onClick={() => act(async () => { const r = await api(`/incidents/${id}/status`, { method: 'POST', json: { status, message: statusNote } }); setStatus(''); setStatusNote(''); return r; }, 'Updated.')}>Update status</button>
                </div>
              )}
              <div>
                <label className="form-label" htmlFor="up">Update</label>
                <textarea id="up" className="form-control mb-2" rows={2} placeholder="e.g. Crew on site." value={note} onChange={(e) => setNote(e.target.value)} />
                <button className="btn btn-outline-dark" disabled={busy || !note.trim()} onClick={() => act(async () => { const r = await api(`/incidents/${id}/updates`, { method: 'POST', json: { message: note } }); setNote(''); return r; }, 'Published.')}>Publish</button>
              </div>
              {v.canAdminister && (
                <div>
                  <label className="form-label" htmlFor="tc">Technician</label>
                  <select id="tc" className="form-select mb-2" value={tech} onChange={(e) => setTech(e.target.value)}>
                    <option value="">{techs.length ? 'Choose' : 'None available'}</option>
                    {techs.map((t) => <option key={t.userId} value={t.userId}>{t.fullName}</option>)}
                  </select>
                  <button className="btn btn-outline-dark" disabled={busy || !tech} onClick={() => {
                    const t = techs.find((x) => String(x.userId) === tech);
                    act(() => api(`/incidents/${id}/assign`, { method: 'POST', json: { technicianId: t.userId, technicianName: t.fullName } }), 'Assigned.');
                  }}>Assign</button>
                </div>
              )}
            </div>
          </div>
        )}

        <div className="panel">
          <div className="panel-head"><h3 className="mb-0">Map</h3><span className="small text-muted">{s.approximateLocation ? 'approx.' : 'rounded'}</span></div>
          <IncidentMap incidents={[s]} height={200} />
        </div>
      </div>
    </div>
  );
}
