import { averageFromDistribution, buildRatingDistribution } from '../../utils/ratings'
import styles from '../../styles/RatingHistogram.module.css'

const numberFormat = new Intl.NumberFormat('es-AR')

/**
 * Histograma de calificaciones (0.5 a 5 estrellas) con promedio.
 * Se usa en la ficha de película (valoración de la comunidad) y en el diario (mis valoraciones).
 *
 * @param {object} props
 * @param {Record<string, number>} props.porCalificacion  mapa calificación → cantidad, tal como lo envía el backend
 * @param {number} [props.total]    total de valoraciones; si no se pasa se calcula desde la distribución
 * @param {number|null} [props.average]  promedio; si no se pasa se calcula desde la distribución
 * @param {string} props.title
 */
export function RatingHistogram({ porCalificacion, total, average, title, loading = false, error = '' }) {
  if (loading) {
    return <div className={styles.panel}><p className={styles.message}>Cargando valoraciones...</p></div>
  }
  if (error) {
    return <div className={styles.panel} role="alert"><p className={styles.message}>{error}</p></div>
  }

  const distribution = buildRatingDistribution(porCalificacion)
  const totalCount = total ?? distribution.reduce((sum, { count }) => sum + count, 0)
  const avg = average ?? averageFromDistribution(distribution)
  const maxCount = Math.max(...distribution.map(({ count }) => count), 1)

  return (
    <div className={styles.panel}>
      <div className={styles.header}>
        <span>{title}</span>
        <span>{numberFormat.format(totalCount)} {totalCount === 1 ? 'valoración' : 'valoraciones'}</span>
      </div>

      <div className={styles.body}>
        <div className={styles.histogram}>
          <div className={styles.bars} role="img" aria-label={`Distribución de ${totalCount} valoraciones`}>
            {distribution.map(({ rating, count }) => (
              <div
                key={rating}
                className={styles.bar}
                style={{ height: `${count === 0 ? 2 : Math.max(8, (count / maxCount) * 100)}%` }}
                title={`${rating} estrellas: ${count} ${count === 1 ? 'valoración' : 'valoraciones'}`}
                aria-hidden="true"
              />
            ))}
          </div>
          <div className={styles.scale} aria-hidden="true">
            <span>★</span>
            <span>★★★★★</span>
          </div>
        </div>

        <div className={styles.average}>
          <strong>{avg == null ? '—' : Number(avg).toFixed(1)}</strong>
          <span>promedio</span>
        </div>
      </div>
    </div>
  )
}
