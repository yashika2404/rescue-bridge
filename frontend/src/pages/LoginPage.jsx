import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, CheckCircle2, Eye, EyeOff, Lock, Mail, Sparkles } from 'lucide-react';
import Logo from '../components/Logo';
import DisclaimerBanner from '../components/DisclaimerBanner';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getErrorMessage } from '../api/client';

export default function LoginPage() {
  const { login } = useAuth();
  const { addToast } = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const data = await login(email, password);
      addToast(`Welcome back, ${data.user.fullName}`, 'success');
      if (data.user.role === 'ADMIN') navigate('/admin/dashboard');
      else if (data.user.role === 'VOLUNTEER') navigate('/volunteer/dashboard');
      else navigate('/citizen/dashboard');
    } catch (err) {
      setError(getErrorMessage(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (demoEmail, demoPass) => {
    setEmail(demoEmail);
    setPassword(demoPass);
    setError('');
  };

  return (
    <div className="min-h-screen bg-[#F5F7FB] grid lg:grid-cols-12">
      {/* Left Brand / Photography Panel */}
      <div className="hidden lg:flex lg:col-span-5 bg-[#101D35] text-white flex-col justify-between p-10 relative overflow-hidden">
        <div
          className="absolute inset-0 opacity-20"
          style={{ backgroundImage: 'radial-gradient(circle at 30% 20%, #2563EB 0%, transparent 55%)' }}
        />
        <div className="relative">
          <Link to="/">
            <Logo dark />
          </Link>
        </div>

        <div className="relative space-y-6 my-auto py-8">
          <div className="overflow-hidden rounded-xl border border-white/15 shadow-elevated">
            <img
              src="/images/volunteer-coordination.jpg"
              alt="Community volunteers preparing emergency supplies"
              className="h-56 w-full object-cover"
            />
          </div>
          <div className="space-y-2">
            <h2 className="text-2xl font-bold leading-snug">
              Coordinated community response, backed by verified responders.
            </h2>
            <p className="text-sm text-slate-300 leading-relaxed">
              Sign in to access your Citizen assistance console, Volunteer command hub, or Administrator operations
              center.
            </p>
          </div>
          <div className="space-y-2 text-xs text-slate-300">
            <p className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-teal-400" /> BCrypt password security & JWT role-based access
            </p>
            <p className="flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 text-teal-400" /> Real-time WebSocket assignment & status alerts
            </p>
          </div>
        </div>

        <p className="relative text-xs text-slate-400">
          For life-threatening emergencies, always contact 112 / 911 directly.
        </p>
      </div>

      {/* Right Sign-In Form */}
      <div className="lg:col-span-7 flex flex-col justify-center px-4 sm:px-8 py-10">
        <div className="mx-auto w-full max-w-md space-y-6">
          <div className="lg:hidden flex justify-center">
            <Link to="/">
              <Logo />
            </Link>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-7 sm:p-8 shadow-card space-y-6">
            <div>
              <h1 className="text-2xl font-bold text-[#101D35]">Sign in to Rescue Bridge</h1>
              <p className="mt-1 text-sm text-slate-500">Enter your credentials to access your dashboard</p>
            </div>

            {error && (
              <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600 mb-1.5">
                  Email Address
                </label>
                <div className="relative">
                  <Mail className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="you@example.com"
                    className="w-full rounded-lg border border-slate-300 bg-white pl-10 pr-4 py-2.5 text-sm text-[#101D35] focus:border-[#2563EB] focus:outline-none focus:ring-2 focus:ring-[#2563EB]/20"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wide text-slate-600 mb-1.5">
                  Password
                </label>
                <div className="relative">
                  <Lock className="absolute left-3.5 top-3 h-4 w-4 text-slate-400" />
                  <input
                    type={showPassword ? 'text' : 'password'}
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Enter your password"
                    className="w-full rounded-lg border border-slate-300 bg-white pl-10 pr-11 py-2.5 text-sm text-[#101D35] focus:border-[#2563EB] focus:outline-none focus:ring-2 focus:ring-[#2563EB]/20"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((s) => !s)}
                    className="absolute right-3 top-2.5 p-0.5 text-slate-400 hover:text-slate-600"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="flex w-full items-center justify-center gap-2 rounded-lg bg-[#2563EB] py-3 text-sm font-semibold text-white shadow-sm hover:bg-[#1D4ED8] disabled:opacity-60 transition"
              >
                {submitting ? 'Signing in...' : 'Sign In'}
                <ArrowRight className="h-4 w-4" />
              </button>
            </form>

            {/* Seeded Demo Quick-Fill */}
            <div className="rounded-xl border border-slate-200 bg-[#F5F7FB] p-3.5 space-y-2">
              <div className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                <Sparkles className="h-3.5 w-3.5 text-[#0D9488]" />
                Demo Accounts (Quick Fill)
              </div>
              <div className="grid grid-cols-3 gap-2">
                <button
                  type="button"
                  onClick={() => fillDemo('citizen@rescuebridge.org', 'Citizen@1234')}
                  className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs font-semibold text-slate-700 hover:border-[#2563EB] hover:text-[#2563EB] transition"
                >
                  Citizen
                </button>
                <button
                  type="button"
                  onClick={() => fillDemo('volunteer1@rescuebridge.org', 'Volunteer@1234')}
                  className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs font-semibold text-slate-700 hover:border-[#0D9488] hover:text-[#0D9488] transition"
                >
                  Volunteer
                </button>
                <button
                  type="button"
                  onClick={() => fillDemo('admin@rescuebridge.org', 'Admin@1234')}
                  className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs font-semibold text-slate-700 hover:border-[#101D35] hover:text-[#101D35] transition"
                >
                  Admin
                </button>
              </div>
            </div>

            <p className="text-center text-sm text-slate-600">
              New to Rescue Bridge?{' '}
              <Link to="/register" className="font-semibold text-[#2563EB] hover:underline">
                Create an account
              </Link>
            </p>
          </div>

          <DisclaimerBanner compact />
        </div>
      </div>
    </div>
  );
}
