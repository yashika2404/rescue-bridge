import React from 'react';
import { Link } from 'react-router-dom';
import { Bell, CheckCheck } from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, SectionCard } from '../components/ui/Primitives';
import { useNotifications } from '../context/NotificationContext';

export default function NotificationsPage() {
  const { notifications, unreadCount, markAsRead, markAllAsRead } = useNotifications();

  return (
    <Layout
      title="Notification Centre"
      subtitle="Real-time WebSocket and database-backed alerts for emergencies, matching, and status changes."
      actions={
        unreadCount > 0 && (
          <button
            onClick={markAllAsRead}
            className="inline-flex items-center gap-1.5 rounded-lg bg-[#2563EB] px-3.5 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8] transition"
          >
            <CheckCheck className="h-4 w-4" /> Mark All Read ({unreadCount})
          </button>
        )
      }
    >
      <SectionCard title={`Activity Feed (${notifications.length})`}>
        {notifications.length === 0 ? (
          <EmptyState
            icon={Bell}
            title="No notifications yet"
            description="Live updates will appear here as emergencies, volunteer assignments, and donor requests progress."
          />
        ) : (
          <div className="space-y-2.5">
            {notifications.map((n) => (
              <div
                key={n.id}
                className={`rounded-lg border p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 transition ${
                  n.read ? 'border-slate-200 bg-slate-50/40' : 'border-blue-200 bg-blue-50/40'
                }`}
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <StatusBadge value={n.type} />
                    <span className="text-[11px] text-slate-400 tabular-nums">
                      {new Date(n.createdAt).toLocaleString()}
                    </span>
                  </div>
                  <p className="text-sm font-bold text-[#101D35]">{n.title}</p>
                  <p className="text-xs text-slate-600">{n.message}</p>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  {n.actionUrl && (
                    <Link
                      to={n.actionUrl}
                      className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-[#101D35] hover:bg-slate-50"
                    >
                      Open
                    </Link>
                  )}
                  {!n.read && (
                    <button
                      onClick={() => markAsRead(n.id)}
                      className="rounded-lg bg-[#0D9488] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#0F766E]"
                    >
                      Mark Read
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </SectionCard>
    </Layout>
  );
}
