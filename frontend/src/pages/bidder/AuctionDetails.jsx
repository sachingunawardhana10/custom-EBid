import { useParams, Link } from 'react-router-dom'
import { useState } from 'react'

const auctionItems = {
  AUC001: {
    name: 'Toyota Land Cruiser',
    category: 'Vehicles',
    condition: 'Good Condition',
    location: 'Colombo, Sri Lanka',
    startingPrice: 8450000,
    currentBid: 8600000,
    increment: 50000,
    bids: 12,
    timeLeft: '02h 35m',
    image: 'https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=1200&q=85',
    description: 'A premium Toyota Land Cruiser available through the Sri Lanka Customs eBid platform. Interested bidders can review the vehicle details and participate in the ongoing auction.',
  },
  AUC002: {
    name: 'Dell Precision Laptop',
    category: 'Electronics',
    condition: 'Good Condition',
    location: 'Colombo, Sri Lanka',
    startingPrice: 185000,
    currentBid: 185000,
    increment: 5000,
    bids: 8,
    timeLeft: '05h 20m',
    image: 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=1200&q=85',
    description: 'Dell Precision professional laptop available for auction. Review the item information and place your bid before the auction closes.',
  },
  AUC003: {
    name: 'Industrial Generator',
    category: 'Machinery',
    condition: 'Used - Good',
    location: 'Colombo, Sri Lanka',
    startingPrice: 650000,
    currentBid: 650000,
    increment: 10000,
    bids: 15,
    timeLeft: '01h 10m',
    image: 'https://images.unsplash.com/photo-1567789884554-0b844b597180?auto=format&fit=crop&w=1200&q=85',
    description: 'Industrial generator available through the Customs eBid auction platform. Bidders can inspect the item information before participating.',
  },
  AUC004: {
    name: 'Canon Professional Camera',
    category: 'Electronics',
    condition: 'Good Condition',
    location: 'Colombo, Sri Lanka',
    startingPrice: 95000,
    currentBid: 95000,
    increment: 5000,
    bids: 6,
    timeLeft: '1d 04h',
    image: 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=1200&q=85',
    description: 'Professional Canon camera available for auction. Explore the item details and participate in the bidding process.',
  },
}

