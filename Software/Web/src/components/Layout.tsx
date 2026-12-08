import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/authContext'

function Layout() {
  const { signOut } = useAuth()

  return (
    <>
      <header className="app-header">
        <div className="app-header-inner">
          <Link to="/machines" className="brand">
            <span className="brand-mark" aria-hidden="true">TW</span>
            TunnelWatch
          </Link>
          <nav className="app-nav">
            <NavLink to="/machines">Strojevi</NavLink>
          </nav>
          <button type="button" className="button header-logout" onClick={signOut}>
            Odjava
          </button>
        </div>
      </header>
      <main className="app-main">
        <Outlet />
      </main>
    </>
  )
}

export default Layout
