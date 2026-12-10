import { http } from './http'

export const moviesApi = {
  async search(query = '', page = 1, filters = {}) {
    const params = { query: query.trim(), page }
    if (filters.anio) params.anio = Number(filters.anio)
    if (filters.generos?.length) params.generos = filters.generos
    if (filters.plataformas?.length) params.plataformas = filters.plataformas
    const { data } = await http.get('/peliculas/buscar', {
      params,
      paramsSerializer: {
        serialize: (values) => {
          const search = new URLSearchParams()
          Object.entries(values).forEach(([key, value]) => {
            if (Array.isArray(value)) value.forEach((item) => search.append(key, item))
            else if (value !== undefined && value !== null && value !== '') search.append(key, value)
          })
          return search.toString()
        },
      },
    })
    return data
  },
  async genres() {
    const { data } = await http.get('/peliculas/generos')
    return data
  },
  async platforms() {
    const { data } = await http.get('/peliculas/plataformas')
    return data
  },
  getById: (id) => http.get(`/peliculas/${id}`).then((res) => res.data),
  availability: (id) => http.get(`/peliculas/${id}/disponibilidad`).then((res) => res.data),
  statistics: (id) => http.get(`/peliculas/${id}/estadisticas`).then((res) => res.data),
  trending: () => http.get('/peliculas/trending').then((res) => res.data),
}