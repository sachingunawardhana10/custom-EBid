function UserManagement() {
  const users = [
    {
      id: 'USR001',
      name: 'Kamal Perera',
      email: 'kamal@example.com',
      role: 'Bidder',
      status: 'Active',
    },
    {
      id: 'USR002',
      name: 'Nimali Silva',
      email: 'nimali@example.com',
      role: 'Auction Officer',
      status: 'Active',
    },
    {
      id: 'USR003',
      name: 'Sahan Fernando',
      email: 'sahan@example.com',
      role: 'Bidder',
      status: 'Inactive',
    },
  ]

  return (
    <>
      <div className="page-heading">
        <div>
          <h2>User Management</h2>
          <p>View and manage registered platform users.</p>
        </div>

        <button className="primary-btn" type="button">
          + Add User
        </button>
      </div>

      <div className="content-card">
        <h3>Registered Users</h3>

        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>User ID</th>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>

            <tbody>
              {users.map((user) => (
                <tr key={user.id}>
                  <td>{user.id}</td>
                  <td>{user.name}</td>
                  <td>{user.email}</td>
                  <td>{user.role}</td>
                  <td>
                    <span
                      className={`status-badge ${
                        user.status === 'Active' ? 'status-active' : 'status-inactive'
                      }`}
                    >
                      {user.status}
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
    </>
  )
}

export default UserManagement
