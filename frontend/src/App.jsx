import DashboardLayout from './components/layout/DashboardLayout'
import './App.css'

function App() {
  return (
    <DashboardLayout>
      <div className="page-heading">
        <div>
          <h2>Overview</h2>
          <p>Here's an overview of your eBid platform.</p>
        </div>

        <button className="primary-btn" type="button">
          + Create Auction
        </button>
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <span className="stat-label">Total Users</span>
          <h3>1,248</h3>
          <p className="stat-positive">Registered platform users</p>
        </div>

        <div className="stat-card">
          <span className="stat-label">Active Auctions</span>
          <h3>24</h3>
          <p className="stat-positive">Currently running</p>
        </div>

        <div className="stat-card">
          <span className="stat-label">Items Listed</span>
          <h3>186</h3>
          <p className="stat-positive">Total listed items</p>
        </div>

        <div className="stat-card">
          <span className="stat-label">Completed Auctions</span>
          <h3>89</h3>
          <p className="stat-positive">Successfully completed</p>
        </div>
      </div>

      <div className="content-card">
        <h3>Welcome to Customs eBid</h3>
        <p>
          Manage users, auction items and auction activities
          through one central platform.
        </p>
      </div>
    </DashboardLayout>
  )
}

export default App
