export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

/** Origen del backend (sin el prefijo /api). Se usa para resolver rutas relativas como los avatares. */
export const API_ORIGIN = new URL(API_URL, window.location.origin).origin
