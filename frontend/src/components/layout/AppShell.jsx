import { Film, LogOut, Search, UserRound } from 'lucide-react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'
import { UserAvatar } from '../common/UserAvatar'
import styles from '../../styles/AppShell.module.css'

export function AppShell({ children }) {
  const { user, isAuthenticated, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/')
  }

  return (
    <div className={styles.app}>
      <header className={styles.header}>
        <div className={styles.headerInner}>
          <Link to="/" className={styles.brand} aria-label="Fresh Carrots inicio">
            <span className={styles.brandMark}><Film size={20} /></span>
            <span>fresh<span>carrots</span></span>
          </Link>

          <nav className={styles.nav}>
            <NavLink to="/" className={({ isActive }) => isActive ? styles.active : undefined}>Películas</NavLink>
            {isAuthenticated && (
              <NavLink to="/diario" className={({ isActive }) => isActive ? styles.active : undefined}>Mi diario</NavLink>
            )}
          </nav>

          <div className={styles.actions}>
            <Link className={styles.iconButton} to="/" title="Buscar películas" aria-label="Buscar películas">
              <Search size={19} />
            </Link>
            {isAuthenticated ? (
              <>
                <Link to="/diario" className={styles.profile} title="Ir a mi diario">
                  <UserAvatar src={user?.avatarUrl} name={user?.nombreVisible || user?.username} size={30} />
                  <span className={styles.username}>{user?.nombreVisible || user?.username || 'Mi cuenta'}</span>
                </Link>
                <button type="button" className={styles.iconButton} onClick={handleLogout} title="Cerrar sesión" aria-label="Cerrar sesión">
                  <LogOut size={18} />
                </button>
              </>
            ) : (
              <Link to="/login" className={styles.loginButton}>
                <UserRound size={17} />
                Iniciar sesión
              </Link>
            )}
          </div>
        </div>
      </header>

      <main className={styles.main}>{children}</main>

      <footer className={styles.footer}>
        <div>fresh<span>carrots</span> · tu diario de películas</div>
        <div>Proyecto EIS · UNQ</div>
      </footer>
    </div>
  )
}
