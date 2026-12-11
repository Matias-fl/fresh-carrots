import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import { authApi } from '../api/authApi'
import { storage } from '../utils/storage'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => storage.getUser())
  const [token, setToken] = useState(() => storage.getToken())
  const [loading, setLoading] = useState(Boolean(token))

  useEffect(() => {
    if (!token) {
      setLoading(false)
      return
    }

    authApi.me()
      .then((currentUser) => {
        setUser(currentUser)
        storage.setUser(currentUser)
      })
      .catch((error) => {
        // Un error de red o un 5xx (por ejemplo, el backend despertando) no invalida la sesión
        if (error?.response?.status !== 401) return
        storage.clearSession()
        setUser(null)
        setToken(null)
      })
      .finally(() => setLoading(false))
  }, [token])

  useEffect(() => {
    const handleExpired = () => {
      setUser(null)
      setToken(null)
    }
    window.addEventListener('auth:expired', handleExpired)
    return () => window.removeEventListener('auth:expired', handleExpired)
  }, [])

  const login = async (credentials) => {
    const response = await authApi.login(credentials)
    const nextToken = response.token || response.accessToken
    const nextUser = response.user || response.usuario

    if (!nextToken) throw new Error('El backend no devolvió un token de sesión.')

    storage.setToken(nextToken)
    setToken(nextToken)

    if (nextUser) {
      storage.setUser(nextUser)
      setUser(nextUser)
    }
    return response
  }

  const register = async (payload) => {
    const response = await authApi.register(payload)
    return response
  }

  /** Guarda nombre visible / avatar en el backend y actualiza el usuario en memoria y en storage. */
  const updateProfile = async (payload) => {
    const updatedUser = await authApi.updateProfile(payload)
    storage.setUser(updatedUser)
    setUser(updatedUser)
    return updatedUser
  }

  const logout = async () => {
    try {
      await authApi.logout()
    } finally {
      storage.clearSession()
      setUser(null)
      setToken(null)
    }
  }

  const value = useMemo(() => ({
    user,
    token,
    loading,
    isAuthenticated: Boolean(token),
    login,
    register,
    updateProfile,
    logout,
  }), [user, token, loading])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth debe utilizarse dentro de AuthProvider')
  return context
}
