import React from 'react';
import { PhoneCall, ShieldAlert } from 'lucide-react';

export default function DisclaimerBanner({ compact = false }) {
  if (compact) {
    return (
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-200/80 bg-amber-50/70 px-4 py-2.5 text-xs text-amber-950">
        <div className="flex items-center gap-2">
          <ShieldAlert className="h-4 w-4 shrink-0 text-amber-600" />
          <span>
            <strong>Coordination Notice:</strong> Rescue Bridge connects citizens with community responders and is{' '}
            <strong>not a substitute for official emergency services</strong>.
          </span>
        </div>
        <span className="inline-flex items-center gap-1.5 font-semibold text-amber-900">
          <PhoneCall className="h-3.5 w-3.5 text-amber-700" /> Call 112 / 911 in life-threatening emergencies
        </span>
      </div>
    );
  }

  return (
    <div className="rounded-xl border border-amber-200 bg-amber-50/90 p-4 text-sm text-amber-950 shadow-soft">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-start gap-3">
          <div className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-amber-100 text-amber-700">
            <ShieldAlert className="h-5 w-5" />
          </div>
          <div>
            <p className="font-semibold text-amber-950">Community Emergency Coordination Disclaimer</p>
            <p className="text-xs sm:text-sm text-amber-900/90 mt-0.5">
              Rescue Bridge coordinates verified nearby volunteers, blood donors, and community transport. It is{' '}
              <strong>not a replacement for professional ambulance, police, or fire dispatch</strong>.
            </p>
          </div>
        </div>
        <div className="inline-flex items-center gap-2 self-start sm:self-center rounded-lg bg-[#101D35] px-3.5 py-2 text-xs font-semibold text-white shrink-0">
          <PhoneCall className="h-3.5 w-3.5 text-teal-400" />
          Dial 112 / 911 for Critical Danger
        </div>
      </div>
    </div>
  );
}
