import React from 'react';

export default function Logo({ compact = false, dark = false }) {
  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <div className="relative flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-[#2563EB] to-[#0D9488] text-white shadow-sm ring-1 ring-white/15">
        <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.1">
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            d="M12 21s-7-4.35-9-9.5C1.35 7.25 4.2 3.5 8 3.5c2.05 0 3.45 1.05 4 2.1.55-1.05 1.95-2.1 4-2.1 3.8 0 6.65 3.75 5 8-2 5.15-9 9.5-9 9.5z"
          />
          <path strokeLinecap="round" strokeLinejoin="round" d="M7.5 11.5h2l1.3-2.3 2.1 4.4 1.3-2.1h2.3" />
        </svg>
      </div>
      {!compact && (
        <div className="leading-tight">
          <span className={`text-[17px] font-bold tracking-tight ${dark ? 'text-white' : 'text-[#101D35]'}`}>
            Rescue<span className={dark ? 'text-teal-400' : 'text-[#0D9488]'}>Bridge</span>
          </span>
          <span
            className={`block text-[10px] font-semibold uppercase tracking-[0.14em] ${
              dark ? 'text-slate-400' : 'text-slate-500'
            }`}
          >
            Response Command
          </span>
        </div>
      )}
    </div>
  );
}
