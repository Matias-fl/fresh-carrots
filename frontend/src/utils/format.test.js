import { formatDate, getInitials, resolveAssetUrl, todayIsoDate } from './format'

describe('formatDate', () => {
  it('formatea un LocalDate (yyyy-MM-dd) sin correrse de día por la zona horaria', () => {
    expect(formatDate('2024-03-01')).toMatch(/^01/)
    expect(formatDate('2024-03-01')).toMatch(/2024/)
  })

  it('muestra "Sin fecha" si no hay valor y devuelve el texto si no es una fecha', () => {
    expect(formatDate(null)).toBe('Sin fecha')
    expect(formatDate('cualquier cosa')).toBe('cualquier cosa')
  })
})

describe('getInitials', () => {
  it('toma hasta dos iniciales', () => {
    expect(getInitials('ana maría lópez')).toBe('AM')
    expect(getInitials('')).toBe('FC')
  })
})

describe('resolveAssetUrl', () => {
  const origin = 'http://localhost:8080'

  it('antepone el origen del backend a las rutas relativas', () => {
    expect(resolveAssetUrl('/api/avatars/a.png', origin)).toBe('http://localhost:8080/api/avatars/a.png')
  })

  it('deja intactas las URLs absolutas y devuelve null si no hay ruta', () => {
    expect(resolveAssetUrl('https://cdn.test/a.png', origin)).toBe('https://cdn.test/a.png')
    expect(resolveAssetUrl('', origin)).toBeNull()
  })
})

describe('todayIsoDate', () => {
  it('devuelve la fecha local en formato yyyy-MM-dd', () => {
    expect(todayIsoDate(new Date(2025, 0, 9, 23, 30))).toBe('2025-01-09')
  })
})
