import { Link } from 'react-router-dom'
import { useState } from 'react'

const initialNotifications = [
  {
    id: 1,
    type: 'outbid',
    title: 'You have been outbid!',
    message: 'Another bidder has placed a higher bid on Toyota Land Cruiser.',
    time: '10 minutes ago',
    read: false,
  },
  {
    id: 2,
    type: 'winning',
    title: 'You are the highest bidder!',
    message: 'Your bid on Dell Precision Laptop is currently the highest.',
    time: '35 minutes ago',
    read: false,
  },
  {
    id: 3,
    type: 'reminder',
    title: 'Auction ending soon',
    message: 'The auction for Industrial Generator will end soon.',
    time: '1 hour ago',
    read: false,
  },
  {
    id: 4,
    type: 'success',
    title: 'Bid placed successfully',
    message: 'Your bid of LKR 190,000 was successfully recorded.',
    time: 'Yesterday',
    read: true,
  },
  {
    id: 5,
    type: 'result',
    title: 'Auction result available',
    message: 'The result of your previous auction is now available.',
    time: '2 days ago',
    read: true,
  },
]

function Notifications() {
  const [notifications, setNotifications] = useState(initialNotifications)

  const unreadCount = notifications.filter(
    (notification) => !notification.read
  ).length

  const handleMarkAllAsRead = () => {
    setNotifications((previous) =>
      previous.map((notification) => ({
        ...notification,
        read: true,
      }))
    )
  }

  return (
    <div className="auctions-page">
      <header className="auctions-header">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>

        <nav className="auctions-nav">
          <Link to="/bidder/auctions">Live Auctions</Link>
          <Link to="/bidder/my-bids">My Bids</Link>
          <Link to="/bidder/watchlist">Watchlist</Link>
          <Link to="/bidder/notifications" className="active">
            Notifications
          </Link>
        </nav>

        <Link to="/bidder/login" className="register-btn">Sign in</Link>
      </header>

      <main className="auctions-content">
        <div className="auctions-heading">
          <div>
            <span className="section-eyebrow">STAY INFORMED</span>
            <h1>Notifications</h1>
            <p>Keep track of your bidding activity and auction updates.</p>
          </div>

          <span className="notification-count">
            {unreadCount} Unread
          </span>
        </div>

        <section className="notifications-section">
          <div className="notifications-toolbar">
            <h2>Recent Notifications</h2>

            <button
              type="button"
              onClick={handleMarkAllAsRead}
              disabled={unreadCount === 0}
            >
              Mark all as read
            </button>
          </div>

          <div className="notifications-list">
            {notifications.map((notification) => (
              <article
                className={`notification-card ${!notification.read ? 'unread' : ''}`}
                key={notification.id}
              >
                <div className={`notification-icon ${notification.type}`}>
                  {notification.type === 'outbid' && '↑'}
                  {notification.type === 'winning' && '★'}
                  {notification.type === 'reminder' && '◷'}
                  {notification.type === 'success' && '✓'}
                  {notification.type === 'result' && '◈'}
                </div>

                <div className="notification-content">
                  <h3>{notification.title}</h3>
                  <p>{notification.message}</p>
                  <span>{notification.time}</span>
                </div>

                {!notification.read && (
                  <span className="unread-indicator">NEW</span>
                )}
              </article>
            ))}
          </div>
        </section>
      </main>
    </div>
  )
}

export default Notifications
