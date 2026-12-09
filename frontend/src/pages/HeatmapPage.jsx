import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Flame, MapPin } from 'lucide-react';
import Layout from '../components/Layout';
import MapPicker from '../components/MapPicker';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, SectionCard, SkeletonBlock } from '../components/ui/Primitives';
import api from '../api/client';

export default function HeatmapPage() {
  const [metrics, setMetrics] = useState(null);
  const [severityFilter, setSeverityFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get('/admin/analytics')
      .then((res) => setMetrics(res.data?.data))
      .finally(() => setLoading(false));
  }, []);

  const points = (metrics?.heatmapPoints || []).filter(
    (p) => severityFilter === 'ALL' || p.severity === severityFilter
  );

  return (
    <Layout
      title="Geospatial Emergency Heatmap"
      subtitle="Live command-center visualization of incident density, severity clusters, and regional coverage."
      actions={
        <div className="flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white p-1 text-xs">
          {['ALL', 'CRITICAL', 'HIGH', 'MEDIUM', 'LOW'].map((sev) => (
            <button
              key={sev}
              onClick={() => setSeverityFilter(sev)}
              className={`rounded-md px-2.5 py-1 font-semibold transition ${
                severityFilter === sev ? 'bg-[#101D35] text-white' : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              {sev}
            </button>
          ))}
        </div>
      }
    >
      {loading ? (
        <SkeletonBlock height="h-[480px]" />
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          <SectionCard
            className="lg:col-span-8"
            title={`Incident Density Map (${points.length} plotted)`}
            subtitle="Click any severity zone or marker to inspect incident details"
          >
            <MapPicker
              center={points.length > 0 ? [points[0].latitude, points[0].longitude] : [28.6139, 77.209]}
              zoom={12}
              height="480px"
              circles={points.map((pt) => ({
                id: `circle-${pt.emergencyId}`,
                lat: pt.latitude,
                lng: pt.longitude,
                radius: pt.severity === 'CRITICAL' ? 900 : pt.severity === 'HIGH' ? 650 : 420,
                color: pt.severity === 'CRITICAL' ? '#DC2626' : pt.severity === 'HIGH' ? '#EA580C' : '#2563EB',
                fillColor: pt.severity === 'CRITICAL' ? '#DC2626' : pt.severity === 'HIGH' ? '#EA580C' : '#2563EB',
                fillOpacity: 0.28,
                label: `${pt.emergencyCode} — ${pt.categoryName} (${pt.severity})`,
              }))}
              pins={points.map((pt) => ({
                id: pt.emergencyId,
                lat: pt.latitude,
                lng: pt.longitude,
                type: pt.severity === 'CRITICAL' ? 'critical' : 'emergency',
                title: `${pt.emergencyCode} — ${pt.categoryName}`,
                subtitle: pt.area || 'Tracked Location',
                badge: pt.status,
              }))}
              legendItems={[
                { label: 'Critical Zone', color: '#DC2626' },
                { label: 'High Priority', color: '#EA580C' },
                { label: 'Medium / Low', color: '#2563EB' },
              ]}
            />
          </SectionCard>

          <SectionCard className="lg:col-span-4" title="Plotted Incidents" subtitle="Filtered geospatial records">
            {points.length === 0 ? (
              <EmptyState
                icon={Flame}
                title="No incidents in this filter"
                description="Switch the severity filter or wait for new incidents to appear in the database."
              />
            ) : (
              <div className="space-y-2.5 max-h-[460px] overflow-y-auto pr-1">
                {points.map((pt) => (
                  <Link
                    key={pt.emergencyId}
                    to={`/emergencies/${pt.emergencyId}`}
                    className="block rounded-lg border border-slate-200 p-3 hover:border-[#2563EB] hover:bg-slate-50 transition space-y-1.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold text-[#2563EB]">{pt.emergencyCode}</span>
                      <StatusBadge value={pt.severity} />
                    </div>
                    <p className="text-xs font-semibold text-[#101D35]">{pt.categoryName}</p>
                    <div className="flex items-center justify-between text-[11px] text-slate-500">
                      <span className="inline-flex items-center gap-1">
                        <MapPin className="h-3 w-3 text-[#0D9488]" /> {pt.area || 'Unspecified'}
                      </span>
                      <StatusBadge value={pt.status} />
                    </div>
                  </Link>
                ))}
              </div>
            )}
          </SectionCard>
        </div>
      )}
    </Layout>
  );
}
