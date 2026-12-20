import { NavLink } from 'react-router-dom'

function AuctionManagerSidebar() {
  const menuItems = [
    {
      label: 'Dashboard',
      path: '/officer/dashboard',
      icon: '⌂',
    },
    {
      label: 'My Items',
      path: '/officer/my-items',
      icon: '▤',
    },
    {
      label: 'My Auctions',
      path: '/officer/my-auctions',
      icon: '◇',
    },
    {
      label: 'Auction Results',
      path: '/officer/results',
      icon: '▥',
    },
  ]

  return (
    <aside className="sidebar">
      <div className="sidebar-brand">
        <div className="brand-icon">E</div>
        <div>
          <h2>Customs eBid</h2>
          <span>AUCTION MANAGER</span>
        </div>
      </div>

      <div className="sidebar-section">
        <p className="sidebar-label">MANAGER MENU</p>

        <nav className="sidebar-nav">
          {menuItems.map((item) => (
            <NavLink
              key={item.path}
              to={item.path}
              className={({ isActive }) =>
                `nav-link ${isActive ? 'active' : ''}`
              }
            >
              <span>{item.icon}</span>
              {item.label}
            </NavLink>
          ))}
        </nav>
      </div>

      <div className="sidebar-bottom">
        <div className="sidebar-user">
          <div className="user-avatar">M</div>
          <div>
            <strong>Auction Manager</strong>
            <span>AUCTION OFFICER</span>
          </div>
        </div>
      </div>
    </aside>
  )
}

export default AuctionManagerSidebar
