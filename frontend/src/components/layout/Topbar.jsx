function Topbar() {
  return (
    <header className="topbar">
      <div className="topbar-heading">
        <h1>Dashboard</h1>
        <p>Welcome back! Here's what's happening today.</p>
      </div>

      <div className="topbar-actions">
        <button className="notification-btn" type="button" aria-label="Notifications">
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
