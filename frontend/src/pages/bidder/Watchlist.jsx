import { useState } from 'react'
import { Link } from 'react-router-dom'

const initialWatchlist = [
  {
    id: 'AUC001',
    name: 'Toyota Land Cruiser',
    category: 'Vehicles',
    image: 'https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=800&q=85',
    currentBid: 8600000,
    timeLeft: '02h 35m',
    bids: 12,
  },
  {
    id: 'AUC002',
    name: 'Dell Precision Laptop',
    category: 'Electronics',
    image: 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=800&q=85',
    currentBid: 185000,
    timeLeft: '05h 20m',
    bids: 8,
  },
  {
    id: 'AUC004',
    name: 'Canon Professional Camera',
    category: 'Electronics',
    image: 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=800&q=85',
    currentBid: 95000,
    timeLeft: '1d 04h',
    bids: 6,
  },
]

function Watchlist() {
  const [watchlist, setWatchlist] = useState(initialWatchlist)

  const removeFromWatchlist = (id) => {
    setWatchlist((previous) =>
      previous.filter((item) => item.id !== id)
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
          <Link to="/bidder/watchlist" className="active">Watchlist</Link>
          <Link to="/bidder/notifications">Notifications</Link>
        </nav>

        <Link to="/bidder/login" className="register-btn">
          Sign in
        </Link>
      </header>

      <main className="auctions-content">
        <div className="auctions-heading">
          <div>
            <span className="section-eyebrow">YOUR SAVED ITEMS</span>
            <h1>My Watchlist</h1>
            <p>Keep track of auctions you're interested in.</p>
          </div>

          <span className="watchlist-count">
            {watchlist.length} Saved Items
          </span>
        </div>

        {watchlist.length > 0 ? (
          <div className="watchlist-grid">
            {watchlist.map((item) => (
              <article className="watchlist-card" key={item.id}>
                <div className="watchlist-image">
                  <img src={item.image} alt={item.name} />
                  <span className="auction-live-badge">LIVE</span>
                </div>

                <div className="watchlist-card-body">
                  <span className="auction-category">
                    {item.category}
                  </span>

                  <h2>{item.name}</h2>

                  <div className="watchlist-price">
                    <div>
                      <span>Current highest bid</span>
                      <strong>
                        LKR {item.currentBid.toLocaleString()}
                      </strong>
                    </div>

                    <div>
                      <span>Time remaining</span>
                      <strong>{item.timeLeft}</strong>
                    </div>
                  </div>

                  <div className="watchlist-card-footer">
                    <span>{item.bids} bids</span>

                    <Link to={`/bidder/auction/${item.id}`}>
                      View Auction →
                    </Link>
                  </div>

                  <button
                    type="button"
                    className="remove-watchlist-button"
                    onClick={() => removeFromWatchlist(item.id)}
                  >
                    Remove from Watchlist
                  </button>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-watchlist">
            <div className="empty-watchlist-icon">♡</div>
            <h2>Your watchlist is empty</h2>
            <p>
              Browse live auctions and save items you're interested in.
            </p>
            <Link to="/bidder/auctions">
              Explore Live Auctions →
            </Link>
          </div>
        )}
      </main>
    </div>
  )
}

export default Watchlist
