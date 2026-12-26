import { Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider, useAuth } from './context/AuthContext'
import AppHeader from './components/AppHeader'
import Login from './pages/Login'
import ResetPassword from './pages/ResetPassword'
import Dashboard from './pages/Dashboard'
import Announcements from './pages/Announcements'
import Complaints from './pages/Complaints'
import Members from './pages/Members'
import Meetings from './pages/Meetings'
import Documents from './pages/Documents'
import LabourLaws from './pages/LabourLaws'
import Leave from './pages/Leave'
import LoanApplication from './pages/LoanApplication'
import Polls from './pages/Polls'
import Settings from './pages/Settings'
import Calculators from './pages/Calculators'

function PrivateArea() {
  const { session, loading } = useAuth()
  if (loading) return null
  const isRecovery = window.location.hash.includes('type=recovery')
  if (!session && !isRecovery) return <Login />

  return (
    <div className="desktop-app">
      {!isRecovery && <AppHeader />}
      <Routes>
        <Route path="/reset-password" element={isRecovery ? <ResetPassword /> : <Navigate to="/" />} />
        <Route path="/" element={<Dashboard />} />
        <Route path="/announcements" element={<Announcements />} />
        <Route path="/complaints" element={<Complaints />} />
        <Route path="/members" element={<Members />} />
        <Route path="/meetings" element={<Meetings />} />
        <Route path="/documents" element={<Documents />} />
        <Route path="/labour-laws" element={<LabourLaws />} />
        <Route path="/leave" element={<Leave />} />
        <Route path="/loan-application" element={<LoanApplication />} />
        <Route path="/polls" element={<Polls />} />
        <Route path="/calculators" element={<Calculators />} />
        <Route path="/settings" element={<Settings />} />
        <Route path="*" element={<Navigate to="/" />} />
      </Routes>
    </div>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <PrivateArea />
    </AuthProvider>
  )
}
