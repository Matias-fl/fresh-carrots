import { lazy, Suspense, useEffect } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import { AppShell } from './components/layout/AppShell'
import { ProtectedRoute, PublicOnlyRoute } from './components/routing/ProtectedRoute'
import routeStyles from './styles/RouteLoading.module.css'

// Cada página se descarga recién al visitarla.
const HomePage = lazy(() => import('./pages/HomePage'))
const LoginPage = lazy(() => import('./pages/LoginPage'))
const RegisterPage = lazy(() => import('./pages/RegisterPage'))
const DiaryPage = lazy(() => import('./pages/DiaryPage'))
const MovieDetailPage = lazy(() => import('./pages/MovieDetailPage'))
const UserProfilePage = lazy(() => import('./pages/UserProfilePage'))
const ForgotPasswordPage = lazy(() => import('./pages/ForgotPasswordPage'))
const ResetPasswordPage = lazy(() => import('./pages/ResetPasswordPage'))

function ScrollToTop() {
  const { pathname } = useLocation()

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  return null
}

export default function App() {
  return (
    <BrowserRouter>
      <ScrollToTop />
      <AuthProvider>
        <AppShell>
          <Suspense fallback={<div className={routeStyles.loading} role="status">Cargando…</div>}>
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route element={<PublicOnlyRoute />}>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/registro" element={<RegisterPage />} />
                <Route path="/recuperar-contrasenia" element={<ForgotPasswordPage />} />
              </Route>
              {/* El enlace del email tiene que funcionar aunque haya una sesión abierta en este navegador. */}
              <Route path="/reset-password" element={<ResetPasswordPage />} />
              <Route element={<ProtectedRoute />}>
                <Route path="/diario" element={<DiaryPage />} />
              </Route>
              <Route path="/peliculas/:id" element={<MovieDetailPage />} />
              <Route path="/perfil/:username" element={<UserProfilePage />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </Suspense>
        </AppShell>
      </AuthProvider>
    </BrowserRouter>
  )
}
