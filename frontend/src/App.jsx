import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { NotificationProvider } from './context/NotificationContext';
import ProtectedRoute from './components/ProtectedRoute';

import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import CitizenDashboard from './pages/CitizenDashboard';
import VolunteerDashboard from './pages/VolunteerDashboard';
import VolunteerProfilePage from './pages/VolunteerProfilePage';
import AdminDashboard from './pages/AdminDashboard';
import AdminVolunteersPage from './pages/AdminVolunteersPage';
import AnalyticsPage from './pages/AnalyticsPage';
import HeatmapPage from './pages/HeatmapPage';
import ReportEmergencyPage from './pages/ReportEmergencyPage';
import EmergencyListPage from './pages/EmergencyListPage';
import EmergencyTrackingPage from './pages/EmergencyTrackingPage';
import BloodDonorPage from './pages/BloodDonorPage';
import TransportPage from './pages/TransportPage';
import ProfileSettingsPage from './pages/ProfileSettingsPage';
import NotificationsPage from './pages/NotificationsPage';

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <NotificationProvider>
            <Routes>
              <Route path="/" element={<LandingPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />

              <Route
                path="/citizen/dashboard"
                element={
                  <ProtectedRoute allowedRoles={['CITIZEN']}>
                    <CitizenDashboard />
                  </ProtectedRoute>
                }
              />

              <Route
                path="/volunteer/dashboard"
                element={
                  <ProtectedRoute allowedRoles={['VOLUNTEER']}>
                    <VolunteerDashboard />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/volunteer/profile"
                element={
                  <ProtectedRoute allowedRoles={['VOLUNTEER']}>
                    <VolunteerProfilePage />
                  </ProtectedRoute>
                }
              />

              <Route
                path="/admin/dashboard"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN']}>
                    <AdminDashboard />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/admin/volunteers"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN']}>
                    <AdminVolunteersPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/analytics"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN']}>
                    <AnalyticsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/heatmap"
                element={
                  <ProtectedRoute allowedRoles={['ADMIN']}>
                    <HeatmapPage />
                  </ProtectedRoute>
                }
              />

              <Route
                path="/emergencies/report"
                element={
                  <ProtectedRoute>
                    <ReportEmergencyPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/emergencies"
                element={
                  <ProtectedRoute>
                    <EmergencyListPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/emergencies/:id"
                element={
                  <ProtectedRoute>
                    <EmergencyTrackingPage />
                  </ProtectedRoute>
                }
              />

              <Route
                path="/blood-donors"
                element={
                  <ProtectedRoute>
                    <BloodDonorPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/transport"
                element={
                  <ProtectedRoute>
                    <TransportPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/profile"
                element={
                  <ProtectedRoute>
                    <ProfileSettingsPage />
                  </ProtectedRoute>
                }
              />
              <Route
                path="/notifications"
                element={
                  <ProtectedRoute>
                    <NotificationsPage />
                  </ProtectedRoute>
                }
              />

              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </NotificationProvider>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
