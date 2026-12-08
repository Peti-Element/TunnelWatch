import { Navigate, Outlet, Route, Routes } from 'react-router'
import { useAuth } from './auth/authContext'
import Layout from './components/Layout'
import LoginPage from './pages/LoginPage'
import MachineDetailPage from './pages/MachineDetailPage'
import MachinesPage from './pages/MachinesPage'
import NotFoundPage from './pages/NotFoundPage'

function RequireAuth() {
  const { token } = useAuth()
  if (!token) {
    return <Navigate to="/login" replace />
  }
  return <Outlet />
}

/* Sve rute aplikacije; zaštićene stranice traže prijavu i prikazuju se unutar zajedničkog Layouta. */
function App() {
  return (
    <Routes>
      <Route path="login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<Layout />}>
          <Route index element={<Navigate to="/machines" replace />} />
          <Route path="machines" element={<MachinesPage />} />
          <Route path="machines/:id" element={<MachineDetailPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  )
}

export default App
