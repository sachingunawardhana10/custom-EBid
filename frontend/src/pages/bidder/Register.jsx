import { Link } from 'react-router-dom'

function Register() {
  return (
    <div className="auth-page">
      <div className="auth-brand">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>
      </div>

      <div className="auth-container">
        <div className="auth-heading">
          <span className="section-eyebrow">JOIN CUSTOMS eBID</span>
          <h1>Create your account</h1>
          <p>
            Register as a bidder and participate in official online auctions.
          </p>
        </div>

        <form className="auth-form">
          <div className="auth-field">
            <label>Full Name</label>
            <input type="text" placeholder="Enter your full name" />
          </div>

          <div className="auth-field">
            <label>NIC / Passport Number</label>
            <input type="text" placeholder="Enter your identification number" />
          </div>

          <div className="auth-field">
            <label>Email Address</label>
            <input type="email" placeholder="Enter your email address" />
          </div>

          <div className="auth-field">
            <label>Phone Number</label>
            <input type="tel" placeholder="Enter your phone number" />
          </div>

          <div className="auth-field">
            <label>Password</label>
            <input type="password" placeholder="Create a password" />
          </div>

          <div className="auth-field">
            <label>Confirm Password</label>
            <input type="password" placeholder="Confirm your password" />
          </div>

          <label className="auth-checkbox">
            <input type="checkbox" />
            <span>
              I agree to the platform's terms and conditions.
            </span>
          </label>

          <button type="button" className="auth-submit">
            Create Account
          </button>
        </form>

        <p className="auth-switch">
          Already have an account? <Link to="/bidder/login">Sign in</Link>
        </p>

        <Link to="/" className="auth-back">
          ← Back to homepage
        </Link>
      </div>
    </div>
  )
}

export default Register
