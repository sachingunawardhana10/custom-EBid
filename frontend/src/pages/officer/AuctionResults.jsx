const auctionResults = [
  {
    id: 'AUC001',
    item: 'Dell Latitude Laptop',
    winner: 'Kamal Perera',
    finalPrice: 92000,
    startingPrice: 85000,
    date: '2026-12-10',
    status: 'COMPLETED',
  },
  {
    id: 'AUC002',
    item: 'Office Furniture Set',
    winner: 'Nimal Fernando',
    finalPrice: 52000,
    startingPrice: 45000,
    date: '2026-12-12',
    status: 'COMPLETED',
  },
  {
    id: 'AUC003',
    item: 'Canon Camera',
    winner: 'No winning bid',
    finalPrice: null,
    startingPrice: 65000,
    date: '2026-12-15',
    status: 'NO BIDS',
  },
]

function AuctionResults() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h1>Auction Results</h1>
          <p>View completed auctions and their final outcomes.</p>
        </div>
      </div>

      <div className="content-card">
        <div className="card-heading">
          <h2>Completed Auction Results</h2>
          <span>{auctionResults.length} Results</span>
        </div>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Auction ID</th>
                <th>Item</th>
                <th>Winner</th>
                <th>Starting Price</th>
                <th>Final Price</th>
                <th>End Date</th>
                <th>Status</th>
              </tr>
            </thead>

            <tbody>
              {auctionResults.map((auction) => (
                <tr key={auction.id}>
                  <td>{auction.id}</td>
                  <td>{auction.item}</td>
                  <td>{auction.winner}</td>
                  <td>
                    Rs. {auction.startingPrice.toLocaleString()}
                  </td>
                  <td>
                    {auction.finalPrice !== null
                      ? `Rs. ${auction.finalPrice.toLocaleString()}`
                      : '-'}
                  </td>
                  <td>{auction.date}</td>
                  <td>
                    <span
                      className={`status-badge ${
                        auction.status === 'COMPLETED'
                          ? 'status-active'
                          : 'status-inactive'
                      }`}
                    >
                      {auction.status}
                    </span>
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

export default AuctionResults
