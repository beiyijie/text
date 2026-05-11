import { Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from './components/AppLayout';
import ProtectedRoute from './components/ProtectedRoute';
import DashboardPage from './pages/dashboard/DashboardPage';
import LoginPage from './pages/login/LoginPage';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/projects" element={<DashboardPage />} />
          <Route path="/projects/:projectId" element={<DashboardPage />} />
          <Route path="/projects/:projectId/environments" element={<DashboardPage />} />
          <Route path="/projects/:projectId/imports" element={<DashboardPage />} />
          <Route path="/projects/:projectId/endpoints" element={<DashboardPage />} />
          <Route path="/projects/:projectId/cases" element={<DashboardPage />} />
          <Route path="/projects/:projectId/runs" element={<DashboardPage />} />
          <Route path="/projects/:projectId/reports" element={<DashboardPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
