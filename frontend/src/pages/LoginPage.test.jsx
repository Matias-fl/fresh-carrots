import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'
import { authApi } from '../api/authApi'
import { storage } from '../utils/storage'
import LoginPage from './LoginPage'

const renderLogin = () => render(
  <MemoryRouter initialEntries={['/login']}>
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/diario" element={<p>Mi diario</p>} />
      </Routes>
    </AuthProvider>
  </MemoryRouter>,
)

const fillAndSubmit = async (email, password) => {
  await userEvent.type(screen.getByPlaceholderText('vos@ejemplo.com'), email)
  await userEvent.type(screen.getByPlaceholderText('••••••••'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }))
}

afterEach(() => vi.restoreAllMocks())

describe('LoginPage', () => {
  it('valida el formulario antes de llamar al backend', async () => {
    const login = vi.spyOn(authApi, 'login')
    renderLogin()
    await fillAndSubmit('no-es-un-email', '123')
    expect(await screen.findByText('Ingresá un email válido.')).toBeInTheDocument()
    expect(screen.getByText('La contraseña debe tener al menos 6 caracteres.')).toBeInTheDocument()
    expect(login).not.toHaveBeenCalled()
  })

  it('informa credenciales incorrectas', async () => {
    vi.spyOn(authApi, 'login').mockRejectedValue({ response: { status: 401, data: { codigo: 'CREDENCIALES_INVALIDAS' } } })
    renderLogin()
    await fillAndSubmit('ana@test.com', 'secreta123')
    expect(await screen.findByText('Email o contraseña incorrectos.')).toBeInTheDocument()
  })

  it('guarda el token y navega al diario', async () => {
    const usuario = { id: 1, username: 'ana', email: 'ana@test.com' }
    vi.spyOn(authApi, 'login').mockResolvedValue({ token: 'jwt', usuario })
    vi.spyOn(authApi, 'me').mockResolvedValue(usuario)
    renderLogin()
    await fillAndSubmit('ana@test.com', 'secreta123')
    expect(await screen.findByText('Mi diario')).toBeInTheDocument()
    expect(storage.getToken()).toBe('jwt')
    expect(storage.getUser()).toEqual(usuario)
  })
})
