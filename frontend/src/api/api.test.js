import { http } from './http'
import { moviesApi } from './moviesApi'
import { reviewsApi } from './reviewsApi'

afterEach(() => vi.restoreAllMocks())

describe('moviesApi.search', () => {
  it('envía los filtros múltiples como parámetros repetidos (generos=18&generos=35)', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: { resultados: [] } })
    await moviesApi.search('  matrix ', 2, { anio: '1999', generos: ['18', '35'], plataformas: [] })

    const [url, config] = get.mock.calls[0]
    expect(url).toBe('/peliculas/buscar')
    expect(config.paramsSerializer.serialize(config.params)).toBe('query=matrix&page=2&anio=1999&generos=18&generos=35')
  })
})

describe('reviewsApi.mine', () => {
  it('omite los filtros vacíos', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: [] })
    await reviewsApi.mine({ orden: 'calificacion', direccion: 'desc', fechaDesde: '', calificacionMin: undefined })
    expect(get).toHaveBeenCalledWith('/reviews/me', { params: { orden: 'calificacion', direccion: 'desc', page: 0, size: 20 } })
  })
})

describe('reviewsApi.userStatistics', () => {
  it('codifica el nombre de usuario en la URL', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: {} })
    await reviewsApi.userStatistics('ana maria')
    expect(get).toHaveBeenCalledWith('/reviews/usuario/ana%20maria/estadisticas')
  })
})
