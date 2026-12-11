import { http } from './http'

export const reviewsApi = {
  async like(id, liked) {
    const { data } = await http.put(`/reviews/${id}/me-gusta`, liked)
    return data
  },

  /**
   * GET /reviews/me — diario del usuario autenticado.
   * Filtros opcionales (todos los vacíos se omiten):
   * `orden` (fecha | calificacion | titulo), `direccion` (asc | desc),
   * `fechaDesde`/`fechaHasta` (yyyy-MM-dd) y `calificacionMin`/`calificacionMax` (0.5 a 5).
   * Devuelve una página `{ content, number, size, totalElements, totalPages }` de 20 reseñas.
   */
  async mine(filters = {}, page = 0) {
    const params = Object.fromEntries(
      Object.entries(filters).filter(([, value]) => value !== undefined && value !== null && value !== ''),
    )
    const { data } = await http.get('/reviews/me', { params: { ...params, page, size: 20 } })
    return data
  },

  /** GET /reviews/usuario/:username/estadisticas — `{ totalResenas, porCalificacion }`. */
  async userStatistics(username) {
    const { data } = await http.get(`/reviews/usuario/${encodeURIComponent(username)}/estadisticas`)
    return data
  },

  async create(payload) {
    const { data } = await http.post('/reviews', payload)
    return data
  },

  async update(id, payload) {
    const { data } = await http.put(`/reviews/${id}`, payload)
    return data
  },

  async remove(id) {
    await http.delete(`/reviews/${id}`)
  },

  /** GET /reviews/pelicula/:id — página `{ content, number, size, totalElements, totalPages }` de 10 reseñas. */
  async byMovie(movieId, page = 0) {
    const { data } = await http.get(`/reviews/pelicula/${movieId}`, { params: { page, size: 10 } })
    return data
  },

  async byUser(username, page = 0) {
    const { data } = await http.get(`/reviews/usuario/${encodeURIComponent(username)}`, {
      params: { page, size: 10 },
    })
    return data
  },
}
