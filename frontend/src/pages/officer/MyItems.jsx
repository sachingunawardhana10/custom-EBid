const managerItems = [
  {
    id: 'ITM001',
    name: 'Dell Latitude Laptop',
    category: 'Electronics',
    condition: 'Good',
    startingPrice: 85000,
    status: 'ASSIGNED_TO_AUCTION',
  },
  {
    id: 'ITM002',
    name: 'Office Furniture Set',
    category: 'Furniture',
    condition: 'Used',
    startingPrice: 45000,
    status: 'AVAILABLE',
  },
  {
    id: 'ITM003',
    name: 'Canon Camera',
    category: 'Electronics',
    condition: 'Excellent',
    startingPrice: 65000,
    status: 'SOLD',
  },
]

function MyItems() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h2>My Items</h2>
          <p>View items assigned to you for auction management.</p>
        </div>
      </div>

      <div className="content-card">
        <h3>Assigned Items</h3>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>ITEM ID</th>
                <th>ITEM NAME</th>
                <th>CATEGORY</th>
                <th>CONDITION</th>
                <th>STARTING PRICE</th>
                <th>STATUS</th>
                <th>ACTION</th>
              </tr>
            </thead>

            <tbody>
              {managerItems.map((item) => (
                <tr key={item.id}>
                  <td>{item.id}</td>
                  <td>{item.name}</td>
                  <td>{item.category}</td>
                  <td>{item.condition}</td>
                  <td>
                    LKR {item.startingPrice.toLocaleString('en-US')}
                  </td>
                  <td>
                    <span
                      className={`status-badge ${
                        item.status === 'AVAILABLE'
                          ? 'status-pending'
                          : item.status === 'SOLD'
                            ? 'status-inactive'
                            : 'status-active'
                      }`}
                    >
                      {item.status.replaceAll('_', ' ')}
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

export default MyItems
