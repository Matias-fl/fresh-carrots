import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '../../context/AuthContext'
import { authApi } from '../../api/authApi'
import { storage } from '../../utils/storage'
import { ProtectedRoute, PublicOnlyRoute } from './ProtectedRoute'

const renderAt = (path) => render(
  <MemoryRouter initialEntries={[path]}>
    <AuthProvider>
      <Routes>
        <Route element={<PublicOnlyRoute />}><Route path="/login" element={<p>Pantalla de login</p>} /></Route>
        <Route element={<ProtectedRoute />}><Route path="/diario" element={<p>Mi diario</p>} /></Route>
      </Routes>
    </AuthProvider>
  </MemoryRouter>,
)

afterEach(() => vi.restoreAllMocks())

describe('rutas protegidas', () => {
  it('redirige al login si no hay sesión', async () => {
    renderAt('/diario')
    expect(await screen.findByText('Pantalla de login')).toBeInTheDocument()
  })

  it('muestra la ruta privada si el token es válido', async () => {
    storage.setToken('token-valido')
    vi.spyOn(authApi, 'me').mockResolvedValue({ id: 1, username: 'ana' })
    renderAt('/diario')
    expect(await screen.findByText('Mi diario')).toBeInTheDocument()
  })

  it('descarta un token que el backend rechaza y vuelve al login', async () => {
    storage.setToken('token-vencido')
    vi.spyOn(authApi, 'me').mockRejectedValue({ response: { status: 401 } })
    renderAt('/diario')
    expect(await screen.findByText('Pantalla de login')).toBeInTheDocument()
    expect(storage.getToken()).toBeNull()
  })

  it('conserva la sesión si /auth/me falla por un error de red', async () => {
    storage.setToken('token-valido')
    storage.setUser({ id: 1, username: 'ana' })
    vi.spyOn(authApi, 'me').mockRejectedValue(new Error('Network Error'))
    renderAt('/diario')
    expect(await screen.findByText('Mi diario')).toBeInTheDocument()
    expect(storage.getToken()).toBe('token-valido')
    storage.clearSession()
  })

  it('un usuario logueado no ve el login', async () => {
    storage.setToken('token-valido')
    vi.spyOn(authApi, 'me').mockResolvedValue({ id: 1, username: 'ana' })
    renderAt('/login')
    expect(await screen.findByText('Mi diario')).toBeInTheDocument()
  })
})
