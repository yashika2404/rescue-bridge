import React, { useCallback, useEffect, useState } from 'react';
import { Check, Droplets, HeartPulse, LocateFixed, Search, X } from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import MapPicker from '../components/MapPicker';
import { EmptyState, SectionCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];

export default function BloodDonorPage() {
  const { user } = useAuth();
  const { addToast } = useToast();

  const [tab, setTab] = useState('search');
  const [searchBg, setSearchBg] = useState('');
  const [radiusKm, setRadiusKm] = useState(25);
  const [lat, setLat] = useState(user?.latitude || 28.6139);
  const [lng, setLng] = useState(user?.longitude || 77.209);
  const [donors, setDonors] = useState([]);
  const [outgoingRequests, setOutgoingRequests] = useState([]);
  const [incomingRequests, setIncomingRequests] = useState([]);
  const [selectedDonor, setSelectedDonor] = useState(null);
  const [requestForm, setRequestForm] = useState({
    hospitalName: '',
    address: '',
    unitsNeeded: 1,
    urgency: 'HIGH',
    notes: '',
  });

  const [donorForm, setDonorForm] = useState({
    bloodGroup: 'O+',
    latitude: user?.latitude || 28.6139,
    longitude: user?.longitude || 77.209,
    address: user?.address || '',
    city: user?.city || 'New Delhi',
    available: true,
    contactConsent: true,
    lastDonationDate: '',
    disclaimerAcknowledged: false,
  });

  const runSearch = useCallback(async () => {
    try {
      const res = await api.get('/blood-donors/search', {
        params: {
          ...(searchBg ? { bloodGroup: searchBg } : {}),
          latitude: lat,
          longitude: lng,
          radiusKm,
        },
      });
      setDonors(res.data?.data || []);
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  }, [searchBg, lat, lng, radiusKm, addToast]);

  const loadRequests = useCallback(async () => {
    try {
      const [outRes, inRes] = await Promise.all([
        api.get('/blood-donors/requests/my'),
        api.get('/blood-donors/requests/incoming'),
      ]);
      setOutgoingRequests(outRes.data?.data || []);
      setIncomingRequests(inRes.data?.data || []);
    } catch {
      // ignore
    }
  }, []);

  useEffect(() => {
    runSearch();
    loadRequests();
    api
      .get('/blood-donors/profile/me')
      .then((res) => {
        const d = res.data?.data;
        if (d) {
          setDonorForm({
            bloodGroup: d.bloodGroup,
            latitude: d.latitude,
            longitude: d.longitude,
            address: d.approximateArea || '',
            city: d.city || '',
            available: d.available,
            contactConsent: d.contactConsent,
            lastDonationDate: d.lastDonationDate || '',
            disclaimerAcknowledged: true,
          });
        }
      })
      .catch(() => {});
  }, [runSearch, loadRequests]);

  const detectGps = () => {
    navigator.geolocation?.getCurrentPosition(
      (pos) => {
        setLat(Number(pos.coords.latitude.toFixed(6)));
        setLng(Number(pos.coords.longitude.toFixed(6)));
        addToast('Location updated', 'success');
      },
      () => addToast('Location permission denied', 'error')
    );
  };

  const sendBloodRequest = async (e) => {
    e.preventDefault();
    try {
      await api.post('/blood-donors/requests', {
        donorProfileId: selectedDonor?.donorProfileId || null,
        bloodGroup: selectedDonor?.bloodGroup || searchBg || 'O+',
        unitsNeeded: requestForm.unitsNeeded,
        urgency: requestForm.urgency,
        hospitalName: requestForm.hospitalName,
        address: requestForm.address,
        latitude: lat,
        longitude: lng,
        notes: requestForm.notes,
      });
      addToast('Blood coordination request sent!', 'success');
      setSelectedDonor(null);
      setRequestForm({ hospitalName: '', address: '', unitsNeeded: 1, urgency: 'HIGH', notes: '' });
      loadRequests();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const saveDonorProfile = async (e) => {
    e.preventDefault();
    try {
      await api.post('/blood-donors/profile', {
        ...donorForm,
        lastDonationDate: donorForm.lastDonationDate || null,
      });
      addToast('Blood donor profile saved!', 'success');
      runSearch();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const respondRequest = async (reqId, decision) => {
    try {
      await api.patch(`/blood-donors/requests/${reqId}/respond?decision=${decision}`);
      addToast(`Request marked ${decision}`, 'success');
      loadRequests();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  return (
    <Layout
      title="Blood Donor Discovery & Coordination"
      subtitle="Locate nearby blood donors with donation-interval safeguards and consent-protected contact sharing."
    >
      {/* Editorial Hero Strip */}
      <div className="grid gap-4 lg:grid-cols-12 rounded-xl border border-slate-200 bg-white overflow-hidden shadow-soft">
        <div className="lg:col-span-4 h-40 lg:h-auto">
          <img
            src="/images/blood-support.jpg"
            alt="Clinical blood bank specialist checking blood units"
            className="h-full w-full object-cover"
          />
        </div>
        <div className="lg:col-span-8 p-5 flex flex-col justify-between gap-3">
          <div className="flex items-start gap-3">
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-rose-50 text-rose-600">
              <HeartPulse className="h-5 w-5" />
            </div>
            <div>
              <h2 className="text-sm font-bold text-[#101D35]">Clinical Eligibility & Privacy Safeguards</h2>
              <p className="text-xs text-slate-600 mt-1 leading-relaxed">
                Rescue Bridge applies a configurable minimum donation interval check (90 days),{' '}
                <strong>never declares a person medically eligible</strong>, and keeps donor phone/email private until
                the donor explicitly accepts a request with consent.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap gap-2">
            {[
              { id: 'search', label: 'Find Nearby Donors' },
              { id: 'requests', label: `Requests (${outgoingRequests.length + incomingRequests.length})` },
              { id: 'register', label: 'My Donor Registration' },
            ].map((t) => (
              <button
                key={t.id}
                onClick={() => setTab(t.id)}
                className={`rounded-lg px-4 py-2 text-xs font-semibold transition ${
                  tab === t.id
                    ? 'bg-[#2563EB] text-white shadow-sm'
                    : 'border border-slate-200 bg-[#F5F7FB] text-slate-700 hover:bg-slate-100'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {tab === 'search' && (
        <div className="space-y-6">
          <SectionCard>
            <div className="grid gap-4 sm:grid-cols-4 items-end">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Blood Group</label>
                <select
                  value={searchBg}
                  onChange={(e) => setSearchBg(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                >
                  <option value="">All Groups</option>
                  {BLOOD_GROUPS.map((bg) => (
                    <option key={bg} value={bg}>
                      {bg}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Radius ({radiusKm} km)</label>
                <input
                  type="range"
                  min="5"
                  max="100"
                  value={radiusKm}
                  onChange={(e) => setRadiusKm(Number(e.target.value))}
                  className="w-full accent-[#2563EB]"
                />
              </div>
              <button
                type="button"
                onClick={detectGps}
                className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-slate-300 px-3 py-2 text-xs font-semibold text-[#101D35] hover:bg-slate-50"
              >
                <LocateFixed className="h-4 w-4 text-[#0D9488]" /> Use My GPS
              </button>
              <button
                type="button"
                onClick={runSearch}
                className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-[#2563EB] px-4 py-2 text-xs font-semibold text-white hover:bg-[#1D4ED8]"
              >
                <Search className="h-4 w-4" /> Search Donors
              </button>
            </div>
          </SectionCard>

          <div className="grid gap-6 lg:grid-cols-12">
            <div className="lg:col-span-7 space-y-3">
              {donors.length === 0 ? (
                <EmptyState
                  icon={Droplets}
                  title="No available donors found"
                  description={`No donors matched your filter within ${radiusKm} km. Try widening the radius or selecting All Groups.`}
                />
              ) : (
                donors.map((d) => (
                  <div
                    key={d.donorProfileId}
                    className="rounded-xl border border-slate-200 bg-white p-5 shadow-soft space-y-3"
                  >
                    <div className="flex items-start justify-between">
                      <div className="flex items-center gap-3">
                        <div className="flex h-11 w-11 items-center justify-center rounded-lg bg-rose-50 border border-rose-200 text-rose-700 font-extrabold text-sm">
                          {d.bloodGroup}
                        </div>
                        <div>
                          <h3 className="text-sm font-bold text-[#101D35]">{d.displayName}</h3>
                          <p className="text-xs text-slate-500">
                            {d.approximateArea} • {d.distanceKm} km away
                          </p>
                        </div>
                      </div>
                      <span
                        className={`rounded-md border px-2.5 py-0.5 text-[11px] font-semibold ${
                          d.intervalCheckPassed
                            ? 'bg-teal-50 text-[#0D9488] border-teal-200'
                            : 'bg-amber-50 text-amber-800 border-amber-200'
                        }`}
                      >
                        {d.intervalCheckPassed ? 'Interval Check Passed' : 'Cooldown Window'}
                      </span>
                    </div>
                    <p className="text-xs text-slate-600">{d.eligibilityNote}</p>
                    <div className="flex items-center justify-between pt-2.5 border-t border-slate-100">
                      <span className="text-[11px] text-slate-500">
                        Contact protected until donor accepts with consent.
                      </span>
                      <button
                        onClick={() => setSelectedDonor(d)}
                        className="rounded-lg bg-rose-600 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-rose-700"
                      >
                        Request Coordination
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="lg:col-span-5 space-y-4">
              <MapPicker
                center={[lat, lng]}
                zoom={12}
                height="290px"
                pins={donors.map((d) => ({
                  id: d.donorProfileId,
                  lat: d.latitude,
                  lng: d.longitude,
                  type: 'donor',
                  title: `${d.bloodGroup} Donor — ${d.displayName}`,
                  subtitle: `${d.distanceKm} km away`,
                  badge: d.intervalCheckPassed ? 'Interval OK' : 'Cooldown',
                }))}
                legendItems={[{ label: 'Available Donor', color: '#BE123C' }]}
              />

              {selectedDonor && (
                <SectionCard
                  title={`Request ${selectedDonor.bloodGroup} from ${selectedDonor.displayName}`}
                  action={
                    <button type="button" onClick={() => setSelectedDonor(null)} className="text-slate-400">
                      <X className="h-4 w-4" />
                    </button>
                  }
                >
                  <form onSubmit={sendBloodRequest} className="space-y-3">
                    <input
                      type="text"
                      required
                      value={requestForm.hospitalName}
                      onChange={(e) => setRequestForm({ ...requestForm, hospitalName: e.target.value })}
                      placeholder="Hospital / Blood Bank Name"
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
                    />
                    <input
                      type="text"
                      required
                      value={requestForm.address}
                      onChange={(e) => setRequestForm({ ...requestForm, address: e.target.value })}
                      placeholder="Hospital Address"
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
                    />
                    <div className="grid grid-cols-2 gap-2">
                      <input
                        type="number"
                        min="1"
                        max="10"
                        value={requestForm.unitsNeeded}
                        onChange={(e) => setRequestForm({ ...requestForm, unitsNeeded: Number(e.target.value) })}
                        className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
                      />
                      <select
                        value={requestForm.urgency}
                        onChange={(e) => setRequestForm({ ...requestForm, urgency: e.target.value })}
                        className="rounded-lg border border-slate-300 px-3 py-2 text-xs"
                      >
                        <option value="CRITICAL">CRITICAL</option>
                        <option value="HIGH">HIGH</option>
                        <option value="MEDIUM">MEDIUM</option>
                      </select>
                    </div>
                    <textarea
                      rows={2}
                      value={requestForm.notes}
                      onChange={(e) => setRequestForm({ ...requestForm, notes: e.target.value })}
                      placeholder="Patient ward / notes..."
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
                    />
                    <button
                      type="submit"
                      className="w-full rounded-lg bg-rose-600 py-2 text-xs font-semibold text-white hover:bg-rose-700"
                    >
                      Send Blood Request
                    </button>
                  </form>
                </SectionCard>
              )}
            </div>
          </div>
        </div>
      )}

      {tab === 'requests' && (
        <div className="grid gap-6 lg:grid-cols-2">
          <SectionCard title={`My Sent Requests (${outgoingRequests.length})`}>
            {outgoingRequests.length === 0 ? (
              <p className="text-xs text-slate-500 py-6 text-center">No outgoing blood requests.</p>
            ) : (
              <div className="space-y-3">
                {outgoingRequests.map((r) => (
                  <div key={r.id} className="rounded-lg border border-slate-200 p-4 text-xs space-y-1.5">
                    <div className="flex items-center justify-between font-bold">
                      <span>
                        {r.bloodGroup} ({r.unitsNeeded} unit) — {r.hospitalName}
                      </span>
                      <StatusBadge value={r.status} />
                    </div>
                    <p className="text-slate-600">Donor: {r.donorName || 'Open Broadcast'}</p>
                    {r.contactDisclosed && (
                      <p className="rounded-lg bg-teal-50 border border-teal-200 p-2 font-semibold text-[#101D35]">
                        Donor Contact (Consented): {r.donorPhoneDisclosed || 'N/A'} • {r.donorEmailDisclosed}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            )}
          </SectionCard>

          <SectionCard title={`Incoming Requests for Me (${incomingRequests.length})`}>
            {incomingRequests.length === 0 ? (
              <p className="text-xs text-slate-500 py-6 text-center">
                No incoming requests directed to your donor profile.
              </p>
            ) : (
              <div className="space-y-3">
                {incomingRequests.map((r) => (
                  <div key={r.id} className="rounded-lg border border-slate-200 p-4 text-xs space-y-2">
                    <div className="flex items-center justify-between font-bold">
                      <span>
                        {r.requesterName} needs {r.bloodGroup} at {r.hospitalName}
                      </span>
                      <StatusBadge value={r.status} />
                    </div>
                    <p className="text-slate-600">{r.address}</p>
                    {r.status === 'OPEN' && (
                      <div className="flex gap-2">
                        <button
                          onClick={() => respondRequest(r.id, 'ACCEPTED')}
                          className="flex-1 inline-flex items-center justify-center gap-1 rounded-lg bg-[#0D9488] py-1.5 font-semibold text-white"
                        >
                          <Check className="h-3.5 w-3.5" /> Accept & Share Contact
                        </button>
                        <button
                          onClick={() => respondRequest(r.id, 'DECLINED')}
                          className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 font-semibold text-rose-700"
                        >
                          Decline
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </SectionCard>
        </div>
      )}

      {tab === 'register' && (
        <SectionCard
          className="max-w-2xl"
          title="Donor Registration & Availability"
          subtitle="Opt into the community blood donor discovery network"
        >
          <form onSubmit={saveDonorProfile} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Blood Group *</label>
                <select
                  value={donorForm.bloodGroup}
                  onChange={(e) => setDonorForm({ ...donorForm, bloodGroup: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                >
                  {BLOOD_GROUPS.map((bg) => (
                    <option key={bg} value={bg}>
                      {bg}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Last Donation Date (optional)</label>
                <input
                  type="date"
                  value={donorForm.lastDonationDate}
                  onChange={(e) => setDonorForm({ ...donorForm, lastDonationDate: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">City</label>
                <input
                  type="text"
                  value={donorForm.city}
                  onChange={(e) => setDonorForm({ ...donorForm, city: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Locality / Address *</label>
                <input
                  type="text"
                  required
                  value={donorForm.address}
                  onChange={(e) => setDonorForm({ ...donorForm, address: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div className="space-y-2.5 text-xs">
              <label className="flex items-center gap-2 font-medium text-slate-800">
                <input
                  type="checkbox"
                  checked={donorForm.available}
                  onChange={(e) => setDonorForm({ ...donorForm, available: e.target.checked })}
                  className="rounded accent-[#0D9488]"
                />
                Mark me as currently available for donation discovery
              </label>
              <label className="flex items-center gap-2 font-medium text-slate-800">
                <input
                  type="checkbox"
                  checked={donorForm.contactConsent}
                  onChange={(e) => setDonorForm({ ...donorForm, contactConsent: e.target.checked })}
                  className="rounded accent-[#0D9488]"
                />
                Consent to disclose my phone/email ONLY when I explicitly accept a blood request
              </label>
              <label className="flex items-start gap-2 font-medium text-rose-900 bg-rose-50 p-3 rounded-lg border border-rose-200">
                <input
                  type="checkbox"
                  required
                  checked={donorForm.disclaimerAcknowledged}
                  onChange={(e) => setDonorForm({ ...donorForm, disclaimerAcknowledged: e.target.checked })}
                  className="mt-0.5 rounded accent-rose-600"
                />
                <span>
                  I acknowledge that Rescue Bridge does not certify medical eligibility; a qualified medical professional or
                  blood bank must verify my eligibility before any donation.
                </span>
              </label>
            </div>

            <button
              type="submit"
              className="rounded-lg bg-[#2563EB] px-6 py-2.5 text-sm font-semibold text-white hover:bg-[#1D4ED8]"
            >
              Save Donor Profile
            </button>
          </form>
        </SectionCard>
      )}
    </Layout>
  );
}
