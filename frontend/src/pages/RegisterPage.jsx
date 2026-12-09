import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle2, Eye, EyeOff, LocateFixed, ShieldCheck, UserPlus } from 'lucide-react';
import Logo from '../components/Logo';
import DisclaimerBanner from '../components/DisclaimerBanner';
import api, { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function RegisterPage() {
  const { register } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const initialRole = searchParams.get('role') === 'VOLUNTEER' ? 'VOLUNTEER' : 'CITIZEN';

  const [skills, setSkills] = useState([]);
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    role: initialRole,
    latitude: 28.6139,
    longitude: 77.209,
    address: '',
    city: 'New Delhi',
    serviceRadiusKm: 15,
    certificationSummary: '',
    governmentIdRef: '',
    vehicleType: '',
    vehiclePlate: '',
    skillCodes: ['FIRST_AID', 'COMMUNITY_SUPPORT'],
  });

  useEffect(() => {
    api
      .get('/skills')
      .then((res) => setSkills(res.data?.data || []))
      .catch(() => {});
  }, []);

  const detectLocation = () => {
    if (!navigator.geolocation) {
      addToast('Browser geolocation is unavailable. Using default coordinates.', 'error');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setForm((f) => ({
          ...f,
          latitude: Number(pos.coords.latitude.toFixed(6)),
          longitude: Number(pos.coords.longitude.toFixed(6)),
        }));
        addToast('Location detected successfully', 'success');
      },
      () => addToast('Location permission denied. Please enter coordinates or address manually.', 'error')
    );
  };

  const toggleSkill = (code) => {
    setForm((f) => ({
      ...f,
      skillCodes: f.skillCodes.includes(code)
        ? f.skillCodes.filter((c) => c !== code)
        : [...f.skillCodes, code],
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password.length < 8) {
      setError('Password must be at least 8 characters long.');
      return;
    }
    setSubmitting(true);
    try {
      const data = await register(form);
      addToast('Account created successfully!', 'success');
      if (data.user.role === 'VOLUNTEER') navigate('/volunteer/dashboard');
      else navigate('/citizen/dashboard');
    } catch (err) {
      setError(getErrorMessage(err, 'Registration failed.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F5F7FB] grid lg:grid-cols-12">
      {/* Left Sidebar Panel */}
      <div className="hidden lg:flex lg:col-span-4 bg-[#101D35] text-white flex-col justify-between p-10">
        <Link to="/">
          <Logo dark />
        </Link>

        <div className="space-y-6 my-auto py-8">
          <div className="overflow-hidden rounded-xl border border-white/15">
            <img
              src="/images/first-aid-care.jpg"
              alt="Community responder providing first-aid assistance"
              className="h-52 w-full object-cover"
            />
          </div>
          <div className="space-y-2">
            <h2 className="text-xl font-bold">Join the Rescue Bridge Response Network</h2>
            <p className="text-sm text-slate-300 leading-relaxed">
              Register as a Citizen to request community assistance or onboard as a Volunteer Responder to support
              people nearby.
            </p>
          </div>
          <ul className="space-y-2 text-xs text-slate-300">
            <li className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-teal-400" /> Weighted skill + distance dispatch
            </li>
            <li className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-teal-400" /> Admin-verified responder credentials
            </li>
            <li className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-teal-400" /> Consent-gated blood donor privacy
            </li>
          </ul>
        </div>

        <p className="text-xs text-slate-400">Rescue Bridge is a coordination platform, not a replacement for 112/911.</p>
      </div>

      {/* Right Form Panel */}
      <div className="lg:col-span-8 py-8 px-4 sm:px-8 flex flex-col justify-center">
        <div className="mx-auto w-full max-w-2xl space-y-5">
          <div className="lg:hidden flex justify-center">
            <Link to="/">
              <Logo />
            </Link>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-6 sm:p-8 shadow-card space-y-6">
            <div>
              <h1 className="text-2xl font-bold text-[#101D35]">Create your Rescue Bridge account</h1>
              <p className="mt-1 text-sm text-slate-500">
                Choose your role and complete your profile to enter the platform
              </p>
            </div>

            {/* Role Toggle */}
            <div className="grid grid-cols-2 gap-3 rounded-xl bg-[#F5F7FB] p-1.5 border border-slate-200">
              {[
                { value: 'CITIZEN', label: 'Citizen', desc: 'Report & track requests' },
                { value: 'VOLUNTEER', label: 'Volunteer Responder', desc: 'Assist nearby citizens' },
              ].map((opt) => (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => setForm((f) => ({ ...f, role: opt.value }))}
                  className={`rounded-lg px-4 py-2.5 text-left transition ${
                    form.role === opt.value
                      ? 'bg-white text-[#101D35] shadow-sm ring-1 ring-[#2563EB]/30'
                      : 'text-slate-600 hover:text-[#101D35]'
                  }`}
                >
                  <p className="text-sm font-bold">{opt.label}</p>
                  <p className="text-[11px] text-slate-500">{opt.desc}</p>
                </button>
              ))}
            </div>

            {error && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name *</label>
                  <input
                    type="text"
                    required
                    value={form.fullName}
                    onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                    placeholder="Priya Sharma"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone Number</label>
                  <input
                    type="tel"
                    value={form.phone}
                    onChange={(e) => setForm({ ...form, phone: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                    placeholder="+91-9876543210"
                  />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Email *</label>
                  <input
                    type="email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                    placeholder="priya@example.com"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Password (min 8 chars) *</label>
                  <div className="relative">
                    <input
                      type={showPassword ? 'text' : 'password'}
                      required
                      minLength={8}
                      value={form.password}
                      onChange={(e) => setForm({ ...form, password: e.target.value })}
                      className="w-full rounded-lg border border-slate-300 px-3.5 pr-10 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                      placeholder="Minimum 8 characters"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword((s) => !s)}
                      className="absolute right-3 top-2.5 text-slate-400 hover:text-slate-600"
                    >
                      {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                    </button>
                  </div>
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                  <input
                    type="text"
                    value={form.city}
                    onChange={(e) => setForm({ ...form, city: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Address / Locality</label>
                  <input
                    type="text"
                    value={form.address}
                    onChange={(e) => setForm({ ...form, address: e.target.value })}
                    className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#2563EB] focus:outline-none"
                    placeholder="Sector 14, Main Road"
                  />
                </div>
              </div>

              <div className="rounded-xl border border-slate-200 bg-[#F5F7FB] p-3.5 space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-700">GPS Coordinates</span>
                  <button
                    type="button"
                    onClick={detectLocation}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-white border border-slate-200 px-2.5 py-1 text-xs font-semibold text-[#2563EB] hover:bg-blue-50"
                  >
                    <LocateFixed className="h-3.5 w-3.5" /> Detect Current Location
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-3">
                  <input
                    type="number"
                    step="any"
                    value={form.latitude}
                    onChange={(e) => setForm({ ...form, latitude: parseFloat(e.target.value) || 0 })}
                    className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-mono"
                    placeholder="Latitude"
                  />
                  <input
                    type="number"
                    step="any"
                    value={form.longitude}
                    onChange={(e) => setForm({ ...form, longitude: parseFloat(e.target.value) || 0 })}
                    className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-mono"
                    placeholder="Longitude"
                  />
                </div>
              </div>

              {form.role === 'VOLUNTEER' && (
                <div className="space-y-4 rounded-xl border border-teal-200 bg-teal-50/40 p-4">
                  <div className="flex items-center gap-2 text-sm font-bold text-[#101D35]">
                    <ShieldCheck className="h-4 w-4 text-[#0D9488]" />
                    Volunteer Onboarding & Credentials
                  </div>
                  <p className="text-xs text-slate-600">
                    New volunteer profiles begin in <strong>PENDING</strong> status until an administrator verifies your
                    credentials.
                  </p>

                  <div className="grid gap-4 sm:grid-cols-2">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">
                        Service Radius ({form.serviceRadiusKm} km)
                      </label>
                      <input
                        type="range"
                        min="2"
                        max="60"
                        value={form.serviceRadiusKm}
                        onChange={(e) => setForm({ ...form, serviceRadiusKm: Number(e.target.value) })}
                        className="w-full accent-[#0D9488]"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">ID / Credential Ref</label>
                      <input
                        type="text"
                        value={form.governmentIdRef}
                        onChange={(e) => setForm({ ...form, governmentIdRef: e.target.value })}
                        className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                        placeholder="e.g., Red Cross ID #RC-8821"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Certifications & Experience</label>
                    <input
                      type="text"
                      value={form.certificationSummary}
                      onChange={(e) => setForm({ ...form, certificationSummary: e.target.value })}
                      className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                      placeholder="CPR, First Aid, Trauma scene safety..."
                    />
                  </div>

                  <div className="grid gap-4 sm:grid-cols-2">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Vehicle Type (optional)</label>
                      <input
                        type="text"
                        value={form.vehicleType}
                        onChange={(e) => setForm({ ...form, vehicleType: e.target.value })}
                        className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                        placeholder="Sedan, SUV, Two-Wheeler"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Vehicle Plate (optional)</label>
                      <input
                        type="text"
                        value={form.vehiclePlate}
                        onChange={(e) => setForm({ ...form, vehiclePlate: e.target.value })}
                        className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                        placeholder="DL-01-XX-1234"
                      />
                    </div>
                  </div>

                  {skills.length > 0 && (
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-2">Select Your Skills</label>
                      <div className="flex flex-wrap gap-2">
                        {skills.map((s) => {
                          const active = form.skillCodes.includes(s.code);
                          return (
                            <button
                              key={s.code}
                              type="button"
                              onClick={() => toggleSkill(s.code)}
                              className={`rounded-md border px-3 py-1.5 text-xs font-semibold transition ${
                                active
                                  ? 'border-[#0D9488] bg-[#0D9488] text-white'
                                  : 'border-slate-300 bg-white text-slate-700 hover:border-[#0D9488]'
                              }`}
                            >
                              {s.name}
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  )}
                </div>
              )}

              <button
                type="submit"
                disabled={submitting}
                className="flex w-full items-center justify-center gap-2 rounded-lg bg-[#2563EB] py-3 text-sm font-semibold text-white shadow-sm hover:bg-[#1D4ED8] disabled:opacity-60 transition"
              >
                <UserPlus className="h-4 w-4" />
                {submitting ? 'Creating account...' : 'Create Account'}
              </button>
            </form>

            <p className="text-center text-sm text-slate-600">
              Already registered?{' '}
              <Link to="/login" className="font-semibold text-[#2563EB] hover:underline">
                Sign in here
              </Link>
            </p>
          </div>

          <DisclaimerBanner compact />
        </div>
      </div>
    </div>
  );
}
