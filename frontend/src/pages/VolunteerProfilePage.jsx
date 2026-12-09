import React, { useEffect, useState } from 'react';
import { Save, ShieldCheck } from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import { SectionCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';

export default function VolunteerProfilePage() {
  const { addToast } = useToast();
  const [skills, setSkills] = useState([]);
  const [verificationStatus, setVerificationStatus] = useState('PENDING');
  const [saving, setSaving] = useState(false);

  const [form, setForm] = useState({
    serviceRadiusKm: 15,
    certificationSummary: '',
    governmentIdRef: '',
    vehicleType: '',
    vehiclePlate: '',
    skillCodes: [],
  });

  useEffect(() => {
    Promise.all([api.get('/skills'), api.get('/volunteers/me')]).then(([skillsRes, profRes]) => {
      setSkills(skillsRes.data?.data || []);
      const p = profRes.data?.data;
      if (p) {
        setVerificationStatus(p.verificationStatus);
        setForm({
          serviceRadiusKm: p.serviceRadiusKm,
          certificationSummary: p.certificationSummary || '',
          governmentIdRef: p.governmentIdRef || '',
          vehicleType: p.vehicleType || '',
          vehiclePlate: p.vehiclePlate || '',
          skillCodes: (p.skills || []).map((s) => s.code),
        });
      }
    });
  }, []);

  const toggleSkill = (code) => {
    setForm((f) => ({
      ...f,
      skillCodes: f.skillCodes.includes(code)
        ? f.skillCodes.filter((c) => c !== code)
        : [...f.skillCodes, code],
    }));
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.put('/volunteers/me', form);
      addToast('Volunteer skills and service radius saved!', 'success');
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Layout
      title="Volunteer Skills, Credentials & Service Radius"
      subtitle="Configure your responder expertise and coverage radius used by the matching engine."
    >
      <SectionCard
        className="max-w-3xl"
        title={
          <span className="inline-flex items-center gap-2">
            <ShieldCheck className="h-5 w-5 text-[#0D9488]" />
            Responder Profile Configuration
          </span>
        }
        action={<StatusBadge value={verificationStatus} />}
      >
        <form onSubmit={handleSave} className="space-y-5">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Service Radius: <span className="text-[#2563EB] font-bold">{form.serviceRadiusKm} km</span>
            </label>
            <input
              type="range"
              min="1"
              max="100"
              value={form.serviceRadiusKm}
              onChange={(e) => setForm({ ...form, serviceRadiusKm: Number(e.target.value) })}
              className="w-full accent-[#2563EB]"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Government / Org Credential ID</label>
              <input
                type="text"
                value={form.governmentIdRef}
                onChange={(e) => setForm({ ...form, governmentIdRef: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Certifications Summary</label>
              <input
                type="text"
                value={form.certificationSummary}
                onChange={(e) => setForm({ ...form, certificationSummary: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Vehicle Type</label>
              <input
                type="text"
                value={form.vehicleType}
                onChange={(e) => setForm({ ...form, vehicleType: e.target.value })}
                placeholder="Sedan, SUV, Two-Wheeler"
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Vehicle Registration Plate</label>
              <input
                type="text"
                value={form.vehiclePlate}
                onChange={(e) => setForm({ ...form, vehiclePlate: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-2">Verified / Active Skills</label>
            <div className="grid gap-2.5 sm:grid-cols-2">
              {skills.map((s) => {
                const selected = form.skillCodes.includes(s.code);
                return (
                  <button
                    key={s.code}
                    type="button"
                    onClick={() => toggleSkill(s.code)}
                    className={`rounded-lg border p-3 text-left transition ${
                      selected
                        ? 'border-[#0D9488] bg-teal-50/70 text-[#101D35]'
                        : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                    }`}
                  >
                    <p className="text-xs font-bold">{s.name}</p>
                    <p className="text-[11px] text-slate-500 mt-0.5">{s.description}</p>
                  </button>
                );
              })}
            </div>
          </div>

          <button
            type="submit"
            disabled={saving}
            className="inline-flex items-center gap-2 rounded-lg bg-[#2563EB] px-6 py-2.5 text-sm font-semibold text-white hover:bg-[#1D4ED8] transition"
          >
            <Save className="h-4 w-4" />
            {saving ? 'Saving...' : 'Save Volunteer Profile'}
          </button>
        </form>
      </SectionCard>
    </Layout>
  );
}
