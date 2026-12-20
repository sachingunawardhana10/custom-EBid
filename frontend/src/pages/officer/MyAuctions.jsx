const assignedAuctions = [
  {
    id: 'AUC001',
    item: 'Dell Latitude Laptop',
    category: 'Electronics',
    startingPrice: 85000,
    startDate: '20 Dec 2026',
    startTime: '10:00 AM',
    endTime: '12:00 PM',
    status: 'SCHEDULED',
  },
  {
    id: 'AUC002',
    item: 'Office Furniture Set',
    category: 'Furniture',
    startingPrice: 45000,
    startDate: '21 Dec 2026',
    startTime: '09:00 AM',
    endTime: '11:00 AM',
    status: 'LIVE',
  },
  {
    id: 'AUC003',
    item: 'Canon Camera',
    category: 'Electronics',
    startingPrice: 65000,
    startDate: '22 Dec 2026',
    startTime: '02:00 PM',
    endTime: '04:00 PM',
    status: 'COMPLETED',
  },
  {
    id: 'AUC004',
    item: 'Industrial Generator',
    category: 'Machinery',
    startingPrice: 120000,
    startDate: '24 Dec 2026',
    startTime: '11:00 AM',
    endTime: '01:00 PM',
    status: 'CANCELLED',
  },
]

function MyAuctions() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h2>My Auctions</h2>
          <p>View and manage auctions assigned to you.</p>
        </div>
      </div>

      <div className="content-card">
        <h3>Assigned Auctions</h3>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>AUCTION ID</th>
                <th>ITEM</th>
                <th>CATEGORY</th>
                <th>STARTING PRICE</th>
                <th>DATE</th>
                <th>TIME</th>
                <th>STATUS</th>
                <th>ACTION</th>
              </tr>
            </thead>

            <tbody>
              {assignedAuctions.map((auction) => (
                <tr key={auction.id}>
                  <td>{auction.id}</td>
                  <td>{auction.item}</td>
                  <td>{auction.category}</td>
                  <td>
                    LKR {auction.startingPrice.toLocaleString('en-US')}
                  </td>
                  <td>{auction.startDate}</td>
                  <td>
                    {auction.startTime} - {auction.endTime}
                  </td>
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

export default MyAuctions
