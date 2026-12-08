import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, loadMeta } from '../api.js';
import { CATEGORIES, STATUSES } from '../constants.js';
import IncidentMap from '../components/IncidentMap.jsx';
import { Empty, ErrorNote, Loading, StatusLabel, categoryLabel, fmtHours, place, timeAgo } from '../components/ui.jsx';

const PAGE = 12;

export default function PublicDashboard() {
  const nav = useNavigate();
  const [meta, setMeta] = useState(null);
  const [stats, setStats] = useState(null);
  const [filters, setFilters] = useState({ category: '', governorate: '', status: '', q: '' });
  const [items, setItems] = useState(null);
  const [visible, setVisible] = useState(PAGE);
  const [error, setError] = useState('');

  useEffect(() => { loadMeta().then(setMeta).catch((e) => setError(e.message)); }, []);
  const loadStats = useCallback(() => api('/incidents/stats').then(setStats).catch(() => {}), []);
  useEffect(() => { loadStats(); const t = setInterval(() => { if (!document.hidden) loadStats(); }, 60000); return () => clearInterval(t); }, [loadStats]);

  const qs = useMemo(() => {
    const p = new URLSearchParams({ size: '100' });
    Object.entries(filters).forEach(([k, v]) => v && p.set(k, v));
    return p.toString();
  }, [filters]);

  const load = useCallback(() => api('/incidents?' + qs).then((r) => { setItems(r.items); setError(''); }).catch((e) => setError(e.message)), [qs]);
  useEffect(() => {
    setVisible(PAGE);
    const t = setTimeout(load, filters.q ? 300 : 0);
    return () => clearTimeout(t);
  }, [load, filters.q]);
  useEffect(() => { const t = setInterval(() => { if (!document.hidden) load(); }, 60000); return () => clearInterval(t); }, [load]);

  const set = (k, v) => setFilters((f) => ({ ...f, [k]: v }));
  const maxGov = stats && stats.byGovernorate.length ? stats.byGovernorate[0].count : 1;
  const hasFilter = Object.values(filters).some(Boolean);

  return (
    <>
      <section className="mb-4">
        <div className="row g-4 align-items-end">
          <div className="col-lg-6">
            <h1 className="mb-2">Tunisia's infrastructure, in public view.</h1>
            <p className="text-muted mb-0">Reports and responses, in one record.</p>
          </div>
          <div className="col-lg-6">
            <div className="stat-strip">
              <div><div className="v">{stats ? stats.open : '–'}</div><div className="l">open</div></div>
              <div><div className="v">{stats ? stats.resolved : '–'}</div><div className="l">resolved</div></div>
              <div><div className="v">{stats ? fmtHours(stats.avgAcknowledgeHours) : '–'}</div><div className="l">first response</div></div>
              <div><div className="v">{stats ? fmtHours(stats.avgResolutionHours) : '–'}</div><div className="l">to resolve</div></div>
            </div>
          </div>
        </div>
      </section>

      <ErrorNote error={error} onRetry={load} />

      <div className="row g-4">
        <div className="col-lg-7">
          <div className="panel">
            <div className="filters">
              <input className="form-control form-control-sm" style={{ maxWidth: 200 }} placeholder="Search" value={filters.q} onChange={(e) => set('q', e.target.value)} aria-label="Search" />
              <select className="form-select form-select-sm" style={{ maxWidth: 170 }} value={filters.governorate} onChange={(e) => set('governorate', e.target.value)} aria-label="Governorate">
                <option value="">All governorates</option>
                {meta && meta.governorates.map((g) => <option key={g.name}>{g.name}</option>)}
              </select>
              <select className="form-select form-select-sm" style={{ maxWidth: 190 }} value={filters.status} onChange={(e) => set('status', e.target.value)} aria-label="Status">
                <option value="">Any status</option>
                {Object.entries(STATUSES).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
              </select>
              <div className="d-flex flex-wrap gap-1 w-100">
                <button className={`chip ${!filters.category ? 'on' : ''}`} onClick={() => set('category', '')}>All</button>
                {Object.entries(CATEGORIES).map(([k, v]) => (
                  <button key={k} className={`chip ${filters.category === k ? 'on' : ''}`} onClick={() => set('category', k)}>{v.label}</button>
                ))}
                {hasFilter && <button className="btn btn-link btn-sm ms-auto p-0" onClick={() => setFilters({ category: '', governorate: '', status: '', q: '' })}>Clear filters</button>}
              </div>
            </div>
            {items === null && !error && <Loading label="Loading incidents…" />}
            {items && items.length === 0 && (
              <Empty title={hasFilter ? 'No match' : 'No incidents yet'}>
                {hasFilter ? 'Try fewer filters.' : <Link to="/report">Report the first one</Link>}
              </Empty>
            )}
            {items && items.slice(0, visible).map((i) => (
              <Link to={`/incidents/${i.id}`} className="feed-row" key={i.id}>
                <span className="t">{i.title}</span>
                <span><StatusLabel status={i.status} /></span>
                <span className="m">{categoryLabel(i.category)} · {[i.neighborhood, i.governorate].filter(Boolean).join(', ')} · {timeAgo(i.createdAt)} · {i.reportCount + i.confirmationCount} affected</span>
              </Link>
            ))}
            {items && items.length > visible && (
              <div className="p-3 text-center"><button className="btn btn-outline-dark btn-sm" onClick={() => setVisible(visible + PAGE)}>Show more</button></div>
            )}
          </div>
        </div>

        <div className="col-lg-5">
          <div className="sticky-col d-grid gap-3">
            <div className="panel">
              <div className="panel-head"><h3 className="mb-0">Map</h3></div>
              <IncidentMap incidents={items || []} onSelect={(i) => nav(`/incidents/${i.id}`)} height={300} />
            </div>
            {stats && stats.byGovernorate.length > 0 && (
              <div className="panel">
                <div className="panel-head"><h3 className="mb-0">By governorate</h3></div>
                <div className="panel-body">
                  {stats.byGovernorate.slice(0, 6).map((g) => (
                    <button className="bar-row" key={g.name} onClick={() => set('governorate', g.name)} title={`Filter by ${g.name}`}>
                      <span>{g.name}</span><span><div className="bar" style={{ width: `${(g.count / maxGov) * 100}%` }} /></span><span className="text-end">{g.count}</span>
                    </button>
                  ))}
                </div>
              </div>
            )}
            {stats && stats.byOrganization.length > 0 && (
              <div className="panel">
                <div className="panel-head"><h3 className="mb-0">Organizations</h3></div>
                <div className="panel-body pt-2" style={{ overflowX: 'auto' }}>
                  <table className="table-civic">
                    <thead><tr><th>Organization</th><th>Open</th><th>Resolved</th><th>Response</th></tr></thead>
                    <tbody>
                      {stats.byOrganization.map((o) => (
                        <tr key={o.name}><td>{o.name}</td><td>{o.open}</td><td>{o.resolved}</td><td>{fmtHours(o.avgAcknowledgeHours)}</td></tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </>
  );
}
