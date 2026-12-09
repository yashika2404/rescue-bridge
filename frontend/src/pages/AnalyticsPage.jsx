import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, CheckCircle2, Clock, ShieldCheck, Sparkles } from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import Layout from '../components/Layout';
import MapPicker from '../components/MapPicker';
import { SectionCard, SkeletonBlock, SkeletonGrid, StatCard } from '../components/ui/Primitives';
import api from '../api/client';

export default function AnalyticsPage() {
  const [metrics, setMetrics] = useState(null);
  const [aiInsight, setAiInsight] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .get('/admin/analytics')
      .then((res) => setMetrics(res.data?.data))
      .finally(() => setLoading(false));
  }, []);

  const generateAiSummary = async () => {
    if (!metrics) return;
    const res = await api.post('/ai/summarize-trends', {
      totalEmergencies: metrics.totalEmergencies,
      resolvedEmergencies: metrics.resolvedEmergencies,
      averageResponseMinutes: metrics.averageResponseMinutes,
      volunteerAcceptanceRate: metrics.volunteerAcceptanceRate,
      volunteerCompletionRate: metrics.volunteerCompletionRate,
      categoryDistribution: metrics.categoryDistribution,
    });
    setAiInsight(res.data?.data);
  };

  return (
    <Layout
      title="Advanced Analytics & Operational Intelligence"
      subtitle="100% database-derived operational metrics, response times, trends, and regional demand."
      actions={
        <div className="flex items-center gap-2">
          <Link
            to="/heatmap"
            className="hidden sm:inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-[#101D35] hover:bg-slate-50"
          >
            Open Full Heatmap
          </Link>
          <button
            onClick={generateAiSummary}
            className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8] transition"
          >
            <Sparkles className="h-3.5 w-3.5" /> AI Trend Insights
          </button>
        </div>
      }
    >
      {loading ? (
        <>
          <SkeletonGrid count={4} />
          <SkeletonBlock height="h-72" />
        </>
      ) : (
        <>
          {aiInsight && (
            <div className="rounded-xl border border-teal-200 bg-teal-50/60 p-4 text-xs space-y-1">
              <p className="font-bold text-[#101D35]">Trend Analysis ({aiInsight.aiProvider})</p>
              <p className="text-slate-800 whitespace-pre-line">{aiInsight.summary}</p>
              <p className="text-[11px] text-slate-500 italic">{aiInsight.disclaimer}</p>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard label="Total Emergencies" value={metrics?.totalEmergencies ?? 0} icon={Activity} tone="navy" />
            <StatCard
              label="Avg Acceptance Time"
              value={metrics?.averageResponseMinutes ?? 0}
              suffix=" min"
              icon={Clock}
              tone="blue"
            />
            <StatCard
              label="Acceptance Rate"
              value={metrics?.volunteerAcceptanceRate ?? 0}
              suffix="%"
              icon={ShieldCheck}
              tone="teal"
            />
            <StatCard
              label="Completion Rate"
              value={metrics?.volunteerCompletionRate ?? 0}
              suffix="%"
              icon={CheckCircle2}
              tone="teal"
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <SectionCard title="Monthly Emergency Trends" subtitle="Submitted vs. resolved incidents by month">
              {!metrics?.monthlyTrends?.length ? (
                <div className="h-64 flex items-center justify-center text-xs text-slate-500">
                  Insufficient historical data for monthly trend charting.
                </div>
              ) : (
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={metrics.monthlyTrends}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#475569' }} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
                      <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#e2e8f0', fontSize: 12 }} />
                      <Legend wrapperStyle={{ fontSize: 11 }} />
                      <Area type="monotone" dataKey="total" stroke="#101D35" fill="#cbd5e1" name="Total Reported" />
                      <Area type="monotone" dataKey="resolved" stroke="#0D9488" fill="#99f6e4" name="Resolved" />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              )}
            </SectionCard>

            <SectionCard title="Area-wise Emergency Distribution" subtitle="Top neighborhoods by volume">
              {!metrics?.areaDistribution?.length ? (
                <div className="h-64 flex items-center justify-center text-xs text-slate-500">
                  No area distribution data available yet.
                </div>
              ) : (
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={metrics.areaDistribution} layout="vertical">
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis type="number" allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
                      <YAxis type="category" dataKey="name" width={120} tick={{ fontSize: 11, fill: '#475569' }} />
                      <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#e2e8f0', fontSize: 12 }} />
                      <Bar dataKey="count" fill="#2563EB" radius={[0, 6, 6, 0]} name="Incidents" />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </SectionCard>
          </div>

          <div className="grid gap-6 lg:grid-cols-12">
            <SectionCard
              className="lg:col-span-8"
              title="Geospatial Emergency Heatmap"
              subtitle="Severity-weighted radius clusters across active and resolved incidents"
              action={
                <Link to="/heatmap" className="text-xs font-semibold text-[#2563EB] hover:underline">
                  Full Command Map
                </Link>
              }
            >
              <MapPicker
                center={[28.6139, 77.209]}
                zoom={11}
                height="340px"
                circles={(metrics?.heatmapPoints || []).map((pt) => ({
                  id: pt.emergencyId,
                  lat: pt.latitude,
                  lng: pt.longitude,
                  radius: pt.severity === 'CRITICAL' ? 850 : pt.severity === 'HIGH' ? 600 : 400,
                  color: pt.severity === 'CRITICAL' ? '#DC2626' : pt.severity === 'HIGH' ? '#EA580C' : '#2563EB',
                  fillColor: pt.severity === 'CRITICAL' ? '#DC2626' : pt.severity === 'HIGH' ? '#EA580C' : '#2563EB',
                  fillOpacity: 0.3,
                  label: `${pt.emergencyCode} — ${pt.categoryName} (${pt.severity})`,
                }))}
                legendItems={[
                  { label: 'Critical', color: '#DC2626' },
                  { label: 'High', color: '#EA580C' },
                  { label: 'Medium / Low', color: '#2563EB' },
                ]}
              />
            </SectionCard>

            <SectionCard
              className="lg:col-span-4"
              title="Frequently Reported Locations"
              subtitle="Top street/landmark hotspots"
            >
              {!metrics?.topReportedLocations?.length ? (
                <p className="py-10 text-center text-xs text-slate-500">No location hotspots recorded yet.</p>
              ) : (
                <div className="divide-y divide-slate-100">
                  {metrics.topReportedLocations.map((loc) => (
                    <div key={loc.name} className="py-2.5 flex items-center justify-between text-xs">
                      <span className="text-[#101D35] font-medium truncate pr-3">{loc.name}</span>
                      <span className="rounded-md bg-slate-100 px-2.5 py-0.5 font-bold text-[#101D35] tabular-nums">
                        {loc.count}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </SectionCard>
          </div>
        </>
      )}
    </Layout>
  );
}
