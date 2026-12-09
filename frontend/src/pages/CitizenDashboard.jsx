import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertOctagon,
  ArrowRight,
  Bell,
  Car,
  CheckCircle2,
  Clock,
  Droplets,
  HandHeart,
  MapPin,
  PlusCircle,
} from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import MapPicker from '../components/MapPicker';
import { EmptyState, SectionCard, SkeletonBlock, SkeletonGrid, StatCard } from '../components/ui/Primitives';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useNotifications } from '../context/NotificationContext';

const TIMELINE_STEPS = ['REPORTED', 'MATCHING_VOLUNTEERS', 'VOLUNTEER_ASSIGNED', 'ACCEPTED', 'IN_PROGRESS', 'RESOLVED'];

export default function CitizenDashboard() {
  const { user } = useAuth();
  const { notifications, unreadCount } = useNotifications();
  const [emergencies, setEmergencies] = useState([]);
  const [nearbyPins, setNearbyPins] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([api.get('/emergencies/my?page=0&size=20'), api.get('/emergencies/nearby')])
      .then(([myRes, nearbyRes]) => {
        setEmergencies(myRes.data?.data?.content || []);
        setNearbyPins(nearbyRes.data?.data || []);
      })
      .finally(() => setLoading(false));
  }, []);

  const activeRequests = emergencies.filter((e) => !['RESOLVED', 'CANCELLED'].includes(e.status));
  const resolvedCount = emergencies.filter((e) => e.status === 'RESOLVED').length;
  const mapCenter = [user?.latitude || 28.6139, user?.longitude || 77.209];

  return (
    <Layout
      title={`Welcome, ${user?.fullName || 'Citizen'}`}
      subtitle="Submit urgent assistance requests, monitor volunteer matching, and coordinate blood or transport support."
      actions={
        <Link
          to="/emergencies/report"
          className="inline-flex items-center gap-2 rounded-lg bg-rose-600 px-3.5 py-2 text-xs sm:text-sm font-semibold text-white shadow-sm hover:bg-rose-700 transition"
        >
          <AlertOctagon className="h-4 w-4" />
          Report Emergency
        </Link>
      }
    >
      {loading ? (
        <>
          <SkeletonGrid count={4} />
          <SkeletonBlock height="h-72" />
        </>
      ) : (
        <>
          {/* Live Citizen KPIs */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard label="Active Requests" value={activeRequests.length} icon={Activity} tone="blue" hint="Currently tracked" />
            <StatCard label="Resolved Requests" value={resolvedCount} icon={CheckCircle2} tone="teal" hint="Completed assistance" />
            <StatCard label="Nearby Incidents" value={nearbyPins.length} icon={MapPin} tone="amber" hint="Active in network" />
            <StatCard label="Unread Alerts" value={unreadCount} icon={Bell} tone="navy" hint="Live notifications" />
          </div>

          {/* Quick Service Launchers */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Link
              to="/emergencies/report"
              className="group rounded-xl bg-[#101D35] p-5 text-white shadow-soft hover:bg-[#172746] transition flex flex-col justify-between"
            >
              <div className="flex items-center justify-between">
                <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-rose-600">
                  <AlertOctagon className="h-5 w-5" />
                </div>
                <ArrowRight className="h-4 w-4 text-slate-400 group-hover:translate-x-1 transition" />
              </div>
              <div className="mt-4">
                <h3 className="text-sm font-bold">Report Emergency</h3>
                <p className="mt-0.5 text-xs text-slate-300">Auto-match verified responders</p>
              </div>
            </Link>

            <Link
              to="/emergencies/report?category=GENERAL_COMMUNITY_HELP"
              className="group rounded-xl border border-slate-200 bg-white p-5 shadow-soft hover:border-[#2563EB] transition flex flex-col justify-between"
            >
              <div className="flex items-center justify-between">
                <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-teal-50 text-[#0D9488]">
                  <HandHeart className="h-5 w-5" />
                </div>
                <ArrowRight className="h-4 w-4 text-slate-400 group-hover:translate-x-1 transition" />
              </div>
              <div className="mt-4">
                <h3 className="text-sm font-bold text-[#101D35]">Request Assistance</h3>
                <p className="mt-0.5 text-xs text-slate-500">First-aid or community help</p>
              </div>
            </Link>

            <Link
              to="/blood-donors"
              className="group rounded-xl border border-slate-200 bg-white p-5 shadow-soft hover:border-[#2563EB] transition flex flex-col justify-between"
            >
              <div className="flex items-center justify-between">
                <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-rose-50 text-rose-600">
                  <Droplets className="h-5 w-5" />
                </div>
                <ArrowRight className="h-4 w-4 text-slate-400 group-hover:translate-x-1 transition" />
              </div>
              <div className="mt-4">
                <h3 className="text-sm font-bold text-[#101D35]">Find Blood Donors</h3>
                <p className="mt-0.5 text-xs text-slate-500">Nearby group discovery</p>
              </div>
            </Link>

            <Link
              to="/transport"
              className="group rounded-xl border border-slate-200 bg-white p-5 shadow-soft hover:border-[#2563EB] transition flex flex-col justify-between"
            >
              <div className="flex items-center justify-between">
                <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-50 text-[#2563EB]">
                  <Car className="h-5 w-5" />
                </div>
                <ArrowRight className="h-4 w-4 text-slate-400 group-hover:translate-x-1 transition" />
              </div>
              <div className="mt-4">
                <h3 className="text-sm font-bold text-[#101D35]">Emergency Transport</h3>
                <p className="mt-0.5 text-xs text-slate-500">Volunteer community rides</p>
              </div>
            </Link>
          </div>

          <div className="grid gap-6 lg:grid-cols-12">
            {/* Active Requests + Nearby Assistance Map */}
            <div className="lg:col-span-7 space-y-6">
              <SectionCard
                title={`Active Assistance Requests (${activeRequests.length})`}
                subtitle="Live status milestones for your open reports"
                action={
                  <Link to="/emergencies" className="text-xs font-semibold text-[#2563EB] hover:underline">
                    View Full History
                  </Link>
                }
              >
                {activeRequests.length === 0 ? (
                  <EmptyState
                    icon={PlusCircle}
                    title="No active emergency requests"
                    description="Submit an emergency or assistance request to match nearby verified volunteers and track status updates live."
                    action={
                      <Link
                        to="/emergencies/report"
                        className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-4 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8]"
                      >
                        Submit a Request
                      </Link>
                    }
                  />
                ) : (
                  <div className="space-y-4">
                    {activeRequests.map((emg) => {
                      const currentIdx = Math.max(0, TIMELINE_STEPS.indexOf(emg.status));
                      return (
                        <Link
                          key={emg.id}
                          to={`/emergencies/${emg.id}`}
                          className="block rounded-xl border border-slate-200 p-4 hover:border-[#2563EB] hover:bg-slate-50/40 transition space-y-3"
                        >
                          <div className="flex flex-wrap items-start justify-between gap-2">
                            <div>
                              <span className="text-xs font-bold text-[#2563EB]">{emg.emergencyCode}</span>
                              <h3 className="text-sm font-bold text-[#101D35]">{emg.title}</h3>
                              <p className="mt-0.5 flex items-center gap-1 text-xs text-slate-500">
                                <MapPin className="h-3.5 w-3.5" /> {emg.address}
                              </p>
                            </div>
                            <div className="flex items-center gap-1.5">
                              <StatusBadge value={emg.severity} />
                              <StatusBadge value={emg.status} />
                            </div>
                          </div>

                          <div className="grid grid-cols-6 gap-1.5 pt-1">
                            {TIMELINE_STEPS.map((step, idx) => (
                              <div key={step} className="space-y-1">
                                <div
                                  className={`h-1.5 rounded-full ${
                                    idx <= currentIdx ? 'bg-[#0D9488]' : 'bg-slate-200'
                                  }`}
                                />
                                <p className="text-[9px] font-medium text-slate-500 truncate">
                                  {step.replaceAll('_', ' ')}
                                </p>
                              </div>
                            ))}
                          </div>
                        </Link>
                      );
                    })}
                  </div>
                )}
              </SectionCard>

              <SectionCard
                title="Nearby Active Incidents Map"
                subtitle="Live OpenStreetMap overview of nearby active requests"
                action={
                  <span className="rounded-md bg-slate-100 px-2.5 py-1 text-xs font-semibold text-[#101D35]">
                    {nearbyPins.length} active
                  </span>
                }
              >
                <MapPicker
                  center={mapCenter}
                  zoom={12}
                  height="290px"
                  pins={nearbyPins.map((p) => ({
                    id: p.id,
                    lat: p.latitude,
                    lng: p.longitude,
                    type: p.severity === 'CRITICAL' ? 'critical' : 'emergency',
                    title: `${p.emergencyCode} — ${p.title}`,
                    subtitle: `${p.categoryName} (${p.severity})`,
                    badge: p.status.replaceAll('_', ' '),
                  }))}
                  legendItems={[
                    { label: 'Critical', color: '#DC2626' },
                    { label: 'Active Incident', color: '#E11D48' },
                  ]}
                />
              </SectionCard>
            </div>

            {/* Right Column: Notification Centre & Request History */}
            <div className="lg:col-span-5 space-y-6">
              <SectionCard
                title="Notification Centre"
                subtitle="Live WebSocket & database alerts"
                action={
                  <Link to="/notifications" className="text-xs font-semibold text-[#2563EB] hover:underline">
                    {unreadCount > 0 ? `${unreadCount} unread` : 'View all'}
                  </Link>
                }
              >
                {notifications.length === 0 ? (
                  <p className="py-6 text-center text-xs text-slate-500">No notifications yet.</p>
                ) : (
                  <div className="space-y-2.5">
                    {notifications.slice(0, 5).map((n) => (
                      <Link
                        key={n.id}
                        to={n.actionUrl || '/notifications'}
                        className={`block rounded-lg border p-3 transition ${
                          n.read
                            ? 'border-slate-100 bg-slate-50/50 hover:bg-slate-50'
                            : 'border-blue-200 bg-blue-50/40 hover:bg-blue-50/70'
                        }`}
                      >
                        <p className="text-xs font-bold text-[#101D35]">{n.title}</p>
                        <p className="mt-0.5 text-xs text-slate-600 line-clamp-2">{n.message}</p>
                      </Link>
                    ))}
                  </div>
                )}
              </SectionCard>

              <SectionCard
                title="Recent Request History"
                subtitle="Your latest submitted requests"
                action={<Clock className="h-4 w-4 text-slate-400" />}
              >
                {emergencies.length === 0 ? (
                  <p className="py-6 text-center text-xs text-slate-500">
                    Your submitted emergency history will appear here.
                  </p>
                ) : (
                  <div className="divide-y divide-slate-100">
                    {emergencies.slice(0, 6).map((e) => (
                      <Link
                        key={e.id}
                        to={`/emergencies/${e.id}`}
                        className="flex items-center justify-between py-2.5 hover:bg-slate-50 rounded-lg px-2 transition"
                      >
                        <div className="min-w-0 pr-3">
                          <p className="truncate text-xs font-semibold text-[#101D35]">{e.title}</p>
                          <p className="text-[11px] text-slate-500">
                            {e.emergencyCode} • {e.categoryName}
                          </p>
                        </div>
                        <StatusBadge value={e.status} />
                      </Link>
                    ))}
                  </div>
                )}
              </SectionCard>
            </div>
          </div>
        </>
      )}
    </Layout>
  );
}
