const auctions = [
  {
    id: 'AUC001',
    item: 'Dell Latitude Laptop',
    startingPrice: 85000,
    minimumIncrement: 1000,
    startDate: '2026-12-20 10:00',
    endDate: '2026-12-20 12:00',
    status: 'SCHEDULED',
  },
  {
    id: 'AUC002',
    item: 'Office Furniture Set',
    startingPrice: 45000,
    minimumIncrement: 500,
    startDate: '2026-12-15 09:00',
    endDate: '2026-12-15 11:00',
    status: 'CLOSED',
  },
  {
    id: 'AUC003',
    item: 'Canon Camera',
    startingPrice: 65000,
    minimumIncrement: 1000,
    startDate: '2026-12-22 14:00',
    endDate: '2026-12-22 16:00',
    status: 'CANCELLED',
  },
]

function AuctionManagement() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h2>Auction Management</h2>
          <p>View and manage scheduled and completed auctions.</p>
        </div>

        <button className="primary-btn" type="button">
          + Create Auction
        </button>
      </div>

      <div className="content-card">
        <h3>Registered Auctions</h3>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>AUCTION ID</th>
                <th>ITEM</th>
                <th>STARTING PRICE</th>
                <th>MIN. INCREMENT</th>
                <th>START DATE</th>
                <th>END DATE</th>
                <th>STATUS</th>
                <th>ACTION</th>
              </tr>
            </thead>

            <tbody>
              {auctions.map((auction) => (
                <tr key={auction.id}>
                  <td>{auction.id}</td>
                  <td>{auction.item}</td>
                  <td>LKR {auction.startingPrice.toLocaleString('en-US')}</td>
                  <td>LKR {auction.minimumIncrement.toLocaleString('en-US')}</td>
                  <td>{auction.startDate}</td>
                  <td>{auction.endDate}</td>
                  <td>
                    <span
                      className={`status-badge ${
                        auction.status === 'SCHEDULED'
                          ? 'status-pending'
                          : auction.status === 'CLOSED'
                            ? 'status-active'
                            : 'status-inactive'
                      }`}
                    >
                      {auction.status}
                    </span>
                  </td>
                  <td>
                    <button className="table-action" type="button">
                      View
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}

export default AuctionManagement
