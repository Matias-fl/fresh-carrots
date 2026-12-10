import { http } from './http'

export const authApi = {
  async login(payload) {
    const { data } = await http.post('/auth/login', payload)
    return data
  },

  async register(payload) {
    const { data } = await http.post('/auth/register', payload)
    return data
  },

  async me() {
    const { data } = await http.get('/auth/me')
    return data
  },

  /** PUT /auth/me — `{ nombreVisible, avatarUrl }`. Devuelve el UsuarioResponse actualizado. */
  async updateProfile(payload) {
    const { data } = await http.put('/auth/me', payload)
    return data
  },

  /**
   * POST /auth/me/avatar (multipart, campo `archivo`). Devuelve `{ avatarUrl }`.
   * La imagen queda guardada pero NO asociada al usuario hasta llamar a `updateProfile`.
   */
  async uploadAvatar(file) {
    const form = new FormData()
    form.append('archivo', file)
    // La instancia usa application/json por defecto; con ese header Axios serializaría el
    // FormData como JSON. En el navegador Axios completa el boundary del multipart.
    const { data } = await http.post('/auth/me/avatar', form, { headers: { 'Content-Type': 'multipart/form-data' } })
    return data
  },

  async forgotPassword(email) {
    const { data } = await http.post('/auth/forgot-password', { email })
    return data
  },

  async resetPassword(payload) {
    const { data } = await http.post('/auth/reset-password', payload)
    return data
  },

  async logout() {
    // El backend usa JWT sin estado: no hay endpoint de logout, alcanza con descartar el token.
    return null
  },
}
