import { getErrorCode, getErrorMessage } from './errors'

const httpError = (status, data) => Object.assign(new Error(`Request failed with status code ${status}`), {
  response: { status, data },
})

describe('getErrorMessage', () => {
  it('usa el campo "mensaje" del ErrorDTO del backend', () => {
    const error = httpError(400, { codigo: 'PARAMETRO_INVALIDO', mensaje: 'La direccion debe ser asc o desc.' })
    expect(getErrorMessage(error)).toBe('La direccion debe ser asc o desc.')
  })

  it('acepta respuestas que son directamente un string', () => {
    expect(getErrorMessage(httpError(200, 'Listo'))).toBe('Listo')
  })

  it('usa el texto de respaldo si la respuesta HTTP no trae un mensaje útil', () => {
    expect(getErrorMessage(httpError(500, ''), 'Respaldo')).toBe('Respaldo')
  })

  it('explica el problema cuando el backend no responde', () => {
    const error = Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' })
    expect(getErrorMessage(error)).toMatch(/backend/)
  })

  it('usa el mensaje de errores que no son HTTP', () => {
    expect(getErrorMessage(new Error('Algo falló'))).toBe('Algo falló')
  })
})

describe('getErrorCode', () => {
  it('devuelve el código de negocio o null', () => {
    expect(getErrorCode(httpError(401, { codigo: 'TOKEN_INVALIDO' }))).toBe('TOKEN_INVALIDO')
    expect(getErrorCode(new Error('x'))).toBeNull()
  })
})
