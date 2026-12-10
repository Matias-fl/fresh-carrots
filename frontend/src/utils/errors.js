/**
 * Devuelve un mensaje legible a partir de un error de Axios (o cualquier Error).
 *
 * El backend responde los errores con `ErrorDTO { codigo, mensaje }`
 * (ver GlobalExceptionHandler). Algunos endpoints devuelven directamente un string.
 * También se aceptan `message`/`error` por compatibilidad con respuestas por defecto de Spring.
 */
export function getErrorMessage(error, fallback = 'Ocurrió un error. Intentá nuevamente.') {
  const data = error?.response?.data
  if (typeof data === 'string' && data.trim()) return data
  if (data?.mensaje) return data.mensaje
  if (data?.message) return data.message
  if (typeof data?.error === 'string') return data.error
  // Si hubo respuesta HTTP pero sin cuerpo útil, el mensaje de Axios ("Request failed with
  // status code 500") no le sirve al usuario: preferimos el texto de respaldo.
  if (error?.response) return fallback
  if (error?.code === 'ERR_NETWORK') return 'No pudimos conectarnos con el servidor. Verificá que el backend esté corriendo.'
  return error?.message || fallback
}

/** Código de error de negocio enviado por el backend (`ErrorDTO.codigo`), si existe. */
export function getErrorCode(error) {
  return error?.response?.data?.codigo ?? null
}
