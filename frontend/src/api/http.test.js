import { isExpiredSessionError } from './http'

const error401 = (codigo, withToken = true) => ({
  config: { headers: withToken ? { Authorization: 'Bearer abc' } : {} },
  response: { status: 401, data: { codigo } },
})

describe('isExpiredSessionError', () => {
  it('detecta un token inválido o vencido enviado por el cliente', () => {
    expect(isExpiredSessionError(error401('TOKEN_INVALIDO'))).toBe(true)
  })

  it('no cierra la sesión por credenciales incorrectas en el login', () => {
    expect(isExpiredSessionError(error401('CREDENCIALES_INVALIDAS'))).toBe(false)
  })

  it('no cierra la sesión por un token de recuperación vencido', () => {
    expect(isExpiredSessionError(error401('TOKEN_RECUPERACION_INVALIDO'))).toBe(false)
  })

  it('ignora peticiones que no enviaron token', () => {
    expect(isExpiredSessionError(error401('TOKEN_INVALIDO', false))).toBe(false)
  })
})
