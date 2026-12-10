import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AuthProvider } from '../../context/AuthContext'
import { authApi } from '../../api/authApi'
import { storage } from '../../utils/storage'
import { ProfileEditDialog, validateAvatarFile, MAX_AVATAR_BYTES } from './ProfileEditDialog'

const usuario = { id: 1, username: 'ana', email: 'ana@test.com', nombreVisible: 'Ana', avatarUrl: null }

const renderDialog = (onClose = vi.fn()) => {
  storage.setToken('jwt')
  storage.setUser(usuario)
  vi.spyOn(authApi, 'me').mockResolvedValue(usuario)
  render(<AuthProvider><ProfileEditDialog onClose={onClose} /></AuthProvider>)
  return onClose
}

const fakeFile = (type, size = 10) => new File([new Uint8Array(size)], 'avatar', { type })

afterEach(() => vi.restoreAllMocks())

describe('validateAvatarFile', () => {
  it('acepta JPG y PNG de hasta 2 MB', () => {
    expect(validateAvatarFile(fakeFile('image/png'))).toBe('')
    expect(validateAvatarFile(fakeFile('image/jpeg'))).toBe('')
  })

  it('rechaza otros formatos y archivos grandes', () => {
    expect(validateAvatarFile(fakeFile('image/gif'))).toMatch(/JPG o PNG/)
    expect(validateAvatarFile(fakeFile('image/png', MAX_AVATAR_BYTES + 1))).toMatch(/2 MB/)
  })
})

describe('ProfileEditDialog', () => {
  it('guarda el nombre visible y actualiza la sesión', async () => {
    const updated = { ...usuario, nombreVisible: 'Ana Cinéfila' }
    const update = vi.spyOn(authApi, 'updateProfile').mockResolvedValue(updated)
    const onClose = renderDialog()

    const input = screen.getByLabelText('Nombre visible')
    await userEvent.clear(input)
    await userEvent.type(input, '  Ana Cinéfila ')
    await userEvent.click(screen.getByRole('button', { name: /Guardar perfil/ }))

    expect(update).toHaveBeenCalledWith({ nombreVisible: 'Ana Cinéfila', avatarUrl: null })
    expect(onClose).toHaveBeenCalled()
    expect(storage.getUser().nombreVisible).toBe('Ana Cinéfila')
  })

  it('sube la imagen elegida antes de guardar el perfil', async () => {
    URL.createObjectURL = vi.fn(() => 'blob:preview')
    URL.revokeObjectURL = vi.fn()
    vi.spyOn(authApi, 'uploadAvatar').mockResolvedValue({ avatarUrl: '/api/avatars/x.png' })
    const update = vi.spyOn(authApi, 'updateProfile').mockResolvedValue({ ...usuario, avatarUrl: '/api/avatars/x.png' })
    renderDialog()

    await userEvent.upload(document.querySelector('input[type="file"]'), fakeFile('image/png'))
    expect(screen.getByAltText('Vista previa del avatar')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /Guardar perfil/ }))

    expect(authApi.uploadAvatar).toHaveBeenCalled()
    expect(update).toHaveBeenCalledWith({ nombreVisible: 'Ana', avatarUrl: '/api/avatars/x.png' })
  })

  it('no permite un nombre visible vacío', async () => {
    const update = vi.spyOn(authApi, 'updateProfile')
    renderDialog()
    await userEvent.clear(screen.getByLabelText('Nombre visible'))
    await userEvent.click(screen.getByRole('button', { name: /Guardar perfil/ }))
    expect(await screen.findByText('Ingresá un nombre visible.')).toBeInTheDocument()
    expect(update).not.toHaveBeenCalled()
  })
})
