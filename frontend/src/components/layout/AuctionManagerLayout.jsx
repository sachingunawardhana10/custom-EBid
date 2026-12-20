import AuctionManagerSidebar from './AuctionManagerSidebar'
import Topbar from './Topbar'

function AuctionManagerLayout({ children }) {
  return (
    <div className="dashboard-layout">
      <AuctionManagerSidebar />

      <div className="dashboard-main">
        <Topbar />

        <main className="dashboard-content">
          {children}
        </main>
      </div>
    </div>
  )
}

export default AuctionManagerLayout