import { useLocation } from 'react-router-dom'

function Topbar() {
  const location = useLocation()
  const currentPath = location.pathname

  const pageTitles = {
    '/admin/dashboard': 'Dashboard',
    '/admin/users': 'User Management',
    '/admin/items': 'Item Management',
    '/admin/auctions': 'Auction Management',
    '/admin/reports': 'Reports',

    '/officer/dashboard': 'Dashboard',
    '/officer/my-items': 'My Items',
    '/officer/my-auctions': 'My Auctions',
    '/officer/results': 'Auction Results',
  }

  const isAuctionManager = currentPath.startsWith('/officer/')

  const currentTitle = pageTitles[currentPath] || 'Customs eBid'

  const role = isAuctionManager
    ? {
        initial: 'M',
        name: 'Auction Manager',
        description: 'Auction Officer',
      }
    : {
        initial: 'A',
        name: 'Administrator',
        description: 'System Admin',
      }

  const pageDescription =
    currentTitle === 'Dashboard'
      ? isAuctionManager
        ? "Welcome back! Here's your auction management overview."
        : "Welcome back! Here's what's happening today."
      : `Manage and monitor ${currentTitle.toLowerCase()}.`

  return (
    <header className="topbar">
      <div className="topbar-heading">
        <h1>{currentTitle}</h1>
        <p>{pageDescription}</p>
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
          <div className="user-avatar">{role.initial}</div>
          <div>
            <strong>{role.name}</strong>
            <span>{role.description}</span>
          </div>
        </div>
      </div>
    </header>
  )
}

export default Topbar
