import { useEffect, useRef } from 'react';
import L from 'leaflet';
import { STATUSES } from '../constants.js';

const TILES = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const ATTR = '&copy; OpenStreetMap contributors';

export default function IncidentMap({ incidents, onSelect, height = 340 }) {
  const el = useRef(null);
  const map = useRef(null);
  const layer = useRef(null);
  const select = useRef(onSelect);
  select.current = onSelect;

  useEffect(() => {
    map.current = L.map(el.current, { scrollWheelZoom: false }).setView([34.1, 9.6], 6);
    L.tileLayer(TILES, { maxZoom: 18, attribution: ATTR }).addTo(map.current);
    layer.current = L.layerGroup().addTo(map.current);
    return () => { map.current.remove(); map.current = null; };
  }, []);

  useEffect(() => {
    if (!layer.current) return;
    layer.current.clearLayers();
    const pts = [];
    incidents.forEach((i) => {
      if (i.latitude == null) return;
      const color = (STATUSES[i.status] || {}).color || '#555';
      const m = L.circleMarker([i.latitude, i.longitude], {
        radius: i.status === 'RESOLVED' ? 6 : 8, color: '#fff', weight: 1.5, fillColor: color, fillOpacity: i.status === 'RESOLVED' ? 0.6 : 0.95,
      });
      m.bindTooltip(i.title, { direction: 'top' });
      m.on('click', () => select.current && select.current(i));
      m.addTo(layer.current);
      pts.push([i.latitude, i.longitude]);
    });
    if (pts.length > 1) map.current.fitBounds(pts, { padding: [24, 24], maxZoom: 9 });
  }, [incidents]);

  return <div ref={el} className="map" style={{ height }} role="img" aria-label="Map of reported incidents" />;
}
