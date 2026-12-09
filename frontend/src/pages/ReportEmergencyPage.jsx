import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AlertTriangle, LocateFixed, Send, Sparkles } from 'lucide-react';
import Layout from '../components/Layout';
import MapPicker from '../components/MapPicker';
import { SectionCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function ReportEmergencyPage() {
  const { user } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [categories, setCategories] = useState([]);
  const [duplicates, setDuplicates] = useState([]);
  const [aiHint, setAiHint] = useState(null);
  const [analyzing, setAnalyzing] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const [form, setForm] = useState({
    categoryCode: searchParams.get('category') || 'MEDICAL_EMERGENCY',
    title: '',
    description: '',
    severity: 'HIGH',
    latitude: user?.latitude || 28.6139,
    longitude: user?.longitude || 77.209,
    address: user?.address || '',
    area: user?.city || 'New Delhi',
    imageUrl: '',
  });

  useEffect(() => {
    api.get('/categories').then((res) => {
      const list = res.data?.data || [];
      setCategories(list);
      if (!searchParams.get('category') && list.length > 0) {
        setForm((f) => ({ ...f, categoryCode: list[0].code, severity: list[0].defaultSeverity }));
      }
    });
  }, [searchParams]);

  useEffect(() => {
    if (!form.categoryCode || !form.latitude || !form.longitude) return;
    api
      .get('/emergencies/duplicates-check', {
        params: {
          categoryCode: form.categoryCode,
          latitude: form.latitude,
          longitude: form.longitude,
        },
      })
      .then((res) => setDuplicates(res.data?.data || []))
      .catch(() => setDuplicates([]));
  }, [form.categoryCode, form.latitude, form.longitude]);

  const detectLocation = () => {
    if (!navigator.geolocation) {
      addToast('Geolocation not supported. Click on the map to pin your location.', 'error');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setForm((f) => ({
          ...f,
          latitude: Number(pos.coords.latitude.toFixed(6)),
          longitude: Number(pos.coords.longitude.toFixed(6)),
        }));
        addToast('Current GPS location applied', 'success');
      },
      () => addToast('Location permission denied. Please click directly on the map.', 'error')
    );
  };

  const handleImageUpload = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 1500000) {
      addToast('Image must be smaller than 1.5 MB', 'error');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => setForm((f) => ({ ...f, imageUrl: reader.result }));
    reader.readAsDataURL(file);
  };

  const runAiAssist = async () => {
    if (!form.description || form.description.trim().length < 10) {
      addToast('Enter at least 10 characters in description first.', 'info');
      return;
    }
    setAnalyzing(true);
    try {
      const res = await api.post('/ai/analyze-emergency', {
        title: form.title,
        description: form.description,
      });
      const result = res.data?.data;
      setAiHint(result);
      if (result?.suggestedCategoryCode) {
        setForm((f) => ({ ...f, categoryCode: result.suggestedCategoryCode }));
      }
    } catch {
      addToast('AI classification helper unavailable right now.', 'error');
    } finally {
      setAnalyzing(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const res = await api.post('/emergencies', form);
      const created = res.data?.data?.emergency;
      addToast('Emergency submitted! Matching nearby verified volunteers.', 'success');
      navigate(`/emergencies/${created.id}`);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to submit emergency report.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Layout
      title="Report Emergency / Request Assistance"
      subtitle="Submit incident details and pin coordinates for immediate weighted volunteer matching."
    >
      <div className="grid gap-6 lg:grid-cols-12">
        <SectionCard className="lg:col-span-7" title="Incident Details" subtitle="Provide clear operational details for responders">
          <form onSubmit={handleSubmit} className="space-y-5">
            {error && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 p-3 text-sm text-rose-800">{error}</div>
            )}

            {duplicates.length > 0 && (
              <div className="rounded-lg border border-amber-300 bg-amber-50 p-4 text-xs text-amber-950 space-y-1">
                <div className="flex items-center gap-2 font-bold">
                  <AlertTriangle className="h-4 w-4 text-amber-600" />
                  Possible Duplicate Report Detected Nearby
                </div>
                <p>
                  {duplicates[0].emergencyCode} ({duplicates[0].title}) was already reported{' '}
                  {duplicates[0].distanceMeters}m away. You can still submit if this is a distinct incident.
                </p>
              </div>
            )}

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Category *</label>
                <select
                  value={form.categoryCode}
                  onChange={(e) => {
                    const chosen = categories.find((c) => c.code === e.target.value);
                    setForm((f) => ({
                      ...f,
                      categoryCode: e.target.value,
                      severity: chosen?.defaultSeverity || f.severity,
                    }));
                  }}
                  className="w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                >
                  {categories.map((c) => (
                    <option key={c.code} value={c.code}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Severity *</label>
                <select
                  value={form.severity}
                  onChange={(e) => setForm({ ...form, severity: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                >
                  <option value="CRITICAL">CRITICAL (Immediate Life/Safety Support)</option>
                  <option value="HIGH">HIGH (Urgent Assistance)</option>
                  <option value="MEDIUM">MEDIUM (Standard Urgent Help)</option>
                  <option value="LOW">LOW (General Community Help)</option>
                </select>
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Incident Title *</label>
              <input
                type="text"
                required
                minLength={5}
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                placeholder="e.g., Minor two-wheeler accident near Metro Gate 2"
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
              />
            </div>

            <div>
              <div className="flex items-center justify-between mb-1">
                <label className="block text-xs font-semibold text-slate-700">Detailed Description *</label>
                <button
                  type="button"
                  onClick={runAiAssist}
                  disabled={analyzing}
                  className="inline-flex items-center gap-1 rounded-md bg-blue-50 px-2.5 py-1 text-[11px] font-semibold text-[#2563EB] hover:bg-blue-100"
                >
                  <Sparkles className="h-3 w-3" />
                  {analyzing ? 'Analyzing...' : 'Smart Categorize'}
                </button>
              </div>
              <textarea
                required
                minLength={10}
                rows={4}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                placeholder="Describe what happened, number of people affected, and immediate assistance needed..."
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
              />
            </div>

            {aiHint && (
              <div className="rounded-lg border border-teal-200 bg-teal-50/50 p-3.5 text-xs space-y-1.5">
                <div className="flex items-center justify-between font-semibold text-[#101D35]">
                  <span>Assistant Suggestion ({aiHint.aiProvider})</span>
                  <span className="text-[#0D9488]">Suggested: {aiHint.suggestedCategoryCode}</span>
                </div>
                <p className="text-slate-700">{aiHint.conciseSummary}</p>
                <p className="text-[11px] text-slate-500 italic">{aiHint.disclaimer}</p>
              </div>
            )}

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Address / Landmark *</label>
                <input
                  type="text"
                  required
                  value={form.address}
                  onChange={(e) => setForm({ ...form, address: e.target.value })}
                  placeholder="Street, landmark, floor..."
                  className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Area / Neighborhood</label>
                <input
                  type="text"
                  value={form.area}
                  onChange={(e) => setForm({ ...form, area: e.target.value })}
                  placeholder="Connaught Place"
                  className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Optional Photo Evidence</label>
              <input
                type="file"
                accept="image/*"
                onChange={handleImageUpload}
                className="block w-full text-xs text-slate-500 file:mr-3 file:rounded-lg file:border-0 file:bg-slate-100 file:px-3 file:py-2 file:text-xs file:font-semibold file:text-[#101D35] hover:file:bg-slate-200"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="flex w-full items-center justify-center gap-2 rounded-lg bg-rose-600 py-3 text-sm font-semibold text-white shadow-sm hover:bg-rose-700 disabled:opacity-60 transition"
            >
              <Send className="h-4 w-4" />
              {submitting ? 'Submitting & Matching Volunteers...' : 'Submit Emergency Request'}
            </button>
          </form>
        </SectionCard>

        <SectionCard
          className="lg:col-span-5"
          title="Pin Incident Location"
          subtitle="Auto-detect GPS or click directly on the map"
          action={
            <button
              type="button"
              onClick={detectLocation}
              className="inline-flex items-center gap-1.5 rounded-lg border border-blue-200 bg-blue-50 px-3 py-1.5 text-xs font-semibold text-[#2563EB] hover:bg-blue-100"
            >
              <LocateFixed className="h-3.5 w-3.5" /> Use GPS
            </button>
          }
        >
          <div className="space-y-4">
            <MapPicker
              selectedPosition={[form.latitude, form.longitude]}
              onSelectPosition={(lat, lng) => setForm((f) => ({ ...f, latitude: lat, longitude: lng }))}
              height="380px"
            />

            <div className="grid grid-cols-2 gap-3 text-xs">
              <div className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-2.5">
                <span className="text-slate-500 block">Latitude</span>
                <input
                  type="number"
                  step="any"
                  value={form.latitude}
                  onChange={(e) => setForm({ ...form, latitude: parseFloat(e.target.value) || 0 })}
                  className="mt-0.5 w-full bg-transparent font-mono font-semibold text-[#101D35] focus:outline-none"
                />
              </div>
              <div className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-2.5">
                <span className="text-slate-500 block">Longitude</span>
                <input
                  type="number"
                  step="any"
                  value={form.longitude}
                  onChange={(e) => setForm({ ...form, longitude: parseFloat(e.target.value) || 0 })}
                  className="mt-0.5 w-full bg-transparent font-mono font-semibold text-[#101D35] focus:outline-none"
                />
              </div>
            </div>
          </div>
        </SectionCard>
      </div>
    </Layout>
  );
}
