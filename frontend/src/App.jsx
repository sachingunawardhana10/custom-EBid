import { Routes, Route, Navigate } from 'react-router-dom'
import DashboardLayout from './components/layout/DashboardLayout'

import AdminDashboard from './pages/admin/AdminDashboard'
import UserManagement from './pages/admin/UserManagement'
import Reports from './pages/admin/Reports'
import ItemManagement from './pages/officer/ItemManagement'
import AuctionManagement from './pages/officer/AuctionManagement'

import './App.css'

function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={<Navigate to="/admin/dashboard" replace />}
      />

      <Route
        path="/admin/dashboard"
        element={
          <DashboardLayout>
            <AdminDashboard />
          </DashboardLayout>
        }
      />

      <Route
        path="/admin/users"
        element={
          <DashboardLayout>
            <UserManagement />
          </DashboardLayout>
        }
      />

      <Route
        path="/admin/reports"
        element={
          <DashboardLayout>
            <Reports />
          </DashboardLayout>
        }
      />

      <Route
        path="/officer/items"
        element={
          <DashboardLayout>
            <ItemManagement />
          </DashboardLayout>
        }
      />

      <Route
        path="/officer/auctions"
        element={
          <DashboardLayout>
            <AuctionManagement />
          </DashboardLayout>
        }
      />
    </Routes>
  )
}

export default App
