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

import LandingPage from './pages/bidder/LandingPage'
import Register from './pages/bidder/Register'
import Login from './pages/bidder/Login'
import LiveAuctions from './pages/bidder/LiveAuctions'
import MyBids from './pages/bidder/MyBids'
import Notifications from './pages/bidder/Notifications'
import AuctionDetails from './pages/bidder/AuctionDetails'
import Watchlist from './pages/bidder/Watchlist'

import './App.css'

function App() {
  return (
    <Routes>
      <Route
        path="/"
         element={<LandingPage />}
      />


      <Route
        path="/bidder/register"
          element={<Register />}
      />

      <Route
        path="/bidder/login"
          element={<Login />}
      />

      <Route 
        path="/bidder/auctions" 
          element={<LiveAuctions />} 
      />

      <Route 
        path="/bidder/my-bids" 
          element={<MyBids />} 
      />

      <Route 
        path="/bidder/notifications" 
          element={<Notifications />} 
      />

      <Route 
        path="/bidder/auction/:id" 
          element={<AuctionDetails />} 
      />

      <Route 
        path="/bidder/watchlist" 
          element={<Watchlist />} 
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
