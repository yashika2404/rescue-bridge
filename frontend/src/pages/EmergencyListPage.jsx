import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertOctagon, MapPin, Plus, Search } from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, SkeletonGrid } from '../components/ui/Primitives';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function EmergencyListPage() {
  const { user } = useAuth();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  useEffect(() => {
    const endpoint = user?.role === 'ADMIN' ? '/admin/emergencies' : '/emergencies/my';
    api
      .get(endpoint, {
        params: {
          page: 0,
          size: 50,
          ...(user?.role === 'ADMIN' && statusFilter ? { status: statusFilter } : {}),
          ...(user?.role === 'ADMIN' && search ? { search } : {}),
        },
      })
      .then((res) => setItems(res.data?.data?.content || []))
      .finally(() => setLoading(false));
  }, [user, statusFilter, search]);

  const filtered =
    user?.role === 'ADMIN'
      ? items
      : items.filter((e) => {
          const matchesStatus = !statusFilter || e.status === statusFilter;
          const q = search.toLowerCase();
          const matchesSearch =
            !q ||
            e.title.toLowerCase().includes(q) ||
            e.emergencyCode.toLowerCase().includes(q) ||
            e.address.toLowerCase().includes(q);
          return matchesStatus && matchesSearch;
        });

  return (
    <Layout
      title={user?.role === 'ADMIN' ? 'All Platform Emergencies' : 'My Emergency & Assistance Requests'}
      subtitle="Track live assignment status, volunteer match scores, and complete incident logs."
      actions={
        <Link
          to="/emergencies/report"
          className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8] transition"
        >
          <Plus className="h-4 w-4" /> New Request
        </Link>
      }
    >
      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="absolute left-3.5 top-2.5 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by code, title, or address..."
            className="w-full rounded-lg border border-slate-300 bg-white pl-10 pr-4 py-2 text-sm focus:border-[#2563EB] focus:outline-none"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm focus:border-[#2563EB] focus:outline-none"
        >
          <option value="">All Statuses</option>
          {['REPORTED', 'UNDER_REVIEW', 'VOLUNTEER_ASSIGNED', 'ACCEPTED', 'IN_PROGRESS', 'RESOLVED', 'CANCELLED'].map(
            (s) => (
              <option key={s} value={s}>
                {s.replaceAll('_', ' ')}
              </option>
            )
          )}
        </select>
      </div>

      {loading ? (
        <SkeletonGrid count={4} cols="md:grid-cols-2" />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={AlertOctagon}
          title="No emergency requests match your filter"
          description="Submit a new assistance request or clear your search filter to view records."
          action={
            <Link
              to="/emergencies/report"
              className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-4 py-2 text-xs font-semibold text-white"
            >
              Report Emergency
            </Link>
          }
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {filtered.map((e) => (
            <Link
              key={e.id}
              to={`/emergencies/${e.id}`}
              className="rounded-xl border border-slate-200 bg-white p-5 shadow-soft hover:border-[#2563EB] hover:shadow-card transition space-y-3"
            >
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span className="text-xs font-bold text-[#2563EB]">{e.emergencyCode}</span>
                  <h3 className="text-base font-bold text-[#101D35] mt-0.5">{e.title}</h3>
                </div>
                <div className="flex items-center gap-1.5">
                  <StatusBadge value={e.severity} />
                  <StatusBadge value={e.status} />
                </div>
              </div>
              <p className="text-xs text-slate-600 line-clamp-2">{e.description}</p>
              <div className="flex items-center justify-between pt-2.5 border-t border-slate-100 text-xs text-slate-500">
                <span className="inline-flex items-center gap-1 truncate max-w-[65%]">
                  <MapPin className="h-3.5 w-3.5 shrink-0 text-[#0D9488]" /> {e.address}
                </span>
                <span className="tabular-nums">{new Date(e.createdAt).toLocaleString()}</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </Layout>
  );
}
