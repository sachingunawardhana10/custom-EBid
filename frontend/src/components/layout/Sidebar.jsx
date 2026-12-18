import { NavLink } from 'react-router-dom'

function Sidebar() {
  const menuItems = [
    { label: 'Dashboard', path: '/admin/dashboard', icon: '⌂' },
    { label: 'User Management', path: '/admin/users', icon: '♙' },
    { label: 'Item Management', path: '/officer/items', icon: '▤' },
    { label: 'Auction Management', path: '/officer/auctions', icon: '◇' },
    { label: 'Reports', path: '/admin/reports', icon: '▥' },
  ]

  return (
    <aside className="sidebar">
      <div className="sidebar-brand">
        <div className="brand-icon">E</div>
        <div>
          <h2>Customs eBid</h2>
          <span>AUCTION PLATFORM</span>
        </div>
      </div>

      <div className="sidebar-section">
        <p className="sidebar-label">MAIN MENU</p>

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
          <div className="user-avatar">A</div>
          <div>
            <strong>Administrator</strong>
            <span>ADMIN</span>
          </div>
        </div>
      </div>
    </aside>
  )
}

export default Sidebar
