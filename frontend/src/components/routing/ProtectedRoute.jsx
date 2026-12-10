import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import styles from '../../styles/RouteLoading.module.css'

export function ProtectedRoute() {
  const { isAuthenticated, loading } = useAuth()
  const location = useLocation()

  if (loading) return <div className={styles.loading}>Cargando sesión…</div>
  if (!isAuthenticated) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return <Outlet />
}

export function PublicOnlyRoute() {
  const { isAuthenticated, loading } = useAuth()
  if (loading) return <div className={styles.loading}>Cargando…</div>
  if (isAuthenticated) return <Navigate to="/diario" replace />
  return <Outlet />
}
