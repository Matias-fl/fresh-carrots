/**
 * Formas de los datos que intercambia el frontend con el backend (JSDoc, sin TypeScript).
 * Reflejan los DTOs de `backend/.../controller/dto`. Si cambia un DTO, actualizar acá
 * y en el mapeo de la página que lo consume.
 */

/** UsuarioResponse — GET/PUT /auth/me, POST /auth/register.
 * @typedef {{ id: number, username: string, email: string, nombreVisible: string, avatarUrl: string|null }} Usuario
 */

/** LoginResponse — POST /auth/login.
 * @typedef {{ token: string, usuario: Usuario }} LoginResponse
 */

/** ErrorDTO — cuerpo de cualquier error controlado del backend.
 * @typedef {{ codigo: string, mensaje: string }} ErrorDTO
 */

/** PeliculaResponse — ítem de búsqueda y de tendencias.
 * @typedef {{ id: number, titulo: string, anio: number|null, posterUrl: string|null }} Pelicula
 */

/** ResultadoBusquedaResponse — GET /peliculas/buscar.
 * @typedef {{ pagina: number, totalPaginas: number, resultados: Pelicula[] }} ResultadoBusqueda
 */

/** FichaPeliculaResponse — GET /peliculas/:id.
 * @typedef {{ id: number, titulo: string, sinopsis: string, posterUrl: string|null, anio: number|null,
 *   duracionMinutos: number|null, puntaje: number|null, generos: string[], director: string|null,
 *   actores: string[], trailerUrl: string|null }} FichaPelicula
 */

/** PlataformaResponse / DisponibilidadResponse — GET /peliculas/plataformas y /peliculas/:id/disponibilidad.
 * @typedef {{ id: number, nombre: string, logoUrl: string|null }} Plataforma
 * @typedef {{ suscripcion: Plataforma[], alquiler: Plataforma[], enlace: string|null }} Disponibilidad
 */

/** EstadisticasResponse / EstadisticasUsuarioResponse. Las claves de `porCalificacion` llegan como "0.5", "1.0", …
 * @typedef {{ peliculaId: number, promedio: number|null, totalResenas: number, porCalificacion: Record<string, number> }} EstadisticasPelicula
 * @typedef {{ totalResenas: number, porCalificacion: Record<string, number> }} EstadisticasUsuario
 */

/** ResenaResponse — reseñas públicas (por película y por usuario).
 * @typedef {{ id: number, usuario: string, peliculaId: number, tituloPelicula: string, anioPelicula: number|null,
 *   posterUrl: string|null, calificacion: number, texto: string|null, spoiler: boolean, fecha: string,
 *   cantidadMeGusta: number, meGusta: boolean }} Resena
 */

/** ResenaResumenResponse — diario personal (GET /reviews/me). Ya viene con nombres "de presentación".
 * @typedef {{ id: number, movieId: number, movieTitle: string, anioPelicula: number|null, moviePosterUrl: string|null,
 *   rating: number, text: string|null, spoiler: boolean, watchedAt: string }} ResenaDiario
 */

export {}
