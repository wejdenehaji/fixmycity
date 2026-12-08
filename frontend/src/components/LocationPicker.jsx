import { useEffect, useRef } from 'react';
import L from 'leaflet';

export default function LocationPicker({ value, onChange, center }) {
  const el = useRef(null);
  const map = useRef(null);
  const marker = useRef(null);

  useEffect(() => {
    map.current = L.map(el.current, { scrollWheelZoom: false }).setView([34.1, 9.6], 6);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 18, attribution: '&copy; OpenStreetMap contributors' }).addTo(map.current);
    map.current.on('click', (e) => onChange({ lat: +e.latlng.lat.toFixed(6), lng: +e.latlng.lng.toFixed(6) }));
    return () => { map.current.remove(); map.current = null; };
  }, []);

  useEffect(() => {
    if (!map.current) return;
    if (marker.current) { marker.current.remove(); marker.current = null; }
    if (value) {
      marker.current = L.circleMarker([value.lat, value.lng], { radius: 9, color: '#fff', weight: 2, fillColor: '#1f6f5c', fillOpacity: 1 }).addTo(map.current);
      map.current.setView([value.lat, value.lng], Math.max(map.current.getZoom(), 14));
    }
  }, [value]);

  useEffect(() => {
    if (map.current && center && !value) map.current.setView([center.latitude, center.longitude], 10);
  }, [center, value]);

  return <div ref={el} className="map" style={{ height: 260 }} role="application" aria-label="Pick the location on the map" />;
}
