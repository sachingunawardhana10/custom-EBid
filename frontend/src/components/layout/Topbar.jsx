import { useLocation } from 'react-router-dom'

function Topbar() {
  const location = useLocation()

  const pageTitles = {
    '/admin/dashboard': 'Dashboard',
    '/admin/users': 'User Management',
    '/officer/items': 'Item Management',
    '/officer/auctions': 'Auction Management',
    '/admin/reports': 'Reports',
  }

  const currentTitle = pageTitles[location.pathname] || 'Customs eBid'

  return (
    <header className="topbar">
      <div className="topbar-heading">
        <h1>{currentTitle}</h1>
        <p>
          {currentTitle === 'Dashboard'
            ? "Welcome back! Here's what's happening today."
            : `Manage and monitor ${currentTitle.toLowerCase()}.`}
        </p>
      </div>

      <div className="topbar-actions">
        <button
          className="notification-btn"
          type="button"
          aria-label="Notifications"
        >
          ♧
          <span className="notification-dot"></span>
        </button>

        <div className="topbar-profile">
          <div className="user-avatar">A</div>
          <div>
            <strong>Administrator</strong>
            <span>System Admin</span>
          </div>
        </div>
      </div>
    </header>
  )
}

export default Topbar
