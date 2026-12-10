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
   */
  async mine(filters = {}) {
    const params = Object.fromEntries(
      Object.entries(filters).filter(([, value]) => value !== undefined && value !== null && value !== ''),
    )
    const { data } = await http.get('/reviews/me', { params })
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

  async byMovie(movieId) {
    const { data } = await http.get(`/reviews/pelicula/${movieId}`)
    return data
  },

  async byUser(username, page = 0) {
    const { data } = await http.get(`/reviews/usuario/${encodeURIComponent(username)}`, {
      params: { page, size: 10 },
    })
    return data
  },
}
