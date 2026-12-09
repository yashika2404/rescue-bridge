import React, { useCallback, useEffect, useState } from 'react';
import { Car, LocateFixed, Navigation, ShieldAlert } from 'lucide-react';
import Layout from '../components/Layout';
import StatusBadge from '../components/StatusBadge';
import MapPicker from '../components/MapPicker';
import { SectionCard } from '../components/ui/Primitives';
import api, { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function TransportPage() {
  const { user } = useAuth();
  const { addToast } = useToast();

  const [pinTarget, setPinTarget] = useState('pickup');
  const [drivers, setDrivers] = useState([]);
  const [myRequests, setMyRequests] = useState([]);
  const [volunteerJobs, setVolunteerJobs] = useState([]);
  const [openRequests, setOpenRequests] = useState([]);

  const [form, setForm] = useState({
    pickupAddress: user?.address || 'Connaught Place, New Delhi',
    pickupLat: user?.latitude || 28.6139,
    pickupLng: user?.longitude || 77.209,
    destinationAddress: 'AIIMS Hospital, New Delhi',
    destinationLat: 28.5672,
    destinationLng: 77.21,
    transportRequirement: 'STANDARD_CAR',
    passengerCount: 1,
    additionalNotes: '',
  });

  const loadData = useCallback(async () => {
    try {
      const [drvRes, myRes] = await Promise.all([
        api.get('/transport/drivers', {
          params: { pickupLat: form.pickupLat, pickupLng: form.pickupLng },
        }),
        api.get('/transport/requests/my'),
      ]);
      setDrivers(drvRes.data?.data || []);
      setMyRequests(myRes.data?.data || []);

      if (user?.role === 'VOLUNTEER') {
        const [jobsRes, openRes] = await Promise.all([
          api.get('/transport/requests/assigned'),
          api.get('/transport/requests/open'),
        ]);
        setVolunteerJobs(jobsRes.data?.data || []);
        setOpenRequests(openRes.data?.data || []);
      }
    } catch {
      // ignore
    }
  }, [form.pickupLat, form.pickupLng, user?.role]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleMapClick = (lat, lng) => {
    if (pinTarget === 'pickup') {
      setForm((f) => ({ ...f, pickupLat: lat, pickupLng: lng }));
    } else {
      setForm((f) => ({ ...f, destinationLat: lat, destinationLng: lng }));
    }
  };

  const detectPickup = () => {
    navigator.geolocation?.getCurrentPosition(
      (pos) => {
        setForm((f) => ({
          ...f,
          pickupLat: Number(pos.coords.latitude.toFixed(6)),
          pickupLng: Number(pos.coords.longitude.toFixed(6)),
        }));
        addToast('Pickup GPS coordinates updated', 'success');
      },
      () => addToast('GPS unavailable', 'error')
    );
  };

  const submitRequest = async (e) => {
    e.preventDefault();
    try {
      await api.post('/transport/requests', form);
      addToast('Emergency transport request submitted!', 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  const updateTripStatus = async (id, status) => {
    try {
      await api.patch(`/transport/requests/${id}/status?status=${status}`);
      addToast(`Trip updated to ${status}`, 'success');
      loadData();
    } catch (err) {
      addToast(getErrorMessage(err), 'error');
    }
  };

  return (
    <Layout
      title="Emergency Community Transport"
      subtitle="Coordinate volunteer community rides for urgent non-ambulance mobility needs."
    >
      {/* Header Banner */}
      <div className="grid gap-4 lg:grid-cols-12 rounded-xl border border-slate-200 bg-white overflow-hidden shadow-soft">
        <div className="lg:col-span-4 h-36 lg:h-auto">
          <img
            src="/images/transport-assist.jpg"
            alt="Volunteer community driver helping a citizen into a vehicle"
            className="h-full w-full object-cover"
          />
        </div>
        <div className="lg:col-span-8 p-5 flex items-center gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-amber-50 text-amber-600">
            <ShieldAlert className="h-5 w-5" />
          </div>
          <div className="text-xs space-y-1">
            <p className="text-sm font-bold text-[#101D35]">Community Transport vs. Professional Ambulance</p>
            <p className="text-slate-600 leading-relaxed">
              Rescue Bridge coordinates verified community volunteer vehicles for urgent clinic transfers or stranded
              mobility support. It is <strong>not a licensed ambulance or life-support EMS transport</strong>. Call
              112/911 for critical medical emergencies.
            </p>
          </div>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        <SectionCard
          className="lg:col-span-5"
          title="Request Volunteer Ride"
          action={
            <button
              type="button"
              onClick={detectPickup}
              className="inline-flex items-center gap-1 text-xs font-semibold text-[#2563EB] hover:underline"
            >
              <LocateFixed className="h-3.5 w-3.5" /> GPS Pickup
            </button>
          }
        >
          <form onSubmit={submitRequest} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Pickup Address *</label>
              <input
                type="text"
                required
                value={form.pickupAddress}
                onChange={(e) => setForm({ ...form, pickupAddress: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Destination Address *</label>
              <input
                type="text"
                required
                value={form.destinationAddress}
                onChange={(e) => setForm({ ...form, destinationAddress: e.target.value })}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Vehicle Requirement</label>
                <select
                  value={form.transportRequirement}
                  onChange={(e) => setForm({ ...form, transportRequirement: e.target.value })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
                >
                  <option value="STANDARD_CAR">Standard Car</option>
                  <option value="WHEELCHAIR_ACCESSIBLE">Wheelchair Accessible</option>
                  <option value="STRETCHER_SUPPORT">Stretcher Support</option>
                  <option value="TWO_WHEELER_URGENT">Two-Wheeler Urgent</option>
                  <option value="COMMUNITY_VAN">Community Van</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Passengers</label>
                <input
                  type="number"
                  min="1"
                  max="8"
                  value={form.passengerCount}
                  onChange={(e) => setForm({ ...form, passengerCount: Number(e.target.value) })}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
                />
              </div>
            </div>

            <textarea
              rows={2}
              value={form.additionalNotes}
              onChange={(e) => setForm({ ...form, additionalNotes: e.target.value })}
              placeholder="Mobility notes, landmark, patient needs..."
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-xs"
            />

            <div className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-xs text-slate-600">
              Nearby Verified Drivers Available: <strong className="text-[#101D35]">{drivers.length}</strong>
            </div>

            <button
              type="submit"
              className="flex w-full items-center justify-center gap-2 rounded-lg bg-[#2563EB] py-2.5 text-sm font-semibold text-white hover:bg-[#1D4ED8] transition"
            >
              <Navigation className="h-4 w-4" /> Submit Transport Request
            </button>
          </form>
        </SectionCard>

        <div className="lg:col-span-7 space-y-6">
          <SectionCard
            title="Route Map Selection"
            subtitle="Click map to pin pickup or destination"
            action={
              <div className="flex rounded-lg bg-[#F5F7FB] p-1 text-xs border border-slate-200">
                <button
                  type="button"
                  onClick={() => setPinTarget('pickup')}
                  className={`rounded-md px-3 py-1 font-semibold ${
                    pinTarget === 'pickup' ? 'bg-white text-[#2563EB] shadow-sm' : 'text-slate-600'
                  }`}
                >
                  Pin Pickup
                </button>
                <button
                  type="button"
                  onClick={() => setPinTarget('destination')}
                  className={`rounded-md px-3 py-1 font-semibold ${
                    pinTarget === 'destination' ? 'bg-white text-[#0D9488] shadow-sm' : 'text-slate-600'
                  }`}
                >
                  Pin Destination
                </button>
              </div>
            }
          >
            <MapPicker
              center={[form.pickupLat, form.pickupLng]}
              zoom={12}
              height="310px"
              onSelectPosition={handleMapClick}
              pins={[
                {
                  id: 'pickup',
                  lat: form.pickupLat,
                  lng: form.pickupLng,
                  type: 'pickup',
                  title: 'Pickup',
                  subtitle: form.pickupAddress,
                },
                {
                  id: 'dest',
                  lat: form.destinationLat,
                  lng: form.destinationLng,
                  type: 'destination',
                  title: 'Destination',
                  subtitle: form.destinationAddress,
                },
              ]}
              routePoints={[
                [form.pickupLat, form.pickupLng],
                [form.destinationLat, form.destinationLng],
              ]}
              legendItems={[
                { label: 'Pickup', color: '#2563EB' },
                { label: 'Destination', color: '#0D9488' },
              ]}
            />
          </SectionCard>

          <SectionCard title="Nearby Volunteer Drivers">
            {drivers.length === 0 ? (
              <p className="text-xs text-slate-500">No volunteer drivers available in range right now.</p>
            ) : (
              <div className="grid gap-3 sm:grid-cols-2">
                {drivers.map((d) => (
                  <div key={d.volunteerProfileId} className="rounded-lg border border-slate-200 bg-[#F5F7FB] p-3 text-xs">
                    <p className="font-bold text-[#101D35] flex items-center gap-1.5">
                      <Car className="h-3.5 w-3.5 text-[#0D9488]" /> {d.driverName}
                    </p>
                    <p className="text-slate-600 mt-0.5">
                      {d.vehicleType} {d.vehiclePlate ? `(${d.vehiclePlate})` : ''}
                    </p>
                    <p className="text-[#2563EB] font-semibold mt-1">{d.distanceToPickupKm} km away</p>
                  </div>
                ))}
              </div>
            )}
          </SectionCard>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <SectionCard title={`My Transport Requests (${myRequests.length})`}>
          {myRequests.length === 0 ? (
            <p className="text-xs text-slate-500 py-6 text-center">No transport requests submitted yet.</p>
          ) : (
            <div className="space-y-3">
              {myRequests.map((tr) => (
                <div key={tr.id} className="rounded-lg border border-slate-200 p-4 text-xs space-y-1.5">
                  <div className="flex items-center justify-between font-bold">
                    <span className="text-[#101D35]">
                      {tr.requestCode} • {tr.estimatedDistanceKm} km
                    </span>
                    <StatusBadge value={tr.status} />
                  </div>
                  <p className="text-slate-700">
                    {tr.pickupAddress} → {tr.destinationAddress}
                  </p>
                  {tr.assignedDriverName && (
                    <p className="text-[#0D9488] font-semibold">
                      Driver: {tr.assignedDriverName} ({tr.vehicleType || 'Vehicle'})
                    </p>
                  )}
                </div>
              ))}
            </div>
          )}
        </SectionCard>

        {user?.role === 'VOLUNTEER' && (
          <SectionCard title={`Volunteer Transport Jobs (${volunteerJobs.length + openRequests.length})`}>
            {[...volunteerJobs, ...openRequests].length === 0 ? (
              <p className="text-xs text-slate-500 py-6 text-center">No assigned or open transport trips.</p>
            ) : (
              <div className="space-y-3">
                {[...volunteerJobs, ...openRequests].map((tr) => (
                  <div key={tr.id} className="rounded-lg border border-slate-200 p-4 text-xs space-y-2">
                    <div className="flex items-center justify-between font-bold">
                      <span>
                        {tr.requestCode} — {tr.requesterName}
                      </span>
                      <StatusBadge value={tr.status} />
                    </div>
                    <p className="text-slate-600">
                      {tr.pickupAddress} → {tr.destinationAddress} ({tr.estimatedDistanceKm} km)
                    </p>
                    <div className="flex gap-2">
                      {['REQUESTED', 'ASSIGNED'].includes(tr.status) && (
                        <button
                          onClick={() => updateTripStatus(tr.id, 'ACCEPTED')}
                          className="rounded-lg bg-[#0D9488] px-3 py-1.5 font-semibold text-white"
                        >
                          Accept Trip
                        </button>
                      )}
                      {tr.status === 'ACCEPTED' && (
                        <button
                          onClick={() => updateTripStatus(tr.id, 'EN_ROUTE')}
                          className="rounded-lg bg-[#2563EB] px-3 py-1.5 font-semibold text-white"
                        >
                          Mark En Route
                        </button>
                      )}
                      {['ACCEPTED', 'EN_ROUTE'].includes(tr.status) && (
                        <button
                          onClick={() => updateTripStatus(tr.id, 'COMPLETED')}
                          className="rounded-lg bg-[#0D9488] px-3 py-1.5 font-semibold text-white"
                        >
                          Complete Trip
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </SectionCard>
        )}
      </div>
    </Layout>
  );
}
