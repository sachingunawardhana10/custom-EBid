function Sidebar() {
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
          <a href="#" className="nav-link active">
            <span>▦</span>
            Dashboard
          </a>

          <a href="#" className="nav-link">
            <span>♙</span>
            User Management
          </a>

          <a href="#" className="nav-link">
            <span>▤</span>
            Item Management
          </a>

          <a href="#" className="nav-link">
            <span>◇</span>
            Auction Management
          </a>

          <a href="#" className="nav-link">
            <span>◷</span>
            Reports
          </a>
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
