import React, { useEffect, useMemo, useState } from 'react';
import { MapContainer, TileLayer, Marker, Popup, Circle, Polyline, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';
import { LocateFixed } from 'lucide-react';

function createDivIcon(variant = 'default', pulse = false) {
  const palette = {
    emergency: { bg: '#E11D48', ring: 'rgba(225,29,72,0.35)' },
    critical: { bg: '#DC2626', ring: 'rgba(220,38,38,0.4)' },
    donor: { bg: '#BE123C', ring: 'rgba(190,18,60,0.3)' },
    volunteer: { bg: '#0D9488', ring: 'rgba(13,148,136,0.3)' },
    pickup: { bg: '#2563EB', ring: 'rgba(37,99,235,0.3)' },
    destination: { bg: '#0D9488', ring: 'rgba(13,148,136,0.3)' },
    default: { bg: '#101D35', ring: 'rgba(37,99,235,0.3)' },
  }[variant] || { bg: '#2563EB', ring: 'rgba(37,99,235,0.3)' };

  const pulseHtml = pulse
    ? `<span class="map-pulse-ring" style="position:absolute;inset:-6px;border-radius:9999px;background:${palette.ring};"></span>`
    : '';

  return L.divIcon({
    className: 'rescue-bridge-div-icon',
    iconSize: [26, 26],
    iconAnchor: [13, 13],
    popupAnchor: [0, -14],
    html: `
      <div style="position:relative;width:26px;height:26px;display:flex;align-items:center;justify-content:center;">
        ${pulseHtml}
        <span style="position:relative;width:16px;height:16px;border-radius:9999px;background:${palette.bg};border:2.5px solid #ffffff;box-shadow:0 2px 8px rgba(16,29,53,0.35);"></span>
      </div>
    `,
  });
}

function RecenterController({ center, trigger }) {
  const map = useMap();
  useEffect(() => {
    if (center && center[0] != null && center[1] != null) {
      map.setView(center, map.getZoom(), { animate: true });
    }
  }, [center, trigger, map]);
  return null;
}

function ClickHandler({ onSelect }) {
  useMapEvents({
    click(e) {
      if (onSelect) {
        onSelect(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6)));
      }
    },
  });
  return null;
}

export default function MapPicker({
  center = [28.6139, 77.209],
  zoom = 13,
  selectedPosition,
  onSelectPosition,
  pins = [],
  circles = [],
  routePoints = null,
  height = '340px',
  legendItems = null,
}) {
  const activeCenter = selectedPosition || center;
  const [recenterTick, setRecenterTick] = useState(0);

  const icons = useMemo(
    () => ({
      selected: createDivIcon('pickup', true),
      emergency: createDivIcon('emergency', true),
      critical: createDivIcon('critical', true),
      donor: createDivIcon('donor', false),
      volunteer: createDivIcon('volunteer', false),
      pickup: createDivIcon('pickup', false),
      destination: createDivIcon('destination', false),
      default: createDivIcon('default', false),
    }),
    []
  );

  return (
    <div
      className="relative overflow-hidden rounded-xl border border-slate-200 bg-slate-100 shadow-soft"
      style={{ height }}
    >
      <MapContainer center={activeCenter} zoom={zoom} style={{ height: '100%', width: '100%' }}>
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <RecenterController center={activeCenter} trigger={recenterTick} />
        {onSelectPosition && <ClickHandler onSelect={onSelectPosition} />}

        {selectedPosition && (
          <Marker position={selectedPosition} icon={icons.selected}>
            <Popup>
              <div className="text-xs space-y-1 p-0.5">
                <p className="font-bold text-[#101D35]">Pinned Location</p>
                <p className="font-mono text-[11px] text-slate-600">
                  {selectedPosition[0].toFixed(5)}, {selectedPosition[1].toFixed(5)}
                </p>
              </div>
            </Popup>
          </Marker>
        )}

        {pins.map((pin, idx) => (
          <Marker
            key={pin.id || idx}
            position={[pin.lat, pin.lng]}
            icon={icons[pin.type] || icons.default}
          >
            <Popup>
              <div className="text-xs space-y-1 p-0.5 min-w-[160px]">
                <p className="font-bold text-[#101D35]">{pin.title}</p>
                {pin.subtitle && <p className="text-slate-600">{pin.subtitle}</p>}
                {pin.badge && (
                  <span className="inline-block rounded bg-teal-50 px-1.5 py-0.5 text-[10px] font-semibold text-[#0D9488] border border-teal-200">
                    {pin.badge}
                  </span>
                )}
              </div>
            </Popup>
          </Marker>
        ))}

        {circles.map((c, idx) => (
          <Circle
            key={c.id || idx}
            center={[c.lat, c.lng]}
            radius={c.radius || 450}
            pathOptions={{
              color: c.color || '#DC2626',
              fillColor: c.fillColor || '#DC2626',
              fillOpacity: c.fillOpacity ?? 0.25,
              weight: 1.5,
            }}
          >
            {c.label && (
              <Popup>
                <div className="text-xs font-semibold text-[#101D35]">{c.label}</div>
              </Popup>
            )}
          </Circle>
        ))}

        {routePoints && routePoints.length >= 2 && (
          <Polyline
            positions={routePoints}
            pathOptions={{ color: '#2563EB', weight: 4, dashArray: '8 6', opacity: 0.85 }}
          />
        )}
      </MapContainer>

      {/* Map Floating Controls & Legend */}
      <div className="pointer-events-none absolute top-3 right-3 z-[400] flex flex-col items-end gap-2">
        <button
          type="button"
          onClick={() => setRecenterTick((t) => t + 1)}
          className="pointer-events-auto inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white/95 px-2.5 py-1.5 text-[11px] font-semibold text-[#101D35] shadow-sm backdrop-blur hover:bg-slate-50"
          title="Recenter map"
        >
          <LocateFixed className="h-3.5 w-3.5 text-[#2563EB]" />
          Recenter
        </button>
      </div>

      {legendItems && legendItems.length > 0 && (
        <div className="pointer-events-none absolute bottom-3 left-3 z-[400] flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white/95 px-3 py-1.5 text-[11px] font-medium text-slate-700 shadow-sm backdrop-blur">
          {legendItems.map((item) => (
            <span key={item.label} className="inline-flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: item.color }} />
              {item.label}
            </span>
          ))}
        </div>
      )}
    </div>
  );
}