function AuctionDetails() {
  const { id } = useParams()
  const auction = auctionItems[id]

  const [bidAmount, setBidAmount] = useState(
    auction ? auction.currentBid + auction.increment : 0
  )

  const [message, setMessage] = useState('')
  const [messageType, setMessageType] = useState('')

  const [bidHistory, setBidHistory] = useState([
    { bidder: 'Bidder 01', amount: 8600000, time: '10 minutes ago' },
    { bidder: 'Bidder 02', amount: 8550000, time: '25 minutes ago' },
    { bidder: 'Bidder 03', amount: 8500000, time: '40 minutes ago' },
  ])

  if (!auction) {
    return (
      <div className="auction-details-page">
        <h2>Auction not found</h2>
        <Link to="/bidder/auctions">Back to Live Auctions</Link>
      </div>
    )
  }

  const formatPrice = (price) => price.toLocaleString('en-US')

  const handlePlaceBid = () => {
    const minimumBid = auction.currentBid + auction.increment

    if (!Number.isFinite(Number(bidAmount)) || Number(bidAmount) < minimumBid) {
      setMessage(`Your bid must be at least LKR ${formatPrice(minimumBid)}.`)
      setMessageType('error')
      return
    }

    setBidHistory((previous) => [
      {
        bidder: 'You',
        amount: Number(bidAmount),
        time: 'Just now',
      },
      ...previous,
    ])

    auction.currentBid = Number(bidAmount)
    auction.bids += 1

    setBidAmount(auction.currentBid + auction.increment)
    setMessage('Your sample bid has been placed successfully!')
    setMessageType('success')
  }

  return (
    <div className="auction-details-page">
      <header className="auctions-header">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>

        <nav className="auctions-nav">
          <Link to="/bidder/auctions">Live Auctions</Link>
          <Link to="/bidder/my-bids">My Bids</Link>
          <Link to="/bidder/watchlist">Watchlist</Link>
          <Link to="/bidder/notifications">Notifications</Link>
        </nav>

        <Link to="/bidder/login" className="register-btn">Sign in</Link>
      </header>

      <main className="auction-details-content">
        <Link to="/bidder/auctions" className="back-link">
          ← Back to Live Auctions
        </Link>

        <div className="auction-details-heading">
          <div>
            <span className="section-eyebrow">{auction.category}</span>
            <h1>{auction.name}</h1>
            <p>Auction ID: {id}</p>
          </div>

          <span className="auction-live-badge">LIVE AUCTION</span>
        </div>

        <div className="auction-details-grid">
          <section className="auction-item-section">
            <div className="auction-detail-image">
              <img src={auction.image} alt={auction.name} />
            </div>

            <div className="auction-description-card">
              <h2>Item Description</h2>
              <p>{auction.description}</p>

              <div className="auction-specifications">
                <div>
                  <span>Category</span>
                  <strong>{auction.category}</strong>
                </div>
                <div>
                  <span>Condition</span>
                  <strong>{auction.condition}</strong>
                </div>
                <div>
                  <span>Location</span>
                  <strong>{auction.location}</strong>
                </div>
                <div>
                  <span>Auction ID</span>
                  <strong>{id}</strong>
                </div>
              </div>
            </div>
          </section>

          <aside className="auction-bidding-section">
            <div className="auction-price-card">
              <span className="bidding-label">CURRENT HIGHEST BID</span>
              <h2>LKR {formatPrice(auction.currentBid)}</h2>

              <div className="auction-countdown">
                <span>Time Remaining</span>
                <strong>{auction.timeLeft}</strong>
              </div>

              <div className="bidding-divider" />

              <div className="bid-information">
                <div>
                  <span>Starting Price</span>
                  <strong>LKR {formatPrice(auction.startingPrice)}</strong>
                </div>
                <div>
                  <span>Minimum Increment</span>
                  <strong>LKR {formatPrice(auction.increment)}</strong>
                </div>
                <div>
                  <span>Total Bids</span>
                  <strong>{auction.bids}</strong>
                </div>
              </div>
            </div>

            <div className="place-bid-card">
              <h2>Place Your Bid</h2>
              <p>Enter an amount equal to or higher than the minimum required bid.</p>

              <label htmlFor="bidAmount">Your Bid Amount (LKR)</label>

              <input
                id="bidAmount"
                type="number"
                min={auction.currentBid + auction.increment}
                step={auction.increment}
                value={bidAmount}
                onChange={(event) => {
                  setBidAmount(event.target.value)
                  setMessage('')
                  setMessageType('')
                }}
              />

              <small>
                Minimum bid: LKR {formatPrice(auction.currentBid + auction.increment)}
              </small>

              <button
                type="button"
                className="place-bid-button"
                onClick={handlePlaceBid}
              >
                Place Bid
              </button>

              {message && (
                <p className={`bid-feedback ${messageType}`}>
                  {message}
                </p>
              )}

              <p className="bid-disclaimer">
                By placing a bid, you acknowledge the auction terms and conditions.
              </p>
            </div>
          </aside>
        </div>

        <section className="bid-history-section">
          <h2>Recent Bidding Activity</h2>

          <div className="bid-history-list">
            {bidHistory.map((bid, index) => (
              <div className="bid-history-row" key={index}>
                <div>
                  <strong>{bid.bidder}</strong>
                  <span>{bid.time}</span>
                </div>

                <strong>LKR {formatPrice(bid.amount)}</strong>
              </div>
            ))}
          </div>
        </section>
      </main>
    </div>
  )
}

export default AuctionDetails
