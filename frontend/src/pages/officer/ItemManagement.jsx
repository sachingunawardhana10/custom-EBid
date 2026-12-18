const items = [
  {
    id: 'ITM001',
    title: 'Dell Latitude Laptop',
    category: 'Electronics',
    condition: 'Good',
    price: 85000,
    status: 'AVAILABLE',
  },
  {
    id: 'ITM002',
    title: 'Office Furniture Set',
    category: 'Furniture',
    condition: 'Used',
    price: 45000,
    status: 'ASSIGNED_TO_AUCTION',
  },
  {
    id: 'ITM003',
    title: 'Canon Camera',
    category: 'Electronics',
    condition: 'Excellent',
    price: 65000,
    status: 'SOLD',
  },
]

function ItemManagement() {
  return (
    <div className="page-container">
      <div className="page-heading">
        <div>
          <h2>Item Management</h2>
          <p>View and manage items registered on the platform.</p>
        </div>

        <button className="primary-btn" type="button">
          + Add Item
        </button>
      </div>

      <div className="content-card">
        <h3>Registered Items</h3>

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
              {items.map((item) => (
                <tr key={item.id}>
                  <td>{item.id}</td>
                  <td>{item.title}</td>
                  <td>{item.category}</td>
                  <td>{item.condition}</td>
                  <td>
                    LKR {item.price.toLocaleString('en-US')}
                  </td>
                  <td>
                    <span
                      className={`status-badge ${
                        item.status === 'AVAILABLE'
                          ? 'status-active'
                          : item.status === 'SOLD'
                            ? 'status-inactive'
                            : 'status-pending'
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

export default ItemManagement
