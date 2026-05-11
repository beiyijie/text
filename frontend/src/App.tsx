import { Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from './components/AppLayout';
import ProtectedRoute from './components/ProtectedRoute';
import DashboardPage from './pages/dashboard/DashboardPage';
import CaseListPage from './pages/cases/CaseListPage';
import EnvironmentPage from './pages/environments/EnvironmentPage';
import EndpointDetailPage from './pages/endpoints/EndpointDetailPage';
import EndpointListPage from './pages/endpoints/EndpointListPage';
import ImportPage from './pages/imports/ImportPage';
import LoginPage from './pages/login/LoginPage';
import ProjectDetailPage from './pages/projects/ProjectDetailPage';
import ProjectListPage from './pages/projects/ProjectListPage';
import ProjectReportPage from './pages/reports/ProjectReportPage';
import RunListPage from './pages/runs/RunListPage';
import RunReportPage from './pages/runs/RunReportPage';
import AiConfigPage from './pages/settings/AiConfigPage';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/projects" element={<ProjectListPage />} />
          <Route path="/projects/:projectId" element={<ProjectDetailPage />} />
          <Route path="/projects/:projectId/environments" element={<EnvironmentPage />} />
          <Route path="/projects/:projectId/imports" element={<ImportPage />} />
          <Route path="/projects/:projectId/endpoints" element={<EndpointListPage />} />
          <Route path="/projects/:projectId/endpoints/:apiId" element={<EndpointDetailPage />} />
          <Route path="/projects/:projectId/cases" element={<CaseListPage />} />
          <Route path="/projects/:projectId/runs" element={<RunListPage />} />
          <Route path="/projects/:projectId/runs/:runId" element={<RunReportPage />} />
          <Route path="/projects/:projectId/reports" element={<ProjectReportPage />} />
          <Route path="/ai-config" element={<AiConfigPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
