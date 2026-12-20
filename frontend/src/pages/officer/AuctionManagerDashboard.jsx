const managerStats = [
  {
    title: 'Assigned Auctions',
    value: '12',
    description: 'Total auctions assigned to you',
  },
  {
    title: 'Upcoming Auctions',
    value: '05',
    description: 'Scheduled to take place',
  },
  {
    title: 'Live Auctions',
    value: '03',
    description: 'Currently in progress',
  },
  {
    title: 'Completed Auctions',
    value: '04',
    description: 'Successfully completed',
  },
]

const recentAuctions = [
  {
    id: 'AUC001',
    item: 'Dell Latitude Laptop',
    date: '20 Dec 2026',
    time: '10:00 AM',
    status: 'SCHEDULED',
  },
  {
    id: 'AUC002',
    item: 'Office Furniture Set',
    date: '21 Dec 2026',
    time: '09:00 AM',
    status: 'LIVE',
  },
  {
    id: 'AUC003',
    item: 'Canon Camera',
    date: '22 Dec 2026',
    time: '02:00 PM',
    status: 'COMPLETED',
  },
]

function AuctionManagerDashboard() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h2>Overview</h2>
          <p>Welcome back! Here's your auction activity overview.</p>
        </div>
      </div>

      <div className="stats-grid">
        {managerStats.map((stat) => (
          <div className="stat-card" key={stat.title}>
            <div className="stat-info">
              <span>{stat.title}</span>
              <h3>{stat.value}</h3>
              <p>{stat.description}</p>
            </div>
          </div>
        ))}
      </div>

      <div className="content-card">
        <h3>Recent Auctions</h3>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>AUCTION ID</th>
                <th>ITEM</th>
                <th>DATE</th>
                <th>TIME</th>
                <th>STATUS</th>
                <th>ACTION</th>
              </tr>
            </thead>

            <tbody>
              {recentAuctions.map((auction) => (
                <tr key={auction.id}>
                  <td>{auction.id}</td>
                  <td>{auction.item}</td>
                  <td>{auction.date}</td>
                  <td>{auction.time}</td>
                  <td>
                    <span
                      className={`status-badge ${
                        auction.status === 'LIVE'
                          ? 'status-active'
                          : auction.status === 'COMPLETED'
                            ? 'status-inactive'
                            : 'status-pending'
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

export default AuctionManagerDashboard
