import { Link } from 'react-router-dom'

function LandingPage() {
  return (
    <div className="bidder-landing">
      <header className="public-header">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>

        <nav className="public-nav">
          <a href="#auctions">Browse Auctions</a>
          <a href="#how-it-works">How It Works</a>
          <a href="#about">About</a>
        </nav>

        <div className="public-header-actions">
          <Link to="/bidder/login" className="login-link">
            Sign in
          </Link>
          <Link to="/bidder/register" className="register-btn">
            Create account
          </Link>
        </div>
      </header>

      <main>
        <section className="landing-hero">
          <div className="hero-content">
            <span className="hero-eyebrow">
              SRI LANKA CUSTOMS OFFICIAL AUCTION PLATFORM
            </span>

            <h1>
              Bid with
              <br />
              confidence.
              <br />
              <span>Win with</span>
              <br />
              <span>transparency.</span>
            </h1>

            <p>
              Discover valuable opportunities through secure,
              transparent and competitive online auctions.
              Your next opportunity starts here.
            </p>

            <div className="hero-actions">
              <Link to="/bidder/auctions" className="primary-btn">
                Explore live auctions →
              </Link>

              <a href="#how-it-works" className="secondary-btn">
                How bidding works
              </a>
            </div>

            <div className="hero-trust">
              <span>✓ Official platform</span>
              <span>✓ Secure bidding</span>
              <span>✓ Transparent process</span>
            </div>
          </div>

          <div className="hero-featured">
            <div className="featured-image">
              <img
                src="https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?auto=format&fit=crop&w=1200&q=85"
                alt="Luxury sedan"
              />
              <span className="featured-label">
                FEATURED AUCTION
              </span>
            </div>

            <div className="featured-details">
              <div>
                <span className="featured-category">
                  VEHICLE AUCTION
                </span>
                <h2>2021 Performance Sedan</h2>
              </div>

              <div className="featured-price">
                <span>Starting bid</span>
                <strong>LKR 8,450,000</strong>
              </div>

              <Link to="/bidder/auctions" className="featured-link">
                View auction →
              </Link>
            </div>
          </div>
        </section>

        <section id="auctions" className="landing-auctions">
          <span className="section-eyebrow">DISCOVER OPPORTUNITIES</span>
          <h2>Find your next opportunity</h2>
          <p>
            Explore a range of items available through official
            Customs auctions.
          </p>

          <div className="landing-category-grid">
            {['Vehicles', 'Electronics', 'Machinery', 'Other Items'].map(
              (category) => (
                <Link
                  to="/bidder/auctions"
                  className="landing-category"
                  key={category}
                >
                  <span>{category}</span>
                  <span>Explore →</span>
                </Link>
              )
            )}
          </div>
        </section>

        <section id="how-it-works" className="landing-info">
          <h2>How eBid works</h2>
          <p>
            Create your account, find an auction, place your bid
            and complete the settlement process.
          </p>
        </section>

        <section id="about" className="landing-info">
          <h2>A new standard for public auctions</h2>
          <p>
            Built around trust, transparency and accessibility
            for every bidder.
          </p>
        </section>
      </main>

      <footer className="public-footer">
        <span>© 2026 Customs eBid. All rights reserved.</span>
        <span>Official. Secure. Transparent.</span>
      </footer>
    </div>
  )
}

export default LandingPage
