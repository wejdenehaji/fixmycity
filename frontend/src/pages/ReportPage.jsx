import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, loadMeta } from '../api.js';
import { CATEGORIES } from '../constants.js';
import LocationPicker from '../components/LocationPicker.jsx';
import { ErrorNote, StatusLabel, timeAgo } from '../components/ui.jsx';
import { useAuth } from '../auth.jsx';

export default function ReportPage() {
  const { user } = useAuth();
  const nav = useNavigate();
  const [meta, setMeta] = useState(null);
  const [f, setF] = useState({ category: '', title: '', description: '', governorate: user.governorate || 'Tunis', delegation: '', neighborhood: '', street: '' });
  const [pos, setPos] = useState(null);
  const [photo, setPhoto] = useState(null);
  const [similar, setSimilar] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [showMap, setShowMap] = useState(false);

  useEffect(() => { loadMeta().then(setMeta).catch((e) => setError(e.message)); }, []);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const center = useMemo(() => meta && meta.governorates.find((g) => g.name === f.governorate), [meta, f.governorate]);
  const preview = useMemo(() => (photo ? URL.createObjectURL(photo) : null), [photo]);

  useEffect(() => {
    if (!f.category || !f.governorate) { setSimilar([]); return; }
    api(`/incidents?category=${f.category}&governorate=${encodeURIComponent(f.governorate)}&size=20`)
      .then((r) => setSimilar(r.items.filter((i) => i.status !== 'RESOLVED').slice(0, 3))).catch(() => {});
  }, [f.category, f.governorate]);

  const useMyLocation = () => {
    if (!navigator.geolocation) { setError('Geolocation not supported. Click the map.'); return; }
    navigator.geolocation.getCurrentPosition(
      (p) => { setPos({ lat: +p.coords.latitude.toFixed(6), lng: +p.coords.longitude.toFixed(6) }); setShowMap(true); },
      () => setError('Position unavailable. Click the map.'), { timeout: 8000 });
  };

  const onPhoto = (e) => {
    const file = e.target.files[0];
    if (file && file.size > 5 * 1024 * 1024) { setError('Photo is over 5 MB.'); e.target.value = ''; return; }
    setError(''); setPhoto(file || null);
  };

  const submit = async (e) => {
    e.preventDefault();
    if (!f.category) { setError('Choose a category.'); return; }
    setBusy(true); setError('');
    try {
      const fd = new FormData();
      Object.entries(f).forEach(([k, v]) => v && fd.append(k, v));
      if (pos) { fd.append('latitude', pos.lat); fd.append('longitude', pos.lng); }
      if (photo) fd.append('photo', photo);
      await api('/reports', { method: 'POST', form: fd });
      nav('/dashboard', { state: { justReported: true } });
    } catch (err) { setError(err.message); setBusy(false); }
  };

  return (
    <div style={{ maxWidth: 720, margin: '0 auto' }}>
      <h1 className="mb-3">Report a problem</h1>
      <ErrorNote error={error} />
      <form onSubmit={submit} className="d-grid gap-3">
        <div className="d-flex flex-wrap gap-2" role="radiogroup" aria-label="Category">
          {Object.entries(CATEGORIES).map(([k, v]) => (
            <label key={k} className={`chip choice-chip ${f.category === k ? 'on' : ''}`}>
              <input type="radio" name="category" hidden checked={f.category === k} onChange={() => setF({ ...f, category: k })} />{v.label}
            </label>
          ))}
        </div>

        {similar.length > 0 && (
          <div className="panel">
            <div className="panel-head py-2"><strong className="small">Already reported nearby</strong></div>
            {similar.map((i) => (
              <Link key={i.id} to={`/incidents/${i.id}`} className="feed-row py-2" target="_blank">
                <span className="t" style={{ fontSize: '.95rem' }}>{i.title}</span><StatusLabel status={i.status} />
                <span className="m">{timeAgo(i.createdAt)}</span>
              </Link>
            ))}
          </div>
        )}

        <input className="form-control" required minLength={5} maxLength={140} value={f.title} onChange={set('title')} placeholder="Title" aria-label="Title" />
        <textarea className="form-control" rows={3} required minLength={10} maxLength={2000} value={f.description} onChange={set('description')} placeholder="What is happening?" aria-label="Description" />

        <div className="row g-2">
          <div className="col-md-6"><select className="form-select" value={f.governorate} onChange={set('governorate')} required aria-label="Governorate">
            {meta ? meta.governorates.map((g) => <option key={g.name}>{g.name}</option>) : <option>{f.governorate}</option>}</select></div>
          <div className="col-md-6"><input className="form-control" required value={f.delegation} onChange={set('delegation')} placeholder="Delegation" aria-label="Delegation" /></div>
          <div className="col-md-6"><input className="form-control" required value={f.neighborhood} onChange={set('neighborhood')} placeholder="Neighbourhood" aria-label="Neighbourhood" /></div>
          <div className="col-md-6"><input className="form-control" value={f.street} onChange={set('street')} placeholder="Street (private)" aria-label="Street" /></div>
        </div>

        <div className="d-flex flex-wrap gap-2 align-items-center">
          <button type="button" className="btn btn-sm btn-outline-dark" onClick={useMyLocation}>Use my location</button>
          <button type="button" className="btn btn-sm btn-outline-dark" onClick={() => setShowMap(!showMap)}>{showMap ? 'Hide map' : 'Pin on map'}</button>
          <label className="btn btn-sm btn-outline-dark mb-0">Add photo<input type="file" hidden accept="image/jpeg,image/png,image/webp" onChange={onPhoto} /></label>
          {pos && <button type="button" className="btn btn-link btn-sm" onClick={() => setPos(null)}>Remove pin</button>}
          {photo && <span className="small text-muted">{photo.name}</span>}
        </div>
        {showMap && <LocationPicker value={pos} onChange={setPos} center={center} />}
        {preview && <img src={preview} alt="Selected evidence" className="photo" style={{ maxHeight: 160 }} />}

        <div className="d-flex gap-2">
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Sending…' : 'Send'}</button>
          <Link to="/" className="btn btn-outline-dark">Cancel</Link>
        </div>
        <div className="small text-muted">Public: title, area, photo. Private: name, street, GPS.</div>
      </form>
    </div>
  );
}
