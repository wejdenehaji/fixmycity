import { CATEGORIES, STATUSES } from '../constants.js';

export function StatusLabel({ status }) {
  const s = STATUSES[status] || { label: status, color: '#5b6670' };
  return (
    <span className="status-label" style={{ '--c': s.color }}>
      <i aria-hidden="true" />{s.label}
    </span>
  );
}

export const categoryLabel = (c) => (CATEGORIES[c] ? CATEGORIES[c].label : c);

export function timeAgo(iso) {
  if (!iso) return '';
  const s = Math.max(1, Math.floor((Date.now() - new Date(iso).getTime()) / 1000));
  if (s < 60) return 'just now';
  const m = Math.floor(s / 60); if (m < 60) return `${m} min ago`;
  const h = Math.floor(m / 60); if (h < 24) return `${h} h ago`;
  const d = Math.floor(h / 24); if (d < 30) return `${d} day${d > 1 ? 's' : ''} ago`;
  return new Date(iso).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
}

export const fmtDateTime = (iso) =>
  new Date(iso).toLocaleString('en-GB', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

export function fmtHours(h) {
  if (h === null || h === undefined) return 'n/a';
  if (h < 1) return `${Math.round(h * 60)} min`;
  if (h < 48) return `${h.toFixed(h < 10 ? 1 : 0)} h`;
  return `${(h / 24).toFixed(1)} days`;
}

export const place = (i) => [i.neighborhood, i.delegation, i.governorate].filter(Boolean).join(', ');

export function Loading({ label = 'Loading…' }) {
  return (
    <div className="state" role="status">
      <div className="spinner-border spinner-border-sm" aria-hidden="true" /> <span>{label}</span>
    </div>
  );
}

export function Empty({ title, children }) {
  return (
    <div className="state empty">
      <strong>{title}</strong>
      {children && <p className="mb-0">{children}</p>}
    </div>
  );
}

export function ErrorNote({ error, onRetry }) {
  if (!error) return null;
  return (
    <div className="alert alert-danger d-flex justify-content-between align-items-center" role="alert">
      <span>{error}</span>
      {onRetry && <button className="btn btn-sm btn-outline-danger" onClick={onRetry}>Try again</button>}
    </div>
  );
}
