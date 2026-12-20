import { Link } from 'react-router-dom'

const auctions = [
  {
    id: 'AUC001',
    name: 'Toyota Land Cruiser',
    category: 'Vehicles',
    price: 8450000,
    bids: 12,
    timeLeft: '02h 35m',
    status: 'LIVE',
    image: 'https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=800&q=85',
  },
  {
    id: 'AUC002',
    name: 'Dell Precision Laptop',
    category: 'Electronics',
    price: 185000,
    bids: 8,
    timeLeft: '05h 20m',
    status: 'LIVE',
    image: 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=800&q=85',
  },
  {
    id: 'AUC003',
    name: 'Industrial Generator',
    category: 'Machinery',
    price: 650000,
    bids: 15,
    timeLeft: '01h 10m',
    status: 'LIVE',
    image: 'https://images.unsplash.com/photo-1567789884554-0b844b597180?auto=format&fit=crop&w=800&q=85',
  },
  {
    id: 'AUC004',
    name: 'Canon Professional Camera',
    category: 'Electronics',
    price: 95000,
    bids: 6,
    timeLeft: '1d 04h',
    status: 'LIVE',
    image: 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=800&q=85',
  },
]

function LiveAuctions() {
  return (
    <div className="auctions-page">
      <header className="auctions-header">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>

        <nav className="auctions-nav">
          <Link to="/bidder/auctions" className="active">
            Live Auctions
          </Link>
          <Link to="/bidder/my-bids">My Bids</Link>
          <Link to="/bidder/watchlist">Watchlist</Link>
          <Link to="/bidder/notifications">Notifications</Link>
        </nav>

        <Link to="/bidder/login" className="register-btn">
          Sign in
        </Link>
      </header>

      <main className="auctions-content">
        <div className="auctions-heading">
          <div>
            <span className="section-eyebrow">DISCOVER OPPORTUNITIES</span>
            <h1>Live Auctions</h1>
            <p>
              Explore available items and participate in ongoing auctions.
            </p>
          </div>

          <span className="live-indicator">
            <span></span> LIVE NOW
          </span>
        </div>

        <div className="auction-filters">
          <input
            type="text"
            placeholder="Search auctions..."
          />

          <select defaultValue="All Categories">
            <option>All Categories</option>
            <option>Vehicles</option>
            <option>Electronics</option>
            <option>Machinery</option>
            <option>Other Items</option>
          </select>

          <select defaultValue="Ending Soon">
            <option>Ending Soon</option>
            <option>Recently Added</option>
            <option>Highest Bid</option>
            <option>Lowest Bid</option>
          </select>
        </div>

        <div className="auction-grid">
          {auctions.map((auction) => (
            <article className="auction-card" key={auction.id}>
              <div className="auction-card-image">
                <img src={auction.image} alt={auction.name} />
                <span className="auction-live-badge">LIVE</span>
              </div>

              <div className="auction-card-body">
                <span className="auction-category">
                  {auction.category}
                </span>

                <h2>{auction.name}</h2>

                <div className="auction-card-info">
                  <div>
                    <span>Current bid</span>
                    <strong>
                      LKR {auction.price.toLocaleString()}
                    </strong>
                  </div>

                  <div>
                    <span>Time remaining</span>
                    <strong>{auction.timeLeft}</strong>
                  </div>
                </div>

                <div className="auction-card-footer">
                  <span>{auction.bids} bids</span>
                  <Link to={`/bidder/auction/${auction.id}`}>
                    View Details →
                  </Link>
                </div>
              </div>
            </article>
          ))}
        </div>
      </main>
    </div>
  )
}

export default LiveAuctions
