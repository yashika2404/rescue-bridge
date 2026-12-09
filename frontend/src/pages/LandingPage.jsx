import React from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  ArrowRight,
  Car,
  CheckCircle2,
  Cpu,
  Droplets,
  HeartHandshake,
  MapPin,
  PhoneCall,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Users,
} from 'lucide-react';
import Logo from '../components/Logo';
import DisclaimerBanner from '../components/DisclaimerBanner';
import { useAuth } from '../context/AuthContext';

export default function LandingPage() {
  const { user } = useAuth();

  const dashboardRoute =
    user?.role === 'ADMIN'
      ? '/admin/dashboard'
      : user?.role === 'VOLUNTEER'
      ? '/volunteer/dashboard'
      : '/citizen/dashboard';

  return (
    <div className="min-h-screen bg-[#F5F7FB] text-[#101D35]">
      {/* Sticky Navigation Bar */}
      <header className="sticky top-0 z-40 border-b border-slate-200/90 bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <Link to="/">
            <Logo />
          </Link>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium text-slate-600">
            <a href="#how-it-works" className="hover:text-[#101D35] transition">
              How It Works
            </a>
            <a href="#capabilities" className="hover:text-[#101D35] transition">
              Capabilities
            </a>
            <a href="#matching-engine" className="hover:text-[#101D35] transition">
              Matching Engine
            </a>
            <a href="#safety" className="hover:text-[#101D35] transition">
              Safety
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            {user ? (
              <Link
                to={dashboardRoute}
                className="inline-flex items-center gap-2 rounded-lg bg-[#2563EB] px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-[#1D4ED8] transition"
              >
                Open Console <ArrowRight className="h-4 w-4" />
              </Link>
            ) : (
              <>
                <Link
                  to="/login"
                  className="rounded-lg px-3.5 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100 transition"
                >
                  Sign In
                </Link>
                <Link
                  to="/register"
                  className="inline-flex items-center gap-1.5 rounded-lg bg-[#101D35] px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-[#172746] transition"
                >
                  Get Started <ArrowRight className="h-4 w-4" />
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative bg-[#101D35] text-white overflow-hidden">
        <div
          className="absolute inset-0 opacity-20"
          style={{
            backgroundImage:
              'radial-gradient(circle at 20% 25%, #2563EB 0%, transparent 45%), radial-gradient(circle at 80% 70%, #0D9488 0%, transparent 42%)',
          }}
        />
        <div className="relative mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-14 sm:py-20 lg:py-24">
          <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
            <div className="lg:col-span-6 space-y-6">
              <div className="inline-flex items-center gap-2 rounded-full border border-teal-400/30 bg-teal-500/10 px-3.5 py-1.5 text-xs font-semibold text-teal-300">
                <Activity className="h-3.5 w-3.5 text-teal-400" />
                Community Emergency Response & Coordination Platform
              </div>

              <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight leading-[1.12] text-white">
                When Every Second Matters, Every Connection Counts.
              </h1>

              <p className="text-base sm:text-lg text-slate-300 leading-relaxed max-w-xl">
                Rescue Bridge connects citizens facing urgent medical, roadside, blood, or mobility needs with admin-verified
                nearby volunteers through deterministic weighted matching, automatic failover reassignment, and live
                geospatial tracking.
              </p>

              <div className="flex flex-wrap items-center gap-3.5 pt-1">
                <Link
                  to={user ? '/emergencies/report' : '/register'}
                  className="inline-flex items-center gap-2 rounded-lg bg-[#2563EB] px-6 py-3.5 text-sm font-semibold text-white shadow-sm hover:bg-[#1D4ED8] transition"
                >
                  Get Help Now <ArrowRight className="h-4 w-4" />
                </Link>
                <Link
                  to={user ? dashboardRoute : '/register?role=VOLUNTEER'}
                  className="inline-flex items-center gap-2 rounded-lg border border-teal-400/50 bg-[#0D9488] px-6 py-3.5 text-sm font-semibold text-white shadow-sm hover:bg-[#0F766E] transition"
                >
                  <HeartHandshake className="h-4 w-4" />
                  Become a Volunteer
                </Link>
              </div>

              <div className="flex flex-wrap items-center gap-x-6 gap-y-2 pt-2 text-xs text-slate-300">
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-teal-400" /> Verified Responder Profiles
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-teal-400" /> Explainable Match Scoring
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-teal-400" /> WebSocket Live Updates
                </span>
              </div>
            </div>

            <div className="lg:col-span-6">
              <div className="relative rounded-2xl overflow-hidden border border-white/15 shadow-elevated bg-[#172746]">
                <img
                  src="/images/hero-response.jpg"
                  alt="Trained community emergency response coordinators checking a digital map beside a response vehicle"
                  className="w-full h-[320px] sm:h-[400px] object-cover"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-[#101D35]/85 via-transparent to-transparent" />
                <div className="absolute bottom-4 left-4 right-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-white/15 bg-[#101D35]/85 p-3.5 backdrop-blur-md">
                  <div className="flex items-center gap-3">
                    <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#0D9488] text-white">
                      <MapPin className="h-4 w-4" />
                    </div>
                    <div>
                      <p className="text-xs font-bold text-white">Geolocation + Radius Matching</p>
                      <p className="text-[11px] text-slate-300">OpenStreetMap pinpointing & Haversine proximity</p>
                    </div>
                  </div>
                  <span className="rounded-md bg-teal-500/20 border border-teal-400/30 px-2.5 py-1 text-[11px] font-semibold text-teal-300">
                    Real-Time Sync
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Platform Specifications / Impact Architecture Strip */}
      <section className="border-b border-slate-200 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-8">
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-6 divide-y sm:divide-y-0 lg:divide-x divide-slate-200">
            {[
              { value: '40 / 30 / 20 / 10', label: 'Weighted Matching Model', sub: 'Skill, Proximity, Availability, Reliability' },
              { value: '7 Categories', label: 'Emergency Coverage', sub: 'Medical, Road, Blood, Transport & Relief' },
              { value: '8 Blood Groups', label: 'Donor Discovery Network', sub: 'Interval checks & consent protection' },
              { value: 'Auto-Failover', label: 'Reassignment Engine', sub: 'Pessimistic-locked reject & timeout recovery' },
            ].map((item, idx) => (
              <div key={item.label} className={idx > 0 ? 'lg:pl-6 pt-4 sm:pt-0' : ''}>
                <p className="text-lg sm:text-xl font-extrabold text-[#101D35] tabular-nums">{item.value}</p>
                <p className="text-xs font-bold text-[#2563EB] mt-0.5">{item.label}</p>
                <p className="text-xs text-slate-500 mt-0.5">{item.sub}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Emergency Coordination Disclaimer */}
      <section id="safety" className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 pt-10">
        <DisclaimerBanner />
      </section>

      {/* How Rescue Bridge Works */}
      <section id="how-it-works" className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-16">
        <div className="max-w-2xl mb-10">
          <p className="text-xs font-bold uppercase tracking-widest text-[#2563EB]">Operational Workflow</p>
          <h2 className="mt-1.5 text-2xl sm:text-3xl font-bold text-[#101D35]">
            How Rescue Bridge Coordinates Urgent Response
          </h2>
          <p className="mt-2 text-sm sm:text-base text-slate-600">
            Every step from incident submission to resolution is logged, explainable, and protected against duplicate or
            dropped dispatches.
          </p>
        </div>

        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {[
            {
              step: '01',
              title: 'Report & Pin Location',
              desc: 'Citizens submit category, severity, and browser GPS or map-pinned coordinates with automatic duplicate-report detection.',
              icon: MapPin,
            },
            {
              step: '02',
              title: 'Score & Rank Responders',
              desc: 'The Java matching engine scores verified, available volunteers within service radius using weighted compatibility metrics.',
              icon: Cpu,
            },
            {
              step: '03',
              title: 'Instant Dispatch & Failover',
              desc: 'The top responder receives a live WebSocket alert. Rejections or timeouts automatically reassign the next best candidate.',
              icon: RefreshCw,
            },
            {
              step: '04',
              title: 'Track, Resolve & Audit',
              desc: 'Citizens follow status milestones in real time, submit feedback, and administrators review response analytics and audit trails.',
              icon: ShieldCheck,
            },
          ].map((card) => {
            const Icon = card.icon;
            return (
              <div
                key={card.step}
                className="rounded-xl border border-slate-200 bg-white p-6 shadow-soft hover:shadow-card transition-all"
              >
                <div className="flex items-center justify-between mb-4">
                  <span className="text-xs font-extrabold tracking-widest text-[#0D9488]">STEP {card.step}</span>
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-50 text-[#2563EB]">
                    <Icon className="h-4 w-4" />
                  </div>
                </div>
                <h3 className="text-base font-bold text-[#101D35]">{card.title}</h3>
                <p className="mt-2 text-xs sm:text-sm text-slate-600 leading-relaxed">{card.desc}</p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Feature Sections with Realistic Photography */}
      <section id="capabilities" className="bg-white border-y border-slate-200 py-16">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 space-y-16">
          {/* Feature 1: Volunteer Coordination & First Aid */}
          <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
            <div className="lg:col-span-6 grid grid-cols-2 gap-4">
              <div className="overflow-hidden rounded-xl border border-slate-200 shadow-soft">
                <img
                  src="/images/volunteer-coordination.jpg"
                  alt="Community volunteers organizing first-aid and emergency relief kits"
                  className="h-56 sm:h-64 w-full object-cover"
                />
              </div>
              <div className="overflow-hidden rounded-xl border border-slate-200 shadow-soft mt-6">
                <img
                  src="/images/first-aid-care.jpg"
                  alt="First-aid volunteer responder assisting a citizen outdoors"
                  className="h-56 sm:h-64 w-full object-cover"
                />
              </div>
            </div>
            <div className="lg:col-span-6 space-y-4">
              <div className="inline-flex items-center gap-2 rounded-md bg-teal-50 px-2.5 py-1 text-xs font-semibold text-[#0D9488] border border-teal-200">
                <Users className="h-3.5 w-3.5" /> Verified Volunteer Network
              </div>
              <h2 className="text-2xl sm:text-3xl font-bold text-[#101D35]">
                Credentialed Responders Matched by Skill & Radius
              </h2>
              <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
                Every volunteer profile undergoes administrator credential review before receiving dispatch requests.
                Volunteers control their live availability state, service coverage radius, and verified skill tags
                such as CPR, Trauma Care, Search & Rescue, and Defensive Driving.
              </p>
              <div className="grid sm:grid-cols-2 gap-3 pt-2 text-xs font-medium text-slate-700">
                <div className="flex items-center gap-2 rounded-lg bg-[#F5F7FB] p-3 border border-slate-200/70">
                  <ShieldCheck className="h-4 w-4 text-[#0D9488] shrink-0" /> Admin-approved volunteer verification
                </div>
                <div className="flex items-center gap-2 rounded-lg bg-[#F5F7FB] p-3 border border-slate-200/70">
                  <Sparkles className="h-4 w-4 text-[#2563EB] shrink-0" /> Optional Gemini AI category assist
                </div>
              </div>
            </div>
          </div>

          {/* Feature 2: Blood Donor & Emergency Transport */}
          <div className="grid gap-8 md:grid-cols-2">
            <div className="overflow-hidden rounded-xl border border-slate-200 bg-[#F5F7FB] shadow-soft flex flex-col">
              <img
                src="/images/blood-support.jpg"
                alt="Healthcare specialist verifying labeled blood bank units"
                className="h-56 w-full object-cover"
              />
              <div className="p-6 space-y-3 flex-1">
                <div className="inline-flex items-center gap-1.5 text-xs font-bold text-rose-700">
                  <Droplets className="h-4 w-4" /> Blood Donor Discovery
                </div>
                <h3 className="text-lg font-bold text-[#101D35]">Privacy-First Donor Mobilization</h3>
                <p className="text-sm text-slate-600 leading-relaxed">
                  Search nearby donors across all 8 blood groups with configurable 90-day donation interval checks.
                  Donor phone numbers and emails stay hidden until the donor explicitly accepts with consent.
                </p>
              </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-slate-200 bg-[#F5F7FB] shadow-soft flex flex-col">
              <img
                src="/images/transport-assist.jpg"
                alt="Community volunteer driver assisting a citizen into a vehicle outside a hospital"
                className="h-56 w-full object-cover"
              />
              <div className="p-6 space-y-3 flex-1">
                <div className="inline-flex items-center gap-1.5 text-xs font-bold text-[#2563EB]">
                  <Car className="h-4 w-4" /> Community Transport Support
                </div>
                <h3 className="text-lg font-bold text-[#101D35]">Coordinated Mobility & Route Mapping</h3>
                <p className="text-sm text-slate-600 leading-relaxed">
                  Pin pickup and destination locations on OpenStreetMap, calculate trip distances, and connect with
                  nearby volunteer drivers for urgent non-ambulance mobility needs.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Matching Engine Breakdown */}
      <section id="matching-engine" className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-16">
        <div className="rounded-2xl bg-[#101D35] text-white p-8 sm:p-10 shadow-elevated grid gap-8 lg:grid-cols-12 lg:items-center">
          <div className="lg:col-span-6 space-y-4">
            <span className="inline-flex items-center gap-2 rounded-md bg-blue-500/20 border border-blue-400/30 px-3 py-1 text-xs font-semibold text-blue-200">
              <Cpu className="h-3.5 w-3.5" /> Explainable Dispatch Algorithm
            </span>
            <h2 className="text-2xl sm:text-3xl font-bold">
              Zero Random Assignment. Transparent Weighted Scoring.
            </h2>
            <p className="text-sm text-slate-300 leading-relaxed">
              Every assignment records its exact 4-factor breakdown in MySQL so citizens, volunteers, and administrators
              can inspect why a specific responder was matched.
            </p>
          </div>
          <div className="lg:col-span-6 grid sm:grid-cols-2 gap-3.5">
            {[
              { title: 'Skill Compatibility', weight: '40%', color: 'bg-[#2563EB]', desc: 'Category-required certifications & expertise' },
              { title: 'Geographical Proximity', weight: '30%', color: 'bg-[#0D9488]', desc: 'Haversine distance within service radius' },
              { title: 'Availability & Load', weight: '20%', color: 'bg-sky-500', desc: 'Live status & concurrent task cap' },
              { title: 'Historical Reliability', weight: '10%', color: 'bg-indigo-400', desc: 'Acceptance, completion & citizen ratings' },
            ].map((item) => (
              <div key={item.title} className="rounded-xl border border-white/10 bg-white/5 p-4 space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-200">{item.title}</span>
                  <span className="text-sm font-extrabold text-teal-300 tabular-nums">{item.weight}</span>
                </div>
                <div className="h-1.5 w-full rounded-full bg-white/10 overflow-hidden">
                  <div className={`h-full rounded-full ${item.color}`} style={{ width: item.weight }} />
                </div>
                <p className="text-[11px] text-slate-400">{item.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Emergency Assistance CTA */}
      <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 pb-16">
        <div className="rounded-2xl border border-slate-200 bg-white p-8 sm:p-10 shadow-card flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2 max-w-2xl">
            <h2 className="text-2xl font-bold text-[#101D35]">Ready to Coordinate or Volunteer in Your Community?</h2>
            <p className="text-sm text-slate-600">
              Create an account to report urgent community needs, discover nearby blood donors, or register as a verified
              first-aid or transport volunteer.
            </p>
          </div>
          <div className="flex flex-wrap gap-3 shrink-0">
            <Link
              to={user ? '/emergencies/report' : '/register'}
              className="inline-flex items-center gap-2 rounded-lg bg-[#2563EB] px-5 py-3 text-sm font-semibold text-white hover:bg-[#1D4ED8] transition"
            >
              Request Assistance <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to="/login"
              className="inline-flex items-center gap-2 rounded-lg border border-slate-300 bg-white px-5 py-3 text-sm font-semibold text-[#101D35] hover:bg-slate-50 transition"
            >
              Sign In
            </Link>
          </div>
        </div>
      </section>

      {/* Professional Footer */}
      <footer className="border-t border-slate-200 bg-white py-10">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-6">
          <div className="space-y-2">
            <Logo />
            <p className="text-xs text-slate-500">
              Rescue Bridge — Intelligent Community Assistance & Emergency Response Coordination Platform.
            </p>
          </div>
          <div className="flex flex-col sm:items-end gap-1.5 text-xs text-slate-500">
            <span className="inline-flex items-center gap-1.5 font-semibold text-[#101D35]">
              <PhoneCall className="h-3.5 w-3.5 text-[#0D9488]" />
              For life-threatening emergencies, always call 112 / 911 immediately.
            </span>
            <span>Built with Spring Boot, MySQL, React, WebSocket & OpenStreetMap.</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
