import React from 'react';

const STYLES = {
  REPORTED: 'bg-slate-100 text-slate-700 border-slate-200',
  UNDER_REVIEW: 'bg-amber-50 text-amber-800 border-amber-200',
  MATCHING_VOLUNTEERS: 'bg-blue-50 text-blue-700 border-blue-200',
  VOLUNTEER_ASSIGNED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  ACCEPTED: 'bg-teal-50 text-teal-800 border-teal-200',
  IN_PROGRESS: 'bg-blue-50 text-blue-800 border-blue-200',
  RESOLVED: 'bg-teal-100/80 text-teal-900 border-teal-300',
  COMPLETED: 'bg-teal-100/80 text-teal-900 border-teal-300',
  CANCELLED: 'bg-slate-100 text-slate-500 border-slate-200',
  PENDING: 'bg-amber-50 text-amber-800 border-amber-200',
  VERIFIED: 'bg-teal-50 text-teal-800 border-teal-200',
  REJECTED: 'bg-rose-50 text-rose-700 border-rose-200',
  TIMED_OUT: 'bg-orange-50 text-orange-800 border-orange-200',
  CRITICAL: 'bg-rose-50 text-rose-800 border-rose-200',
  HIGH: 'bg-orange-50 text-orange-800 border-orange-200',
  MEDIUM: 'bg-amber-50 text-amber-800 border-amber-200',
  LOW: 'bg-slate-100 text-slate-700 border-slate-200',
  ACTIVE: 'bg-teal-50 text-teal-800 border-teal-200',
  SUSPENDED: 'bg-rose-50 text-rose-700 border-rose-200',
  AVAILABLE_NOW: 'bg-teal-50 text-teal-800 border-teal-200',
  ON_CALL: 'bg-blue-50 text-blue-700 border-blue-200',
  BUSY: 'bg-amber-50 text-amber-800 border-amber-200',
  OFFLINE: 'bg-slate-100 text-slate-600 border-slate-200',
  OPEN: 'bg-blue-50 text-blue-700 border-blue-200',
  DECLINED: 'bg-rose-50 text-rose-700 border-rose-200',
  FULFILLED: 'bg-teal-100/80 text-teal-900 border-teal-300',
  REQUESTED: 'bg-slate-100 text-slate-700 border-slate-200',
  ASSIGNED: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  EN_ROUTE: 'bg-blue-50 text-blue-800 border-blue-200',
};

const DOTS = {
  CRITICAL: 'bg-rose-500',
  HIGH: 'bg-orange-500',
  AVAILABLE_NOW: 'bg-teal-500',
  IN_PROGRESS: 'bg-blue-600',
  RESOLVED: 'bg-teal-600',
  COMPLETED: 'bg-teal-600',
  VERIFIED: 'bg-teal-600',
  PENDING: 'bg-amber-500',
  REJECTED: 'bg-rose-500',
  SUSPENDED: 'bg-rose-500',
};

export default function StatusBadge({ value }) {
  if (!value) return null;
  const cls = STYLES[value] || 'bg-slate-100 text-slate-700 border-slate-200';
  const dot = DOTS[value];
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-md border px-2 py-0.5 text-[11px] font-semibold tracking-tight whitespace-nowrap ${cls}`}
    >
      {dot && <span className={`h-1.5 w-1.5 rounded-full ${dot}`} />}
      {String(value).replaceAll('_', ' ')}
    </span>
  );
}
