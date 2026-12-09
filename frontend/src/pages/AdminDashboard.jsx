import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, CheckCircle2, Clock, ShieldAlert, ShieldCheck, Users } from 'lucide-react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import MapPicker from '../components/MapPicker';
import { SectionCard, SkeletonBlock, SkeletonGrid, StatCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';

const PIE_COLORS = ['#0D9488', '#2563EB', '#F59E0B', '#94A3B8'];

export default function AdminDashboard() {
  const { addToast } = useToast();
  const [metrics, setMetrics] = useState(null);
  const [recentEmergencies, setRecentEmergencies] = useState([]);
  const [pendingVolunteers, setPendingVolunteers] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadAll = useCallback(async () => {
    try {
      const [mRes, eRes, vRes, aRes] = await Promise.all([
        api.get('/admin/analytics'),
        api.get('/admin/emergencies?page=0&size=8'),
        api.get('/admin/volunteers?status=PENDING&page=0&size=10'),
        api.get('/admin/audit-logs?page=0&size=8'),
      ]);
      setMetrics(mRes.data?.data);
      setRecentEmergencies(eRes.data?.data?.content || []);
      setPendingVolunteers(vRes.data?.data?.content || []);
      setAuditLogs(aRes.data?.data?.content || []);
    } catch (err) {
      addToast(getErrorMessage(err, 'Failed to load admin overview'), 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const verifyVolunteer = async (profileId, status) => {
    try {
      await api.patch(`/admin/volunteers/${profileId}/verify`, {
        status,
        notes: status === 'VERIFIED' ? 'Approved via Admin Dashboard' : 'Verification declined',
      });
      addToast(`Volunteer ${status.toLowerCase()}`, 'success');
      loadAll();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  return (
    <Layout
      title="Administration Operations Center"
      subtitle="Live database metrics, volunteer verification queue, emergency heatmap, and security audit trail."
      actions={
        <div className="flex items-center gap-2">
          <Link
            to="/heatmap"
            className="hidden sm:inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-[#101D35] hover:bg-slate-50"
          >
            Heatmap
          </Link>
          <Link
            to="/analytics"
            className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8] transition"
          >
            Full Analytics
          </Link>
        </div>
      }
    >
      {loading ? (
        <>
          <SkeletonGrid count={6} cols="lg:grid-cols-6" />
          <SkeletonBlock height="h-72" />
        </>
      ) : (
        <>
          {/* KPI Cards */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
            <StatCard label="Citizens" value={metrics?.totalCitizens ?? 0} icon={Users} tone="navy" />
            <StatCard label="Verified Vols" value={metrics?.verifiedVolunteers ?? 0} icon={ShieldCheck} tone="teal" />
            <StatCard
              label="Pending Reviews"
              value={metrics?.pendingVolunteerVerifications ?? 0}
              icon={ShieldAlert}
              tone="amber"
            />
            <StatCard label="Active Cases" value={metrics?.activeEmergencies ?? 0} icon={Activity} tone="rose" />
            <StatCard label="Resolved" value={metrics?.resolvedEmergencies ?? 0} icon={CheckCircle2} tone="teal" />
            <StatCard
              label="Avg Response"
              value={metrics?.averageResponseMinutes ?? 0}
              suffix=" min"
              icon={Clock}
              tone="blue"
            />
          </div>

          {/* Analytics Charts + Heatmap */}
          <div className="grid gap-6 lg:grid-cols-12">
            <SectionCard
              className="lg:col-span-5"
              title="Emergency Category Distribution"
              subtitle="Live count by category"
            >
              {!metrics?.categoryDistribution?.length ? (
                <div className="h-64 flex items-center justify-center text-xs text-slate-500">
                  No reported emergencies recorded in the database yet.
                </div>
              ) : (
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={metrics.categoryDistribution}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                      <XAxis dataKey="name" tick={{ fontSize: 10, fill: '#475569' }} interval={0} angle={-12} textAnchor="end" height={48} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 11, fill: '#475569' }} />
                      <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#e2e8f0', fontSize: 12 }} />
                      <Bar dataKey="count" fill="#2563EB" radius={[6, 6, 0, 0]} name="Reports" />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </SectionCard>

            <SectionCard
              className="lg:col-span-3"
              title="Volunteer Availability"
              subtitle="Current responder readiness"
            >
              {!metrics?.availabilityBreakdown?.length ? (
                <div className="h-64 flex items-center justify-center text-xs text-slate-500">
                  No volunteer profiles yet.
                </div>
              ) : (
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={metrics.availabilityBreakdown.map((d) => ({
                          ...d,
                          name: d.name.replaceAll('_', ' '),
                        }))}
                        dataKey="count"
                        nameKey="name"
                        innerRadius={45}
                        outerRadius={72}
                        paddingAngle={3}
                      >
                        {metrics.availabilityBreakdown.map((entry, index) => (
                          <Cell key={entry.name} fill={PIE_COLORS[index % PIE_COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip contentStyle={{ borderRadius: 10, borderColor: '#e2e8f0', fontSize: 12 }} />
                      <Legend wrapperStyle={{ fontSize: 10 }} />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              )}
            </SectionCard>

            <SectionCard
              className="lg:col-span-4"
              title="Emergency Location Heatmap"
              subtitle="Severity-weighted geospatial spread"
              action={
                <Link to="/heatmap" className="text-xs font-semibold text-[#2563EB] hover:underline">
                  Expand
                </Link>
              }
            >
              <MapPicker
                center={[28.6139, 77.209]}
                zoom={11}
                height="256px"
                circles={(metrics?.heatmapPoints || []).map((pt) => ({
                  id: pt.emergencyId,
                  lat: pt.latitude,
                  lng: pt.longitude,
                  radius: pt.severity === 'CRITICAL' ? 750 : 480,
                  color: pt.severity === 'CRITICAL' ? '#DC2626' : '#F59E0B',
                  fillColor: pt.severity === 'CRITICAL' ? '#DC2626' : '#F59E0B',
                  label: `${pt.emergencyCode}: ${pt.categoryName} (${pt.status})`,
                }))}
                legendItems={[
                  { label: 'Critical', color: '#DC2626' },
                  { label: 'Standard', color: '#F59E0B' },
                ]}
              />
            </SectionCard>
          </div>

          {/* Pending Verifications + Recent Emergencies */}
          <div className="grid gap-6 lg:grid-cols-12">
            <SectionCard
              className="lg:col-span-5"
              title={`Pending Volunteer Verifications (${pendingVolunteers.length})`}
              subtitle="Approve or decline responder credentials"
              action={
                <Link to="/admin/volunteers" className="text-xs font-semibold text-[#2563EB] hover:underline">
                  Manage All
                </Link>
              }
            >
              {pendingVolunteers.length === 0 ? (
                <p className="py-8 text-center text-xs text-slate-500">All volunteer applications have been reviewed.</p>
              ) : (
                <div className="space-y-3">
                  {pendingVolunteers.map((v) => (
                    <div key={v.id} className="rounded-lg border border-slate-200 p-3.5 text-xs space-y-2">
                      <div className="flex items-center justify-between gap-2">
                        <div>
                          <p className="font-bold text-[#101D35]">{v.fullName}</p>
                          <p className="text-slate-500">
                            {v.email} • Radius {v.serviceRadiusKm} km
                          </p>
                        </div>
                        <StatusBadge value={v.verificationStatus} />
                      </div>
                      {v.certificationSummary && <p className="text-slate-600">Cert: {v.certificationSummary}</p>}
                      <div className="flex gap-2">
                        <button
                          onClick={() => verifyVolunteer(v.id, 'VERIFIED')}
                          className="flex-1 rounded-lg bg-[#0D9488] py-1.5 font-semibold text-white hover:bg-[#0F766E] transition"
                        >
                          Approve & Verify
                        </button>
                        <button
                          onClick={() => verifyVolunteer(v.id, 'REJECTED')}
                          className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 font-semibold text-rose-700 hover:bg-rose-100"
                        >
                          Reject
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </SectionCard>

            <SectionCard
              className="lg:col-span-7"
              title="Recent Emergency Reports"
              subtitle="Click any incident code to inspect matching & logs"
              action={
                <Link to="/emergencies" className="text-xs font-semibold text-[#2563EB] hover:underline">
                  View All
                </Link>
              }
            >
              {recentEmergencies.length === 0 ? (
                <p className="py-8 text-center text-xs text-slate-500">No emergency reports in the database yet.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-slate-200 text-slate-500">
                        <th className="py-2 pr-3 font-semibold">Code</th>
                        <th className="py-2 pr-3 font-semibold">Title</th>
                        <th className="py-2 pr-3 font-semibold">Severity</th>
                        <th className="py-2 font-semibold">Status</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {recentEmergencies.map((e) => (
                        <tr key={e.id} className="hover:bg-slate-50/70">
                          <td className="py-2.5 pr-3 font-bold text-[#2563EB]">
                            <Link to={`/emergencies/${e.id}`} className="hover:underline">
                              {e.emergencyCode}
                            </Link>
                          </td>
                          <td className="py-2.5 pr-3 font-medium text-[#101D35]">{e.title}</td>
                          <td className="py-2.5 pr-3">
                            <StatusBadge value={e.severity} />
                          </td>
                          <td className="py-2.5">
                            <StatusBadge value={e.status} />
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </SectionCard>
          </div>

          {/* Audit Logs */}
          <SectionCard title="Platform Audit Logs" subtitle="Immutable operational security events">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 text-slate-500">
                    <th className="py-2 pr-3 font-semibold">Timestamp</th>
                    <th className="py-2 pr-3 font-semibold">Actor</th>
                    <th className="py-2 pr-3 font-semibold">Action</th>
                    <th className="py-2 font-semibold">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {auditLogs.map((log) => (
                    <tr key={log.id} className="hover:bg-slate-50/60">
                      <td className="py-2.5 pr-3 text-slate-500 whitespace-nowrap tabular-nums">
                        {new Date(log.createdAt).toLocaleString()}
                      </td>
                      <td className="py-2.5 pr-3 font-medium text-[#101D35]">
                        {log.actorEmail} <span className="text-slate-400">({log.actorRole})</span>
                      </td>
                      <td className="py-2.5 pr-3 font-semibold text-[#0D9488]">{log.action}</td>
                      <td className="py-2.5 text-slate-600">{log.details}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </SectionCard>
        </>
      )}
    </Layout>
  );
}
