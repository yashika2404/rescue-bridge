import React, { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { CheckCircle2, Clock, Cpu, RefreshCw, ShieldCheck, Star, UserPlus, XCircle } from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import MapPicker from '../components/MapPicker';
import { SectionCard, SkeletonBlock } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const STATUS_FLOW = [
  'REPORTED',
  'MATCHING_VOLUNTEERS',
  'VOLUNTEER_ASSIGNED',
  'ACCEPTED',
  'IN_PROGRESS',
  'RESOLVED',
];

export default function EmergencyTrackingPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { addToast } = useToast();

  const [detail, setDetail] = useState(null);
  const [feedbacks, setFeedbacks] = useState([]);
  const [candidates, setCandidates] = useState([]);
  const [assigningVolId, setAssigningVolId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [submittingFeedback, setSubmittingFeedback] = useState(false);

  const loadData = useCallback(async () => {
    try {
      const [detRes, fbRes] = await Promise.all([
        api.get(`/emergencies/${id}`),
        api.get(`/feedback/emergency/${id}`),
      ]);
      setDetail(detRes.data?.data);
      setFeedbacks(fbRes.data?.data || []);

      if (user?.role === 'ADMIN') {
        api
          .get(`/admin/emergencies/${id}/candidates`)
          .then((res) => setCandidates(res.data?.data || []))
          .catch(() => {});
      }
    } catch (err) {
      addToast(getErrorMessage(err, 'Unable to load emergency details'), 'error');
    } finally {
      setLoading(false);
    }
  }, [id, user?.role, addToast]);

  useEffect(() => {
    loadData();
    const timer = setInterval(loadData, 15000);
    return () => clearInterval(timer);
  }, [loadData]);

  const handleCancel = async () => {
    if (!window.confirm('Are you sure you want to cancel this request?')) return;
    try {
      await api.post(`/emergencies/${id}/cancel`, { reason: 'Cancelled by user' });
      addToast('Request cancelled', 'info');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const handleRematch = async () => {
    try {
      await api.post(`/admin/emergencies/${id}/rematch`);
      addToast('Manual volunteer rematch triggered', 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const handleManualAssign = async (volunteerProfileId, volunteerName) => {
    setAssigningVolId(volunteerProfileId);
    try {
      await api.post(`/admin/emergencies/${id}/assign`, {
        volunteerProfileId,
        reason: 'Manual coordinator dispatch via Admin console',
      });
      addToast(`Assigned ${volunteerName} to this emergency`, 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    } finally {
      setAssigningVolId(null);
    }
  };

  const submitFeedback = async (e) => {
    e.preventDefault();
    setSubmittingFeedback(true);
    try {
      await api.post('/feedback', {
        emergencyId: Number(id),
        rating,
        comment,
        responseHelpful: true,
      });
      addToast('Thank you for your feedback!', 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    } finally {
      setSubmittingFeedback(false);
    }
  };

  if (loading) {
    return (
      <Layout title="Emergency Tracking">
        <SkeletonBlock height="h-40" />
        <SkeletonBlock height="h-80" />
      </Layout>
    );
  }

  if (!detail) {
    return (
      <Layout title="Emergency Not Found">
        <SectionCard>
          <p className="py-8 text-center text-sm text-slate-600">Emergency record not found or access denied.</p>
        </SectionCard>
      </Layout>
    );
  }

  const { emergency, activeAssignment, assignments, assignmentHistory, logs } = detail;
  const displayAssignment =
    activeAssignment || (assignments || []).find((a) => a.status === 'COMPLETED') || null;
  const activeStepIdx = Math.max(0, STATUS_FLOW.indexOf(emergency.status));
  const canCancel =
    (user?.id === emergency.reporterId || user?.role === 'ADMIN') &&
    !['RESOLVED', 'CANCELLED'].includes(emergency.status);

  return (
    <Layout
      title={`${emergency.emergencyCode} — ${emergency.title}`}
      subtitle={`${emergency.categoryName} • Reported ${new Date(emergency.createdAt).toLocaleString()}`}
      actions={
        <div className="flex items-center gap-2">
          <button
            onClick={loadData}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-[#101D35] hover:bg-slate-50"
          >
            <RefreshCw className="h-3.5 w-3.5" /> Refresh
          </button>
          {user?.role === 'ADMIN' && !['RESOLVED', 'CANCELLED'].includes(emergency.status) && (
            <button
              onClick={handleRematch}
              className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#1D4ED8]"
            >
              Rematch Volunteer
            </button>
          )}
          {canCancel && (
            <button
              onClick={handleCancel}
              className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100"
            >
              <XCircle className="h-3.5 w-3.5" /> Cancel
            </button>
          )}
        </div>
      }
    >
      <SectionCard>
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <StatusBadge value={emergency.severity} />
              <StatusBadge value={emergency.status} />
              {emergency.possibleDuplicateOfId && (
                <span className="rounded-md bg-amber-100 px-2.5 py-0.5 text-xs font-semibold text-amber-800">
                  Flagged near #{emergency.possibleDuplicateOfId}
                </span>
              )}
            </div>
            <span className="text-xs font-medium text-slate-500">Reporter: {emergency.reporterName}</span>
          </div>

          {emergency.status !== 'CANCELLED' && (
            <div className="grid grid-cols-2 sm:grid-cols-6 gap-2.5 pt-1">
              {STATUS_FLOW.map((step, idx) => {
                const done = idx <= activeStepIdx;
                return (
                  <div
                    key={step}
                    className={`rounded-lg border p-2.5 text-center transition ${
                      done
                        ? 'border-teal-200 bg-teal-50 text-[#101D35]'
                        : 'border-slate-100 bg-[#F5F7FB] text-slate-400'
                    }`}
                  >
                    <div className="flex justify-center mb-1">
                      <CheckCircle2 className={`h-4 w-4 ${done ? 'text-[#0D9488]' : 'text-slate-300'}`} />
                    </div>
                    <p className="text-[10px] font-bold tracking-tight">{step.replaceAll('_', ' ')}</p>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </SectionCard>

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-7 space-y-6">
          <SectionCard title="Incident Details & Geospatial Pin" subtitle={emergency.address}>
            <div className="space-y-4">
              <p className="text-sm text-slate-700 leading-relaxed">{emergency.description}</p>
              {emergency.aiSummary && (
                <div className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-xs text-slate-600">
                  <strong className="text-[#101D35]">Operational Summary:</strong> {emergency.aiSummary}
                </div>
              )}
              <MapPicker
                center={[emergency.latitude, emergency.longitude]}
                zoom={14}
                height="270px"
                pins={[
                  {
                    id: emergency.id,
                    lat: emergency.latitude,
                    lng: emergency.longitude,
                    type: emergency.severity === 'CRITICAL' ? 'critical' : 'emergency',
                    title: emergency.title,
                    subtitle: emergency.address,
                    badge: emergency.status,
                  },
                ]}
              />
            </div>
          </SectionCard>

          <SectionCard
            title={
              <span className="inline-flex items-center gap-2">
                <Cpu className="h-4 w-4 text-[#2563EB]" />
                Assigned Volunteer & Matching Explanation
              </span>
            }
            action={displayAssignment && <StatusBadge value={displayAssignment.status} />}
          >
            {displayAssignment ? (
              <div className="space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-teal-50/70 border border-teal-200 p-4">
                  <div>
                    <p className="text-sm font-bold text-[#101D35] flex items-center gap-1.5">
                      <ShieldCheck className="h-4 w-4 text-[#0D9488]" />
                      {displayAssignment.volunteerName}
                    </p>
                    <p className="text-xs text-slate-600 mt-0.5">
                      Attempt #{displayAssignment.attemptNumber} • {displayAssignment.distanceKm} km away
                      {displayAssignment.vehicleType ? ` • ${displayAssignment.vehicleType}` : ''}
                      {displayAssignment.volunteerPhone ? ` • ${displayAssignment.volunteerPhone}` : ''}
                    </p>
                  </div>
                  <div className="text-right">
                    <span className="text-2xl font-extrabold text-[#0D9488] tabular-nums">
                      {displayAssignment.matchScore.toFixed(1)}
                    </span>
                    <span className="block text-[10px] font-semibold uppercase text-teal-900">
                      Match Score / 100
                    </span>
                  </div>
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  {[
                    { label: 'Skill (40%)', score: displayAssignment.skillScore },
                    { label: 'Proximity (30%)', score: displayAssignment.proximityScore },
                    { label: 'Availability (20%)', score: displayAssignment.availabilityScore },
                    { label: 'Reliability (10%)', score: displayAssignment.reliabilityScore },
                  ].map((f) => (
                    <div key={f.label} className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-center">
                      <p className="text-[11px] font-medium text-slate-500">{f.label}</p>
                      <p className="mt-1 text-lg font-bold text-[#101D35] tabular-nums">{f.score.toFixed(0)}</p>
                    </div>
                  ))}
                </div>

                <p className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-xs text-slate-700">
                  <strong className="text-[#101D35]">Selection Rationale:</strong> {displayAssignment.matchExplanation}
                </p>
              </div>
            ) : (
              <div className="rounded-lg border border-dashed border-slate-300 p-6 text-center text-xs text-slate-500">
                No active volunteer assignment at this moment. Inspect the audit trail for pool or escalation updates.
              </div>
            )}
          </SectionCard>

          {user?.role === 'ADMIN' && !['RESOLVED', 'CANCELLED'].includes(emergency.status) && (
            <SectionCard
              title="Admin Manual Dispatch Override"
              subtitle="Assign any verified volunteer even if outside their configured automatic service radius"
            >
              {candidates.length === 0 ? (
                <p className="text-xs text-slate-500 py-3">No verified active volunteers available on the platform.</p>
              ) : (
                <div className="space-y-2.5 max-h-80 overflow-y-auto pr-1">
                  {candidates.map((c) => (
                    <div
                      key={c.volunteerProfileId}
                      className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-xs"
                    >
                      <div className="space-y-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-bold text-[#101D35]">{c.fullName}</span>
                          <StatusBadge value={c.availabilityStatus} />
                          {c.withinRadius ? (
                            <span className="rounded bg-teal-50 border border-teal-200 px-1.5 py-0.5 text-[10px] font-semibold text-[#0D9488]">
                              Within {c.serviceRadiusKm} km radius
                            </span>
                          ) : (
                            <span className="rounded bg-amber-50 border border-amber-200 px-1.5 py-0.5 text-[10px] font-semibold text-amber-800">
                              {c.distanceKm} km away (outside {c.serviceRadiusKm} km radius)
                            </span>
                          )}
                        </div>
                        <p className="text-[11px] text-slate-600">
                          {c.city || 'Location set'} • Skills: {c.skills.join(', ') || 'General'} • Reliability{' '}
                          {c.reliabilityScore}/100
                        </p>
                      </div>
                      <button
                        type="button"
                        disabled={assigningVolId === c.volunteerProfileId}
                        onClick={() => handleManualAssign(c.volunteerProfileId, c.fullName)}
                        className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-[#2563EB] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8] disabled:opacity-60 shrink-0"
                      >
                        <UserPlus className="h-3.5 w-3.5" />
                        {assigningVolId === c.volunteerProfileId ? 'Assigning...' : 'Assign Volunteer'}
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </SectionCard>
          )}
        </div>

        <div className="lg:col-span-5 space-y-6">
          <SectionCard title="Assignment & Reassignment History" subtitle="Every matching attempt and transition">
            {assignmentHistory.length === 0 ? (
              <p className="text-xs text-slate-500">No assignment attempts recorded yet.</p>
            ) : (
              <div className="space-y-2.5">
                {assignmentHistory.map((h) => (
                  <div key={h.id} className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-xs space-y-1">
                    <div className="flex items-center justify-between font-semibold">
                      <span className="text-[#101D35]">
                        Attempt #{h.attemptNumber}: {h.volunteerName}
                      </span>
                      <StatusBadge value={h.action} />
                    </div>
                    <p className="text-slate-600">{h.reason}</p>
                    <p className="text-[10px] text-slate-400 tabular-nums">
                      Score: {h.score.toFixed(1)} • {new Date(h.createdAt).toLocaleString()}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </SectionCard>

          <SectionCard
            title="Emergency Audit Trail"
            action={<Clock className="h-4 w-4 text-slate-400" />}
          >
            <div className="space-y-3 max-h-72 overflow-y-auto pr-1">
              {logs.map((l) => (
                <div key={l.id} className="border-l-2 border-[#0D9488] pl-3 py-0.5 text-xs">
                  <p className="font-semibold text-[#101D35]">
                    {l.eventType.replaceAll('_', ' ')}{' '}
                    <span className="text-slate-400 font-normal">by {l.actorName}</span>
                  </p>
                  <p className="text-slate-600">{l.details}</p>
                  <p className="text-[10px] text-slate-400 tabular-nums">
                    {new Date(l.createdAt).toLocaleString()}
                  </p>
                </div>
              ))}
            </div>
          </SectionCard>

          {user?.id === emergency.reporterId && feedbacks.length === 0 && (
            <SectionCard title="Submit Response Feedback" subtitle="Helps update responder reliability scores">
              <form onSubmit={submitFeedback} className="space-y-3">
                <div className="flex items-center gap-1.5">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <button
                      key={star}
                      type="button"
                      onClick={() => setRating(star)}
                      className="p-1"
                      aria-label={`Rate ${star} stars`}
                    >
                      <Star
                        className={`h-6 w-6 ${
                          star <= rating ? 'fill-amber-400 text-amber-400' : 'text-slate-300'
                        }`}
                      />
                    </button>
                  ))}
                </div>
                <textarea
                  rows={2}
                  value={comment}
                  onChange={(e) => setComment(e.target.value)}
                  placeholder="Share how the volunteer support went..."
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs focus:border-[#2563EB] focus:outline-none"
                />
                <button
                  type="submit"
                  disabled={submittingFeedback}
                  className="w-full rounded-lg bg-[#2563EB] py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8]"
                >
                  {submittingFeedback ? 'Submitting...' : 'Submit Feedback'}
                </button>
              </form>
            </SectionCard>
          )}

          {feedbacks.length > 0 && (
            <SectionCard title="Citizen Feedback">
              {feedbacks.map((fb) => (
                <div key={fb.id} className="text-xs text-slate-700 space-y-1">
                  <div className="font-semibold text-amber-600">
                    {'★'.repeat(fb.rating)} ({fb.rating}/5)
                  </div>
                  {fb.comment && <p>{fb.comment}</p>}
                </div>
              ))}
            </SectionCard>
          )}
        </div>
      </div>
    </Layout>
  );
}
