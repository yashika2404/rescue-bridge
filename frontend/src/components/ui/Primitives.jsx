import React, { useEffect, useState } from 'react';

export function useAnimatedNumber(targetValue, duration = 450) {
  const isNum = typeof targetValue === 'number' && !Number.isNaN(targetValue);
  const [display, setDisplay] = useState(isNum ? 0 : targetValue);

  useEffect(() => {
    if (!isNum) {
      setDisplay(targetValue);
      return;
    }
    const startVal = 0;
    const startTime = performance.now();
    let rafId;

    const tick = (now) => {
      const elapsed = Math.min(1, (now - startTime) / duration);
      const eased = 1 - Math.pow(1 - elapsed, 3);
      const current = startVal + (targetValue - startVal) * eased;
      setDisplay(Number.isInteger(targetValue) ? Math.round(current) : Number(current.toFixed(1)));
      if (elapsed < 1) rafId = requestAnimationFrame(tick);
    };

    rafId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(rafId);
  }, [targetValue, duration, isNum]);

  return display;
}

export function StatCard({ label, value, suffix = '', hint, icon: Icon, tone = 'blue' }) {
  const animated = useAnimatedNumber(typeof value === 'number' ? value : null);
  const shown = typeof value === 'number' ? `${animated}${suffix}` : value;

  const toneMap = {
    blue: 'bg-blue-50 text-[#2563EB] ring-blue-100',
    teal: 'bg-teal-50 text-[#0D9488] ring-teal-100',
    navy: 'bg-slate-100 text-[#101D35] ring-slate-200',
    amber: 'bg-amber-50 text-amber-700 ring-amber-100',
    rose: 'bg-rose-50 text-rose-600 ring-rose-100',
  };

  return (
    <div className="rounded-xl border border-slate-200/90 bg-white p-5 shadow-soft hover:shadow-card hover:border-slate-300/90 transition-all duration-200">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">{label}</p>
          <p className="mt-2 text-2xl sm:text-[26px] font-bold tracking-tight text-[#101D35] tabular-nums">
            {shown}
          </p>
          {hint && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
        </div>
        {Icon && (
          <div
            className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ring-1 ${
              toneMap[tone] || toneMap.blue
            }`}
          >
            <Icon className="h-5 w-5" />
          </div>
        )}
      </div>
    </div>
  );
}

export function SectionCard({ title, subtitle, action, children, className = '', noPadding = false }) {
  return (
    <section className={`rounded-xl border border-slate-200/90 bg-white shadow-soft ${className}`}>
      {(title || action) && (
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 px-5 py-4">
          <div>
            {title && <h2 className="text-[15px] font-bold text-[#101D35]">{title}</h2>}
            {subtitle && <p className="text-xs text-slate-500 mt-0.5">{subtitle}</p>}
          </div>
          {action && <div className="shrink-0">{action}</div>}
        </div>
      )}
      <div className={noPadding ? '' : 'p-5'}>{children}</div>
    </section>
  );
}

export function EmptyState({ icon: Icon, title, description, action }) {
  return (
    <div className="rounded-xl border border-dashed border-slate-300 bg-slate-50/50 p-8 text-center space-y-3">
      {Icon && (
        <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-xl bg-white border border-slate-200 text-slate-500 shadow-sm">
          <Icon className="h-5 w-5" />
        </div>
      )}
      <div className="space-y-1">
        <p className="text-sm font-semibold text-[#101D35]">{title}</p>
        {description && <p className="text-xs text-slate-500 max-w-sm mx-auto leading-relaxed">{description}</p>}
      </div>
      {action && <div className="pt-1">{action}</div>}
    </div>
  );
}

export function SkeletonGrid({ count = 4, cols = 'lg:grid-cols-4' }) {
  return (
    <div className={`grid gap-4 sm:grid-cols-2 ${cols}`}>
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="rounded-xl border border-slate-200 bg-white p-5 shadow-soft animate-pulse space-y-3">
          <div className="h-3 w-24 rounded bg-slate-200" />
          <div className="h-7 w-16 rounded bg-slate-200" />
          <div className="h-2.5 w-32 rounded bg-slate-100" />
        </div>
      ))}
    </div>
  );
}

export function SkeletonBlock({ height = 'h-64' }) {
  return (
    <div className={`w-full rounded-xl border border-slate-200 bg-white p-5 shadow-soft animate-pulse ${height}`}>
      <div className="h-4 w-40 rounded bg-slate-200 mb-4" />
      <div className="h-3/4 w-full rounded-lg bg-slate-100" />
    </div>
  );
}
