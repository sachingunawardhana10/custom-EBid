import { Routes, Route, Navigate } from 'react-router-dom'
import DashboardLayout from './components/layout/DashboardLayout'
import AuctionManagerLayout from './components/layout/AuctionManagerLayout'

import AdminDashboard from './pages/admin/AdminDashboard'
import UserManagement from './pages/admin/UserManagement'
import Reports from './pages/admin/Reports'

import ItemManagement from './pages/officer/ItemManagement'
import AuctionManagement from './pages/officer/AuctionManagement'
import AuctionManagerDashboard from './pages/officer/AuctionManagerDashboard'
import MyAuctions from './pages/officer/MyAuctions'
import MyItems from './pages/officer/MyItems'
import AuctionResults from './pages/officer/AuctionResults'

import './App.css'

function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={<Navigate to="/admin/dashboard" replace />}
      />

      {/* ADMIN PORTAL */}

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
        path="/admin/items"
        element={
          <DashboardLayout>
            <ItemManagement />
          </DashboardLayout>
        }
      />

      <Route
        path="/admin/auctions"
        element={
          <DashboardLayout>
            <AuctionManagement />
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

      {/* AUCTION MANAGER PORTAL */}

      <Route
        path="/officer/dashboard"
        element={
          <AuctionManagerLayout>
            <AuctionManagerDashboard />
          </AuctionManagerLayout>
        }
      />

      <Route
        path="/officer/my-auctions"
        element={
          <AuctionManagerLayout>
            <MyAuctions />
          </AuctionManagerLayout>
        }
      />

      <Route
        path="/officer/my-items"
        element={
          <AuctionManagerLayout>
            <MyItems />
          </AuctionManagerLayout>
        }
      /> 
      <Route
        path="/officer/results"
        element={
          <AuctionManagerLayout>
            <AuctionResults />
        </AuctionManagerLayout>
        }
      />

    </Routes>
  )
}

export default App
