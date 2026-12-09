import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Award,
  Check,
  CheckCircle2,
  Clock,
  LocateFixed,
  MapPin,
  ShieldAlert,
  ShieldCheck,
  Sliders,
  X,
} from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, SectionCard, SkeletonBlock, SkeletonGrid, StatCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';

export default function VolunteerDashboard() {
  const { addToast } = useToast();
  const [profile, setProfile] = useState(null);
  const [assignments, setAssignments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [rejectingId, setRejectingId] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  const loadData = useCallback(async () => {
    try {
      const [profRes, assignRes] = await Promise.all([api.get('/volunteers/me'), api.get('/assignments/me')]);
      setProfile(profRes.data?.data);
      setAssignments(assignRes.data?.data || []);
    } catch (err) {
      addToast(getErrorMessage(err, 'Failed to load volunteer workspace'), 'error');
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    loadData();
    const timer = setInterval(loadData, 15000);
    return () => clearInterval(timer);
  }, [loadData]);

  const updateAvailability = async (nextAvailable, nextStatus, lat, lng) => {
    try {
      const res = await api.put('/volunteers/me/availability', {
        available: nextAvailable,
        status: nextStatus,
        currentLatitude: lat ?? profile?.availability?.currentLatitude,
        currentLongitude: lng ?? profile?.availability?.currentLongitude,
        locationLabel: profile?.availability?.locationLabel || profile?.address,
      });
      setProfile(res.data?.data);
      addToast(`Availability updated to ${nextStatus.replaceAll('_', ' ')}`, 'success');
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const syncGps = () => {
    if (!navigator.geolocation) {
      addToast('Browser geolocation unavailable', 'error');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        updateAvailability(
          profile?.availability?.available ?? true,
          profile?.availability?.status || 'AVAILABLE_NOW',
          Number(pos.coords.latitude.toFixed(6)),
          Number(pos.coords.longitude.toFixed(6))
        );
      },
      () => addToast('Location access denied', 'error')
    );
  };

  const handleAccept = async (id) => {
    try {
      await api.post(`/assignments/${id}/accept`);
      addToast('Assignment accepted! Citizen has been notified.', 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const handleReject = async (id) => {
    try {
      await api.post(`/assignments/${id}/reject`, {
        reason: rejectReason || 'Unavailable at this moment',
      });
      setRejectingId(null);
      setRejectReason('');
      addToast('Assignment declined; automatic reassignment initiated.', 'info');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const handleProgress = async (id, status) => {
    try {
      await api.patch(`/assignments/${id}/status`, { status });
      addToast(`Task marked ${status.replaceAll('_', ' ')}`, 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const pending = assignments.filter((a) => a.status === 'PENDING');
  const active = assignments.filter((a) => ['ACCEPTED', 'IN_PROGRESS'].includes(a.status));
  const completed = assignments.filter((a) => ['COMPLETED', 'REJECTED', 'TIMED_OUT', 'CANCELLED'].includes(a.status));

  return (
    <Layout
      title="Volunteer Responder Command Hub"
      subtitle="Manage live availability, review matched assignment requests, and track completion reliability."
      actions={
        <Link
          to="/volunteer/profile"
          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-[#101D35] hover:bg-slate-50 transition"
        >
          <Sliders className="h-3.5 w-3.5 text-[#2563EB]" /> Skills & Radius
        </Link>
      }
    >
      {loading ? (
        <>
          <SkeletonGrid count={4} />
          <SkeletonBlock height="h-64" />
        </>
      ) : (
        <>
          {profile?.verificationStatus !== 'VERIFIED' && (
            <div className="rounded-xl border border-amber-300 bg-amber-50 p-4 flex items-start gap-3 text-sm text-amber-950">
              <ShieldAlert className="h-5 w-5 text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p className="font-bold">Verification Status: {profile?.verificationStatus}</p>
                <p className="text-xs text-amber-900 mt-0.5">
                  Only admin-verified volunteers can receive emergency assignments. Keep your skills and credentials
                  updated on the Skills & Radius page while an administrator reviews your profile.
                </p>
              </div>
            </div>
          )}

          {/* Reliability KPIs */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              label="Reliability Score"
              value={profile?.reliabilityScore ?? 0}
              suffix="/100"
              icon={Award}
              tone="teal"
              hint="Weighted performance"
            />
            <StatCard
              label="Acceptance Rate"
              value={profile?.acceptanceRate ?? 0}
              suffix="%"
              icon={ShieldCheck}
              tone="blue"
              hint={`${profile?.totalAccepted ?? 0} of ${profile?.totalAssigned ?? 0} assigned`}
            />
            <StatCard
              label="Completed Tasks"
              value={profile?.totalCompleted ?? 0}
              icon={CheckCircle2}
              tone="navy"
              hint="Resolved responses"
            />
            <StatCard
              label="Citizen Rating"
              value={profile?.ratingCount > 0 ? `${profile.averageRating}/5` : 'No ratings'}
              icon={Clock}
              tone="amber"
              hint={profile?.ratingCount > 0 ? `${profile.ratingCount} feedback(s)` : 'Awaiting feedback'}
            />
          </div>

          {/* Live Availability + Profile Snapshot */}
          <SectionCard
            title={
              <span className="inline-flex items-center gap-2">
                Live Operational Status — {profile?.fullName}
                <StatusBadge value={profile?.verificationStatus} />
              </span>
            }
            subtitle={`Service coverage: ${profile?.serviceRadiusKm} km radius • ${
              (profile?.skills || []).map((s) => s.name).join(', ') || 'No skills selected'
            }`}
            action={
              <div className="flex items-center gap-2">
                <StatusBadge value={profile?.availability?.status} />
                <button
                  type="button"
                  onClick={syncGps}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-[#2563EB] hover:bg-blue-50"
                >
                  <LocateFixed className="h-3.5 w-3.5" /> Sync GPS
                </button>
              </div>
            }
          >
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
              {[
                { status: 'AVAILABLE_NOW', avail: true, label: 'Available Now', desc: 'Immediate dispatch' },
                { status: 'ON_CALL', avail: true, label: 'On Call', desc: 'Standard dispatch' },
                { status: 'BUSY', avail: false, label: 'Busy', desc: 'Paused temporarily' },
                { status: 'OFFLINE', avail: false, label: 'Offline', desc: 'Not receiving alerts' },
              ].map((opt) => {
                const selected = profile?.availability?.status === opt.status;
                return (
                  <button
                    key={opt.status}
                    type="button"
                    onClick={() => updateAvailability(opt.avail, opt.status)}
                    className={`rounded-lg border p-3 text-left transition ${
                      selected
                        ? 'border-[#0D9488] bg-[#0D9488] text-white shadow-sm'
                        : 'border-slate-200 bg-[#F5F7FB] text-[#101D35] hover:bg-slate-100'
                    }`}
                  >
                    <p className="text-xs font-bold">{opt.label}</p>
                    <p className={`text-[11px] mt-0.5 ${selected ? 'text-teal-100' : 'text-slate-500'}`}>{opt.desc}</p>
                  </button>
                );
              })}
            </div>
          </SectionCard>

          {/* Incoming Pending Requests */}
          <SectionCard
            title={`Incoming Matched Requests (${pending.length})`}
            subtitle="Respond within the assignment window before automatic reassignment triggers"
          >
            {pending.length === 0 ? (
              <EmptyState
                icon={CheckCircle2}
                title="No pending assignment requests"
                description="Keep your availability set to Available Now or On Call to receive nearby emergency assignments."
              />
            ) : (
              <div className="grid gap-4 md:grid-cols-2">
                {pending.map((a) => (
                  <div key={a.id} className="rounded-xl border-2 border-[#2563EB]/40 bg-blue-50/20 p-5 space-y-4">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <span className="text-xs font-bold text-[#2563EB]">
                          {a.emergencyCode} • Attempt #{a.attemptNumber}
                        </span>
                        <h3 className="text-base font-bold text-[#101D35]">{a.emergencyTitle}</h3>
                        <p className="text-xs text-slate-600 flex items-center gap-1 mt-0.5">
                          <MapPin className="h-3.5 w-3.5 text-[#0D9488]" /> {a.emergencyAddress} ({a.distanceKm} km)
                        </p>
                      </div>
                      <StatusBadge value={a.emergencySeverity} />
                    </div>

                    <div className="rounded-lg border border-slate-200 bg-white p-3 text-xs text-slate-700 space-y-1">
                      <p className="font-bold text-[#0D9488]">Match Score: {a.matchScore.toFixed(1)} / 100</p>
                      <p>{a.matchExplanation}</p>
                      <p className="text-[11px] text-amber-700 font-semibold">
                        Respond before: {new Date(a.expiresAt).toLocaleTimeString()}
                      </p>
                    </div>

                    {rejectingId === a.id ? (
                      <div className="space-y-2">
                        <input
                          type="text"
                          value={rejectReason}
                          onChange={(e) => setRejectReason(e.target.value)}
                          placeholder="Reason for declining..."
                          className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
                        />
                        <div className="flex gap-2">
                          <button
                            onClick={() => handleReject(a.id)}
                            className="flex-1 rounded-lg bg-rose-600 py-2 text-xs font-semibold text-white"
                          >
                            Confirm Decline & Reassign
                          </button>
                          <button
                            onClick={() => setRejectingId(null)}
                            className="rounded-lg border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700"
                          >
                            Back
                          </button>
                        </div>
                      </div>
                    ) : (
                      <div className="flex gap-2">
                        <button
                          onClick={() => handleAccept(a.id)}
                          className="flex-1 inline-flex items-center justify-center gap-1.5 rounded-lg bg-[#0D9488] py-2.5 text-xs font-semibold text-white hover:bg-[#0F766E] transition"
                        >
                          <Check className="h-4 w-4" /> Accept Assignment
                        </button>
                        <button
                          onClick={() => setRejectingId(a.id)}
                          className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 transition"
                        >
                          <X className="h-4 w-4" /> Decline
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </SectionCard>

          {/* Active & Historical Assignments */}
          <div className="grid gap-6 lg:grid-cols-2">
            <SectionCard title={`Active Assignments (${active.length})`} subtitle="Accepted and in-progress tasks">
              {active.length === 0 ? (
                <p className="text-xs text-slate-500 py-6 text-center">No active assignments.</p>
              ) : (
                <div className="space-y-3">
                  {active.map((a) => (
                    <div key={a.id} className="rounded-lg border border-slate-200 p-4 space-y-3">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <Link
                            to={`/emergencies/${a.emergencyId}`}
                            className="text-sm font-bold text-[#2563EB] hover:underline"
                          >
                            {a.emergencyCode}: {a.emergencyTitle}
                          </Link>
                          <p className="text-xs text-slate-500 mt-0.5">
                            {a.emergencyAddress} ({a.distanceKm} km)
                          </p>
                        </div>
                        <StatusBadge value={a.status} />
                      </div>
                      <div className="flex gap-2">
                        {a.status === 'ACCEPTED' && (
                          <button
                            onClick={() => handleProgress(a.id, 'IN_PROGRESS')}
                            className="flex-1 rounded-lg bg-[#2563EB] py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8]"
                          >
                            Mark En Route / In Progress
                          </button>
                        )}
                        <button
                          onClick={() => handleProgress(a.id, 'COMPLETED')}
                          className="flex-1 rounded-lg bg-[#0D9488] py-2 text-xs font-semibold text-white hover:bg-[#0F766E]"
                        >
                          Mark Completed & Resolved
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </SectionCard>

            <SectionCard title={`Assignment History (${completed.length})`} subtitle="Past responses and outcomes">
              {completed.length === 0 ? (
                <p className="text-xs text-slate-500 py-6 text-center">No completed or past assignments yet.</p>
              ) : (
                <div className="divide-y divide-slate-100">
                  {completed.slice(0, 8).map((a) => (
                    <div key={a.id} className="py-2.5 flex items-center justify-between gap-3">
                      <div className="min-w-0">
                        <Link
                          to={`/emergencies/${a.emergencyId}`}
                          className="block truncate text-xs font-bold text-[#101D35] hover:text-[#2563EB]"
                        >
                          {a.emergencyCode} — {a.emergencyTitle}
                        </Link>
                        <p className="text-[11px] text-slate-500 tabular-nums">
                          {a.distanceKm} km • Match Score {a.matchScore.toFixed(1)}
                        </p>
                      </div>
                      <StatusBadge value={a.status} />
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
