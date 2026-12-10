/** Pasos válidos de calificación: 0.5, 1, 1.5 … 5 (medias estrellas). */
export const RATING_STEPS = Array.from({ length: 10 }, (_, index) => (index + 1) * 0.5)

/**
 * Normaliza el mapa `porCalificacion` que envía el backend (`Map<Double, Integer>`).
 * Jackson serializa las claves como "0.5", "1.0", etc.; se aceptan también "1", "2"…
 */
export function buildRatingDistribution(porCalificacion = {}) {
  return RATING_STEPS.map((rating) => ({
    rating,
    count: Number(porCalificacion?.[rating.toFixed(1)] ?? porCalificacion?.[String(rating)] ?? 0) || 0,
  }))
}

/** Promedio ponderado de una distribución. Devuelve null si no hay valoraciones. */
export function averageFromDistribution(distribution) {
  const total = distribution.reduce((sum, { count }) => sum + count, 0)
  if (!total) return null
  return distribution.reduce((sum, { rating, count }) => sum + rating * count, 0) / total
}
