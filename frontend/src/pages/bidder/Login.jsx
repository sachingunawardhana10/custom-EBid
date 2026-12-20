import { Link } from 'react-router-dom'

function Login() {
  return (
    <div className="auth-page">
      <div className="auth-brand">
        <Link to="/" className="public-brand">
          <span className="brand-icon">E</span>
          <span>CUSTOMS eBID</span>
        </Link>
      </div>

      <div className="auth-container login-container">
        <div className="auth-heading">
          <span className="section-eyebrow">WELCOME BACK</span>
          <h1>Sign in to eBid</h1>
          <p>
            Access your account and continue participating in auctions.
          </p>
        </div>

        <form className="auth-form">
          <div className="auth-field">
            <label>Email Address</label>
            <input
              type="email"
              placeholder="Enter your email address"
            />
          </div>

          <div className="auth-field">
            <label>Password</label>
            <input
              type="password"
              placeholder="Enter your password"
            />
          </div>

          <div className="login-options">
            <label className="auth-checkbox">
              <input type="checkbox" />
              <span>Remember me</span>
            </label>

            <a href="#forgot-password">Forgot password?</a>
          </div>

          <button type="button" className="auth-submit">
            Sign In
          </button>
        </form>

        <p className="auth-switch">
          Don't have an account?{' '}
          <Link to="/bidder/register">Create an account</Link>
        </p>

        <Link to="/" className="auth-back">
          ← Back to homepage
        </Link>
      </div>
    </div>
  )
}

export default Login
