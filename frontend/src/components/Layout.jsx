import React, { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Activity,
  AlertOctagon,
  BarChart3,
  Bell,
  Car,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Droplets,
  Flame,
  LayoutDashboard,
  LogOut,
  Menu,
  ShieldCheck,
  UserCircle2,
  Users,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';
import Logo from './Logo';
import DisclaimerBanner from './DisclaimerBanner';
import { useAuth } from '../context/AuthContext';
import { useNotifications } from '../context/NotificationContext';

export default function Layout({ title, subtitle, actions, children }) {
  const { user, logout } = useAuth();
  const { notifications, unreadCount, wsConnected, markAsRead, markAllAsRead } = useNotifications();
  const navigate = useNavigate();

  const [mobileOpen, setMobileOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem('rescue_bridge_sidebar_collapsed') === 'true');
  const [notifOpen, setNotifOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  const notifRef = useRef(null);
  const profileRef = useRef(null);

  useEffect(() => {
    localStorage.setItem('rescue_bridge_sidebar_collapsed', String(collapsed));
  }, [collapsed]);

  useEffect(() => {
    const handleOutside = (e) => {
      if (notifRef.current && !notifRef.current.contains(e.target)) setNotifOpen(false);
      if (profileRef.current && !profileRef.current.contains(e.target)) setProfileOpen(false);
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, []);

  const navItems = [];
  if (user?.role === 'CITIZEN') {
    navItems.push(
      { to: '/citizen/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/emergencies/report', label: 'Report Emergency', icon: AlertOctagon },
      { to: '/emergencies', label: 'My Requests', icon: Activity },
      { to: '/blood-donors', label: 'Blood Donors', icon: Droplets },
      { to: '/transport', label: 'Transport', icon: Car },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'Profile', icon: UserCircle2 }
    );
  } else if (user?.role === 'VOLUNTEER') {
    navItems.push(
      { to: '/volunteer/dashboard', label: 'Command Hub', icon: LayoutDashboard },
      { to: '/volunteer/profile', label: 'Skills & Radius', icon: ShieldCheck },
      { to: '/emergencies/report', label: 'Report Incident', icon: AlertOctagon },
      { to: '/blood-donors', label: 'Blood Donors', icon: Droplets },
      { to: '/transport', label: 'Transport Jobs', icon: Car },
      { to: '/notifications', label: 'Notifications', icon: Bell },
      { to: '/profile', label: 'Account', icon: UserCircle2 }
    );
  } else if (user?.role === 'ADMIN') {
    navItems.push(
      { to: '/admin/dashboard', label: 'Operations', icon: LayoutDashboard },
      { to: '/admin/volunteers', label: 'Governance', icon: Users },
      { to: '/emergencies', label: 'All Emergencies', icon: AlertOctagon },
      { to: '/analytics', label: 'Analytics', icon: BarChart3 },
      { to: '/heatmap', label: 'Geospatial Heatmap', icon: Flame },
      { to: '/blood-donors', label: 'Blood Network', icon: Droplets },
      { to: '/transport', label: 'Transport', icon: Car },
      { to: '/profile', label: 'Profile', icon: UserCircle2 }
    );
  }

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const initials = (user?.fullName || 'LS')
    .split(' ')
    .map((p) => p[0])
    .slice(0, 2)
    .join('')
    .toUpperCase();

  const renderLinks = (onNavigate, isCollapsed = false) => (
    <nav className="space-y-1 px-3 py-4">
      {navItems.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === '/emergencies'}
            onClick={onNavigate}
            title={isCollapsed ? item.label : undefined}
            className={({ isActive }) =>
              `flex items-center ${isCollapsed ? 'justify-center px-2' : 'gap-3 px-3.5'} rounded-lg py-2.5 text-[13px] font-medium transition-all duration-150 ${
                isActive
                  ? 'bg-[#2563EB] text-white shadow-sm'
                  : 'text-slate-300 hover:bg-white/10 hover:text-white'
              }`
            }
          >
            <Icon className="h-[18px] w-[18px] shrink-0" />
            {!isCollapsed && <span className="truncate">{item.label}</span>}
          </NavLink>
        );
      })}
    </nav>
  );

  return (
    <div className="min-h-screen bg-[#F5F7FB] flex">
      {/* Desktop Collapsible Navy Sidebar */}
      <aside
        className={`hidden lg:flex lg:flex-col lg:fixed lg:inset-y-0 bg-[#101D35] text-white transition-all duration-200 z-40 border-r border-slate-800 ${
          collapsed ? 'lg:w-20' : 'lg:w-64'
        }`}
      >
        <div
          className={`flex h-16 items-center border-b border-white/10 ${
            collapsed ? 'justify-center px-2 gap-1' : 'justify-between px-4'
          }`}
        >
          <Link to="/" className="overflow-hidden shrink-0">
            <Logo compact={collapsed} dark />
          </Link>
          {!collapsed && (
            <button
              onClick={() => setCollapsed(true)}
              className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white transition"
              aria-label="Collapse sidebar"
              title="Collapse sidebar"
            >
              <ChevronLeft className="h-4 w-4" />
            </button>
          )}
        </div>

        {collapsed && (
          <div className="flex justify-center pt-2.5">
            <button
              onClick={() => setCollapsed(false)}
              className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white transition"
              aria-label="Expand sidebar"
              title="Expand sidebar"
            >
              <ChevronRight className="h-4 w-4" />
            </button>
          </div>
        )}

        <div className="flex-1 overflow-y-auto">{renderLinks(undefined, collapsed)}</div>

        <div className="border-t border-white/10 p-3 space-y-2.5">
          {!collapsed && (
            <div className="flex items-center justify-between px-1 text-[11px]">
              <span className="inline-flex items-center gap-1.5">
                {wsConnected ? (
                  <>
                    <Wifi className="h-3.5 w-3.5 text-teal-400" />
                    <span className="text-teal-300 font-medium">WebSocket Live</span>
                  </>
                ) : (
                  <>
                    <WifiOff className="h-3.5 w-3.5 text-slate-400" />
                    <span className="text-slate-400">Polling Sync</span>
                  </>
                )}
              </span>
              <span className="rounded bg-white/10 px-1.5 py-0.5 text-[10px] font-semibold tracking-wider text-slate-200">
                {user?.role}
              </span>
            </div>
          )}

          <button
            onClick={handleLogout}
            title="Sign Out"
            className={`flex w-full items-center ${
              collapsed ? 'justify-center px-2' : 'gap-2.5 px-3'
            } rounded-lg py-2 text-xs font-semibold text-slate-300 hover:bg-rose-500/20 hover:text-rose-200 transition`}
          >
            <LogOut className="h-4 w-4 shrink-0" />
            {!collapsed && <span>Sign Out</span>}
          </button>
        </div>
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div className="fixed inset-0 bg-[#101D35]/60 backdrop-blur-sm" onClick={() => setMobileOpen(false)} />
          <aside className="fixed inset-y-0 left-0 w-72 bg-[#101D35] text-white shadow-xl flex flex-col">
            <div className="flex h-16 items-center justify-between px-5 border-b border-white/10">
              <Logo dark />
              <button onClick={() => setMobileOpen(false)} className="p-1.5 text-slate-400 hover:text-white">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="flex-1 overflow-y-auto">{renderLinks(() => setMobileOpen(false))}</div>
            <div className="border-t border-white/10 p-4">
              <button
                onClick={handleLogout}
                className="flex w-full items-center justify-center gap-2 rounded-lg bg-rose-500/20 py-2.5 text-sm font-semibold text-rose-200"
              >
                <LogOut className="h-4 w-4" /> Sign Out
              </button>
            </div>
          </aside>
        </div>
      )}

      {/* Main Content Shell */}
      <div
        className={`flex-1 flex flex-col min-w-0 transition-all duration-200 ${
          collapsed ? 'lg:pl-20' : 'lg:pl-64'
        }`}
      >
        <header className="sticky top-0 z-30 border-b border-slate-200/90 bg-white/95 backdrop-blur-md">
          <div className="flex h-16 items-center justify-between px-4 sm:px-6 lg:px-8 gap-4">
            <div className="flex items-center gap-3 min-w-0 flex-1">
              <button
                onClick={() => setMobileOpen(true)}
                className="lg:hidden rounded-lg p-2 text-slate-600 hover:bg-slate-100"
                aria-label="Open menu"
              >
                <Menu className="h-5 w-5" />
              </button>
              <div className="min-w-0">
                <h1 className="truncate text-base sm:text-lg font-bold text-[#101D35]">{title}</h1>
                {subtitle && <p className="hidden xl:block truncate text-xs text-slate-500">{subtitle}</p>}
              </div>
            </div>

            <div className="flex items-center gap-2 sm:gap-3 shrink-0 whitespace-nowrap">
              {actions}

              {/* Notification Menu */}
              <div className="relative" ref={notifRef}>
                <button
                  type="button"
                  onClick={() => {
                    setNotifOpen((o) => !o);
                    setProfileOpen(false);
                  }}
                  className="relative rounded-lg border border-slate-200 bg-white p-2 text-slate-600 hover:bg-slate-50 hover:text-[#101D35] transition"
                  aria-label="Notifications"
                >
                  <Bell className="h-[18px] w-[18px]" />
                  {unreadCount > 0 && (
                    <span className="absolute -top-1 -right-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-rose-600 px-1 text-[10px] font-bold text-white">
                      {unreadCount > 99 ? '99+' : unreadCount}
                    </span>
                  )}
                </button>

                {notifOpen && (
                  <div className="absolute right-0 mt-2 w-80 sm:w-96 rounded-xl border border-slate-200 bg-white shadow-elevated z-50 overflow-hidden">
                    <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                      <span className="text-xs font-bold uppercase tracking-wider text-[#101D35]">
                        Notifications ({unreadCount} unread)
                      </span>
                      {unreadCount > 0 && (
                        <button
                          onClick={markAllAsRead}
                          className="text-[11px] font-semibold text-[#2563EB] hover:underline"
                        >
                          Mark all read
                        </button>
                      )}
                    </div>
                    <div className="max-h-72 overflow-y-auto divide-y divide-slate-100">
                      {notifications.length === 0 ? (
                        <p className="py-6 text-center text-xs text-slate-500">No notifications yet.</p>
                      ) : (
                        notifications.slice(0, 6).map((n) => (
                          <div
                            key={n.id}
                            onClick={() => {
                              if (!n.read) markAsRead(n.id);
                              setNotifOpen(false);
                              if (n.actionUrl) navigate(n.actionUrl);
                            }}
                            className={`cursor-pointer px-4 py-3 hover:bg-slate-50 transition ${
                              n.read ? 'bg-white' : 'bg-blue-50/40'
                            }`}
                          >
                            <p className="text-xs font-semibold text-[#101D35]">{n.title}</p>
                            <p className="text-[11px] text-slate-600 line-clamp-2 mt-0.5">{n.message}</p>
                          </div>
                        ))
                      )}
                    </div>
                    <Link
                      to="/notifications"
                      onClick={() => setNotifOpen(false)}
                      className="block border-t border-slate-100 bg-slate-50 py-2.5 text-center text-xs font-semibold text-[#2563EB] hover:bg-slate-100"
                    >
                      Open Notification Centre
                    </Link>
                  </div>
                )}
              </div>

              {/* Profile Menu */}
              <div className="relative" ref={profileRef}>
                <button
                  type="button"
                  onClick={() => {
                    setProfileOpen((o) => !o);
                    setNotifOpen(false);
                  }}
                  className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 hover:bg-slate-50 transition"
                >
                  <span className="flex h-7 w-7 items-center justify-center rounded-md bg-[#101D35] text-[11px] font-bold text-white">
                    {initials}
                  </span>
                  <span className="hidden md:block text-left max-w-[140px]">
                    <span className="block truncate text-xs font-semibold text-[#101D35] leading-tight">
                      {user?.fullName}
                    </span>
                    <span className="block text-[10px] text-slate-500 leading-tight">{user?.role}</span>
                  </span>
                  <ChevronDown className="h-3.5 w-3.5 text-slate-400 hidden md:block" />
                </button>

                {profileOpen && (
                  <div className="absolute right-0 mt-2 w-56 rounded-xl border border-slate-200 bg-white shadow-elevated z-50 py-1.5">
                    <div className="border-b border-slate-100 px-4 py-2.5">
                      <p className="truncate text-xs font-bold text-[#101D35]">{user?.fullName}</p>
                      <p className="truncate text-[11px] text-slate-500">{user?.email}</p>
                    </div>
                    <Link
                      to="/profile"
                      onClick={() => setProfileOpen(false)}
                      className="flex items-center gap-2 px-4 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
                    >
                      <UserCircle2 className="h-4 w-4 text-slate-500" /> Profile & Location
                    </Link>
                    {user?.role === 'VOLUNTEER' && (
                      <Link
                        to="/volunteer/profile"
                        onClick={() => setProfileOpen(false)}
                        className="flex items-center gap-2 px-4 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
                      >
                        <ShieldCheck className="h-4 w-4 text-[#0D9488]" /> Skills & Radius
                      </Link>
                    )}
                    <button
                      onClick={handleLogout}
                      className="flex w-full items-center gap-2 border-t border-slate-100 mt-1 px-4 py-2 text-xs font-semibold text-rose-600 hover:bg-rose-50"
                    >
                      <LogOut className="h-4 w-4" /> Sign Out
                    </button>
                  </div>
                )}
              </div>
            </div>
          </div>
        </header>

        <main className="flex-1 px-4 sm:px-6 lg:px-8 py-6 space-y-6 max-w-[1380px] w-full mx-auto animate-fade-in">
          <DisclaimerBanner compact />
          {children}
        </main>
      </div>
    </div>
  );
}
