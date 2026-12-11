import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'
import { authApi } from '../api/authApi'
import RegisterPage from './RegisterPage'

const usuario = { id: 1, username: 'ana', email: 'ana@test.com', nombreVisible: 'ana', avatarUrl: null }

const registrarse = async () => {
  render(
    <MemoryRouter initialEntries={['/registro']}>
      <AuthProvider>
        <Routes>
          <Route path="/registro" element={<RegisterPage />} />
          <Route path="/diario" element={<p>Mi diario</p>} />
          <Route path="/login" element={<p>Iniciar sesión</p>} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
  await userEvent.type(screen.getByPlaceholderText('bautyfilms'), 'ana')
  await userEvent.type(screen.getByPlaceholderText('vos@ejemplo.com'), 'ana@test.com')
  const [password, confirmacion] = screen.getAllByPlaceholderText('••••••••')
  await userEvent.type(password, 'secreto123')
  await userEvent.type(confirmacion, 'secreto123')
  await userEvent.click(screen.getByRole('button', { name: 'Crear cuenta' }))
}

afterEach(() => vi.restoreAllMocks())

describe('RegisterPage', () => {
  it('al crear la cuenta inicia sesión y lleva al diario', async () => {
    vi.spyOn(authApi, 'register').mockResolvedValue(usuario)
    const login = vi.spyOn(authApi, 'login').mockResolvedValue({ token: 'jwt', usuario })
    await registrarse()

    expect(await screen.findByText('Mi diario')).toBeInTheDocument()
    expect(login).toHaveBeenCalledWith({ email: 'ana@test.com', password: 'secreto123' })
  })

  it('si el login automático falla, manda a iniciar sesión', async () => {
    vi.spyOn(authApi, 'register').mockResolvedValue(usuario)
    vi.spyOn(authApi, 'login').mockRejectedValue(new Error('caído'))
    await registrarse()

    expect(await screen.findByText('Iniciar sesión')).toBeInTheDocument()
  })
})
