import axios from 'axios'
import { API_URL } from '../config/env'
import { storage } from '../utils/storage'

export const http = axios.create({
  baseURL: API_URL,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use((config) => {
  const token = storage.getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

/**
 * Solo se cierra la sesión cuando el backend indica explícitamente que el token
 * es inválido o expiró (`codigo: TOKEN_INVALIDO`) y la petición efectivamente lo envió.
 *
 * Antes se cerraba la sesión ante cualquier 401, lo que también incluía el
 * "Email o contraseña incorrectos" del login (CREDENCIALES_INVALIDAS) o el token de
 * recuperación vencido; por eso esta lógica había quedado comentada.
 */
export function isExpiredSessionError(error) {
  return error?.response?.status === 401
    && error.response.data?.codigo === 'TOKEN_INVALIDO'
    && Boolean(error.config?.headers?.Authorization)
}

http.interceptors.response.use(
  (response) => response,
  (error) => {
    if (isExpiredSessionError(error)) {
      storage.clearSession()
      window.dispatchEvent(new Event('auth:expired'))
    }
    return Promise.reject(error)
  },
)
