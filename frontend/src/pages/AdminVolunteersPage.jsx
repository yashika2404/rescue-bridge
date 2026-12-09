import React, { useCallback, useEffect, useState } from 'react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import { SectionCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';

export default function AdminVolunteersPage() {
  const { addToast } = useToast();
  const [tab, setTab] = useState('volunteers');
  const [volunteers, setVolunteers] = useState([]);
  const [users, setUsers] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [categories, setCategories] = useState([]);

  const loadAll = useCallback(async () => {
    try {
      const [vRes, uRes, aRes, cRes] = await Promise.all([
        api.get('/admin/volunteers?page=0&size=50'),
        api.get('/admin/users?page=0&size=50'),
        api.get('/admin/assignments?page=0&size=50'),
        api.get('/admin/categories'),
      ]);
      setVolunteers(vRes.data?.data?.content || []);
      setUsers(uRes.data?.data?.content || []);
      setAssignments(aRes.data?.data?.content || []);
      setCategories(cRes.data?.data || []);
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  }, [addToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const verifyVolunteer = async (id, status) => {
    try {
      await api.patch(`/admin/volunteers/${id}/verify`, { status, notes: `Updated to ${status} by admin` });
      addToast(`Volunteer ${status}`, 'success');
      loadAll();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const toggleUserStatus = async (userId, nextStatus) => {
    try {
      await api.patch(`/admin/users/${userId}/status?status=${nextStatus}`);
      addToast(`User status updated to ${nextStatus}`, 'success');
      loadAll();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const toggleCategory = async (catId, active) => {
    try {
      await api.patch(`/admin/categories/${catId}/toggle?active=${active}`);
      addToast('Category updated', 'success');
      loadAll();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  return (
    <Layout
      title="Volunteer, User & Category Governance"
      subtitle="Verify responder credentials, manage account status, inspect assignments, and configure categories."
    >
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'volunteers', label: `Volunteers (${volunteers.length})` },
          { id: 'users', label: `All Users (${users.length})` },
          { id: 'assignments', label: `Assignments (${assignments.length})` },
          { id: 'categories', label: `Categories (${categories.length})` },
        ].map((t) => (
          <button
            key={t.id}
            onClick={() => setTab(t.id)}
            className={`rounded-lg px-4 py-2 text-xs font-semibold transition ${
              tab === t.id
                ? 'bg-[#2563EB] text-white shadow-sm'
                : 'border border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'volunteers' && (
        <SectionCard title="Volunteer Verification & Reliability Directory" noPadding>
          <div className="overflow-x-auto p-5">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2.5 pr-3 font-semibold">Volunteer</th>
                  <th className="py-2.5 pr-3 font-semibold">Skills</th>
                  <th className="py-2.5 pr-3 font-semibold">Radius</th>
                  <th className="py-2.5 pr-3 font-semibold">Reliability</th>
                  <th className="py-2.5 pr-3 font-semibold">Status</th>
                  <th className="py-2.5 font-semibold">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {volunteers.map((v) => (
                  <tr key={v.id} className="hover:bg-slate-50/60">
                    <td className="py-3 pr-3">
                      <p className="font-bold text-[#101D35]">{v.fullName}</p>
                      <p className="text-slate-500">{v.email}</p>
                    </td>
                    <td className="py-3 pr-3 max-w-xs text-slate-700">
                      {(v.skills || []).map((s) => s.name).join(', ')}
                    </td>
                    <td className="py-3 pr-3 tabular-nums">{v.serviceRadiusKm} km</td>
                    <td className="py-3 pr-3 font-semibold tabular-nums">{v.reliabilityScore}/100</td>
                    <td className="py-3 pr-3">
                      <StatusBadge value={v.verificationStatus} />
                    </td>
                    <td className="py-3 space-x-2 whitespace-nowrap">
                      {v.verificationStatus !== 'VERIFIED' && (
                        <button
                          onClick={() => verifyVolunteer(v.id, 'VERIFIED')}
                          className="rounded-md bg-[#0D9488] px-2.5 py-1 font-semibold text-white hover:bg-[#0F766E]"
                        >
                          Verify
                        </button>
                      )}
                      {v.verificationStatus !== 'REJECTED' && (
                        <button
                          onClick={() => verifyVolunteer(v.id, 'REJECTED')}
                          className="rounded-md border border-rose-200 bg-rose-50 px-2.5 py-1 font-semibold text-rose-700 hover:bg-rose-100"
                        >
                          Reject
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </SectionCard>
      )}

      {tab === 'users' && (
        <SectionCard title="Registered Accounts" noPadding>
          <div className="overflow-x-auto p-5">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2.5 pr-3 font-semibold">Name</th>
                  <th className="py-2.5 pr-3 font-semibold">Email</th>
                  <th className="py-2.5 pr-3 font-semibold">Role</th>
                  <th className="py-2.5 pr-3 font-semibold">Status</th>
                  <th className="py-2.5 font-semibold">Account Control</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {users.map((u) => (
                  <tr key={u.id} className="hover:bg-slate-50/60">
                    <td className="py-3 pr-3 font-bold text-[#101D35]">{u.fullName}</td>
                    <td className="py-3 pr-3 text-slate-600">{u.email}</td>
                    <td className="py-3 pr-3 font-semibold">{u.role}</td>
                    <td className="py-3 pr-3">
                      <StatusBadge value={u.accountStatus} />
                    </td>
                    <td className="py-3">
                      {u.role !== 'ADMIN' &&
                        (u.accountStatus === 'ACTIVE' ? (
                          <button
                            onClick={() => toggleUserStatus(u.id, 'SUSPENDED')}
                            className="rounded-md border border-rose-200 bg-rose-50 px-2.5 py-1 font-semibold text-rose-700 hover:bg-rose-100"
                          >
                            Suspend
                          </button>
                        ) : (
                          <button
                            onClick={() => toggleUserStatus(u.id, 'ACTIVE')}
                            className="rounded-md bg-[#0D9488] px-2.5 py-1 font-semibold text-white"
                          >
                            Reactivate
                          </button>
                        ))}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </SectionCard>
      )}

      {tab === 'assignments' && (
        <SectionCard title="Dispatch & Assignment Ledger" noPadding>
          <div className="overflow-x-auto p-5">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2.5 pr-3 font-semibold">Emergency</th>
                  <th className="py-2.5 pr-3 font-semibold">Volunteer</th>
                  <th className="py-2.5 pr-3 font-semibold">Attempt</th>
                  <th className="py-2.5 pr-3 font-semibold">Score</th>
                  <th className="py-2.5 pr-3 font-semibold">Distance</th>
                  <th className="py-2.5 font-semibold">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {assignments.map((a) => (
                  <tr key={a.id} className="hover:bg-slate-50/60">
                    <td className="py-3 pr-3 font-bold text-[#2563EB]">{a.emergencyCode}</td>
                    <td className="py-3 pr-3 text-[#101D35]">{a.volunteerName}</td>
                    <td className="py-3 pr-3 tabular-nums">#{a.attemptNumber}</td>
                    <td className="py-3 pr-3 font-semibold tabular-nums">{a.matchScore.toFixed(1)}</td>
                    <td className="py-3 pr-3 tabular-nums">{a.distanceKm} km</td>
                    <td className="py-3">
                      <StatusBadge value={a.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </SectionCard>
      )}

      {tab === 'categories' && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {categories.map((c) => (
            <SectionCard key={c.id}>
              <div className="space-y-3">
                <div className="flex items-start justify-between">
                  <div>
                    <p className="text-sm font-bold text-[#101D35]">{c.name}</p>
                    <p className="text-[11px] font-mono text-slate-500">{c.code}</p>
                  </div>
                  <StatusBadge value={c.defaultSeverity} />
                </div>
                <p className="text-xs text-slate-600">{c.description}</p>
                <button
                  onClick={() => toggleCategory(c.id, !c.active)}
                  className={`w-full rounded-lg py-2 text-xs font-semibold transition ${
                    c.active
                      ? 'border border-slate-200 bg-[#F5F7FB] text-slate-700 hover:bg-slate-100'
                      : 'bg-[#0D9488] text-white'
                  }`}
                >
                  {c.active ? 'Disable Category' : 'Enable Category'}
                </button>
              </div>
            </SectionCard>
          ))}
        </div>
      )}
    </Layout>
  );
}
