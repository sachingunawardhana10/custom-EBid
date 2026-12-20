import { Link } from 'react-router-dom'

const myBids = [
  {
    id: 'AUC001',
    name: 'Toyota Land Cruiser',
    category: 'Vehicles',
    image: 'https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=500&q=80',
    myBid: 8600000,
    currentBid: 8750000,
    status: 'OUTBID',
    timeLeft: '02h 35m',
  },
  {
    id: 'AUC002',
    name: 'Dell Precision Laptop',
    category: 'Electronics',
    image: 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=500&q=80',
    myBid: 190000,
    currentBid: 190000,
    status: 'HIGHEST BID',
    timeLeft: '05h 20m',
  },
  {
    id: 'AUC003',
    name: 'Industrial Generator',
    category: 'Machinery',
    image: 'https://images.unsplash.com/photo-1567789884554-0b844b597180?auto=format&fit=crop&w=500&q=80',
    myBid: 680000,
    currentBid: 680000,
    status: 'HIGHEST BID',
    timeLeft: '01h 10m',
  },
]

function MyBids() {
  return (
    <div className="auctions-page">
      <header className="auctions-header">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>

        <nav className="auctions-nav">
          <Link to="/bidder/auctions">Live Auctions</Link>
          <Link to="/bidder/my-bids" className="active">My Bids</Link>
          <Link to="/bidder/watchlist">Watchlist</Link>
          <Link to="/bidder/notifications">Notifications</Link>
        </nav>

        <Link to="/bidder/login" className="register-btn">Sign in</Link>
      </header>

      <main className="auctions-content">
        <div className="auctions-heading">
          <div>
            <span className="section-eyebrow">YOUR BIDDING ACTIVITY</span>
            <h1>My Bids</h1>
            <p>Track your bids and stay updated on your auction activity.</p>
          </div>
        </div>

        <div className="bid-summary-grid">
          <div className="bid-summary-card">
            <span>Total Bids</span>
            <strong>12</strong>
            <small>Your bidding activity</small>
          </div>

          <div className="bid-summary-card">
            <span>Active Bids</span>
            <strong>03</strong>
            <small>Auctions in progress</small>
          </div>

          <div className="bid-summary-card">
            <span>Winning Bids</span>
            <strong>02</strong>
            <small>Currently highest bidder</small>
          </div>

          <div className="bid-summary-card">
            <span>Outbid</span>
            <strong>01</strong>
            <small>Auctions requiring attention</small>
          </div>
        </div>

        <section className="my-bids-section">
          <div className="my-bids-title">
            <h2>Active Bidding Activity</h2>
            <Link to="/bidder/auctions">Explore more auctions →</Link>
          </div>

          <div className="my-bids-list">
            {myBids.map((bid) => (
              <article className="my-bid-card" key={bid.id}>
                <img src={bid.image} alt={bid.name} />

                <div className="my-bid-details">
                  <span className="auction-category">{bid.category}</span>
                  <h3>{bid.name}</h3>
                  <p>Auction ID: {bid.id}</p>
                </div>

                <div className="my-bid-prices">
                  <span>Your bid</span>
                  <strong>LKR {bid.myBid.toLocaleString()}</strong>
                  <small>
                    Current bid: LKR {bid.currentBid.toLocaleString()}
                  </small>
                </div>

                <div className="my-bid-status">
                  <span className={`bid-status ${bid.status === 'OUTBID' ? 'outbid' : 'winning'}`}>
                    {bid.status}
                  </span>
                  <small>{bid.timeLeft} remaining</small>
                </div>

                <Link
                  to={`/bidder/auction/${bid.id}`}
                  className="bid-view-link"
                >
                  View Auction →
                </Link>
              </article>
            ))}
          </div>
        </section>
      </main>
    </div>
  )
}

export default MyBids
