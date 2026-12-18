const reportStats = [
  {
    title: 'Total Auctions',
    value: '156',
    description: 'All auctions created',
  },
  {
    title: 'Completed Auctions',
    value: '89',
    description: 'Successfully closed',
  },
  {
    title: 'Cancelled Auctions',
    value: '12',
    description: 'Cancelled auctions',
  },
  {
    title: 'Registered Items',
    value: '186',
    description: 'Items listed on platform',
  },
]

function Reports() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h2>Reports & Analytics</h2>
          <p>Monitor platform performance and auction activities.</p>
        </div>

        <button className="primary-btn" type="button">
          Export Report
        </button>
      </div>

      <div className="stats-grid">
        {reportStats.map((stat) => (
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
        <h3>Auction Performance Overview</h3>
        <p>
          This section will display auction performance,
          item statistics, and platform activity reports.
        </p>
      </div>
    </div>
  )
}

export default Reports
