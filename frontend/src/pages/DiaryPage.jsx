import { useCallback, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { BookOpen, Film, RefreshCw, SlidersHorizontal, UserPen, X } from 'lucide-react'
import { reviewsApi } from '../api/reviewsApi'
import { moviesApi } from '../api/moviesApi'
import { useAuth } from '../context/AuthContext'
import { ReviewCard } from '../components/reviews/ReviewCard'
import { RatingHistogram } from '../components/stats/RatingHistogram'
import { ProfileEditDialog } from '../components/profile/ProfileEditDialog'
import { UserAvatar } from '../components/common/UserAvatar'
import { Alert } from '../components/common/Alert'
import { Button } from '../components/common/Button'
import { getErrorMessage } from '../utils/errors'
import { RATING_STEPS } from '../utils/ratings'
import { todayIsoDate } from '../utils/format'
import styles from '../styles/DiaryPage.module.css'

// Opciones de orden soportadas por GET /reviews/me (ver FiltroDiario en el backend).
export const SORT_OPTIONS = [
  { value: 'fecha:desc', label: 'Más recientes' },
  { value: 'fecha:asc', label: 'Más antiguas' },
  { value: 'calificacion:desc', label: 'Mejor puntuadas' },
  { value: 'calificacion:asc', label: 'Peor puntuadas' },
  { value: 'titulo:asc', label: 'Título (A-Z)' },
  { value: 'titulo:desc', label: 'Título (Z-A)' },
]
const DEFAULT_SORT = SORT_OPTIONS[0].value
const FILTER_KEYS = ['fechaDesde', 'fechaHasta', 'calificacionMin', 'calificacionMax']

/**
 * Traduce los query params de la URL (/diario?orden=...&fechaDesde=...) a los filtros del endpoint.
 * Guardar los filtros en la URL permite recargar o compartir la vista sin perderlos.
 */
export function filtersFromParams(params) {
  const [orden, direccion] = (params.get('orden') || DEFAULT_SORT).split(':')
  const filters = { orden, direccion }
  FILTER_KEYS.forEach((key) => { if (params.get(key)) filters[key] = params.get(key) })
  return filters
}

/** Validación del lado del cliente, con las mismas reglas que FiltroDiario. Devuelve '' si es válido. */
export function validateDiaryFilters({ fechaDesde, fechaHasta, calificacionMin, calificacionMax }) {
  if (fechaDesde && fechaHasta && fechaDesde > fechaHasta) return 'La fecha "desde" no puede ser posterior a la fecha "hasta".'
  if (calificacionMin && calificacionMax && Number(calificacionMin) > Number(calificacionMax)) {
    return 'La calificación mínima no puede superar a la máxima.'
  }
  return ''
}

export default function DiaryPage() {
  const { user } = useAuth()
  const [params, setParams] = useSearchParams()
  const [reviews, setReviews] = useState([])
  const [pageInfo, setPageInfo] = useState({ number: 0, totalPages: 0, totalElements: 0 })
  const [loading, setLoading] = useState(true)
  const [loadingMore, setLoadingMore] = useState(false)
  const [error, setError] = useState('')
  const [deletingId, setDeletingId] = useState(null)
  const [statistics, setStatistics] = useState(null)
  const [statisticsLoading, setStatisticsLoading] = useState(true)
  const [statisticsError, setStatisticsError] = useState('')
  const [editingProfile, setEditingProfile] = useState(false)

  const filters = useMemo(() => filtersFromParams(params), [params])
  const [draft, setDraft] = useState(filters)
  const [filtersOpen, setFiltersOpen] = useState(() => FILTER_KEYS.some((key) => params.get(key)))
  const [filterError, setFilterError] = useState('')
  const activeFilterCount = FILTER_KEYS.filter((key) => filters[key]).length

  useEffect(() => { setDraft(filters) }, [filters])

  // page 0 reemplaza la lista (nuevo orden o filtros); las siguientes se agregan con "Ver más".
  const loadReviews = useCallback(async (page = 0) => {
    if (page === 0) setLoading(true)
    else setLoadingMore(true)
    setError('')
    try {
      const data = await reviewsApi.mine(filters, page)
      const diaryReviews = Array.isArray(data?.content) ? data.content : []
      // Las reseñas viejas pueden no tener póster guardado: se completa con la ficha de la película.
      const moviesWithoutPoster = [...new Set(diaryReviews
        .filter((review) => !review.moviePosterUrl)
        .map((review) => review.movieId))]
      const posters = await Promise.all(moviesWithoutPoster.map(async (movieId) => {
        try {
          const movie = await moviesApi.getById(movieId)
          return [movieId, movie.posterUrl]
        } catch {
          return [movieId, null]
        }
      }))
      const posterByMovieId = new Map(posters)
      const pageReviews = diaryReviews.map((review) => ({
        ...review,
        moviePosterUrl: review.moviePosterUrl || posterByMovieId.get(review.movieId),
      }))
      // shortcut: borrar una reseña corre una posición las páginas siguientes y "Ver más" puede saltear una; recargar desde la primera si molesta.
      setReviews((current) => (page === 0 ? pageReviews : [...current, ...pageReviews.filter((r) => !current.some((c) => c.id === r.id))]))
      setPageInfo({ number: page, totalPages: data?.totalPages ?? 0, totalElements: data?.totalElements ?? pageReviews.length })
    } catch (err) {
      setError(getErrorMessage(err, 'No pudimos cargar tu diario. Intentá nuevamente.'))
    } finally {
      setLoading(false)
      setLoadingMore(false)
    }
  }, [filters])

  const username = user?.username
  const loadStatistics = useCallback(async () => {
    if (!username) return
    setStatisticsLoading(true)
    setStatisticsError('')
    try {
      setStatistics(await reviewsApi.userStatistics(username))
    } catch {
      setStatistics(null)
      setStatisticsError('No se pudieron cargar tus estadísticas.')
    } finally {
      setStatisticsLoading(false)
    }
  }, [username])

  useEffect(() => { loadReviews() }, [loadReviews])
  useEffect(() => { loadStatistics() }, [loadStatistics])

  const refresh = () => {
    loadReviews()
    loadStatistics()
  }

  const handleReviewUpdated = (id, updatedReview) => {
    setReviews((current) => current.map((review) => review.id === id ? { ...review, ...updatedReview } : review))
    loadStatistics()
  }

  const handleDelete = async (id) => {
    if (!window.confirm('¿Seguro que querés borrar esta reseña?')) return
    setDeletingId(id)
    try {
      await reviewsApi.remove(id)
      setReviews((current) => current.filter((review) => review.id !== id))
      setPageInfo((current) => ({ ...current, totalElements: Math.max(0, current.totalElements - 1) }))
      loadStatistics()
    } catch (err) {
      setError(getErrorMessage(err, 'No se pudo borrar la reseña.'))
    } finally {
      setDeletingId(null)
    }
  }

  const writeParams = (next) => {
    const search = new URLSearchParams()
    const sort = `${next.orden}:${next.direccion}`
    if (sort !== DEFAULT_SORT) search.set('orden', sort)
    FILTER_KEYS.forEach((key) => { if (next[key]) search.set(key, next[key]) })
    setParams(search, { replace: true })
  }

  const handleSortChange = (event) => {
    const [orden, direccion] = event.target.value.split(':')
    writeParams({ ...filters, orden, direccion })
  }

  const applyFilters = (event) => {
    event.preventDefault()
    const message = validateDiaryFilters(draft)
    setFilterError(message)
    if (!message) writeParams({ ...draft, orden: filters.orden, direccion: filters.direccion })
  }

  const clearFilters = () => {
    setFilterError('')
    writeParams({ orden: filters.orden, direccion: filters.direccion })
  }

  const updateDraft = (key) => (event) => setDraft((current) => ({ ...current, [key]: event.target.value }))
  const displayName = user?.nombreVisible || user?.username || 'cine'
  const today = todayIsoDate()

  return (
    <div className={styles.page}>
      <section className={styles.header}>
        <div className={styles.identity}>
          <UserAvatar src={user?.avatarUrl} name={displayName} size={64} />
          <div>
            <span className={styles.kicker}><BookOpen size={15} /> Mi espacio</span>
            <h1>El diario de {displayName}</h1>
            <p>Las películas que viste y las historias que dejaste en ellas.</p>
          </div>
        </div>
        <div className={styles.headerActions}>
          <Button variant="secondary" onClick={() => setEditingProfile(true)}><UserPen size={16} /> Editar perfil</Button>
          <Button variant="secondary" onClick={refresh} disabled={loading}><RefreshCw size={16} /> Actualizar</Button>
        </div>
      </section>

      <div className={styles.summary}>
        <div className={styles.stats}>
          <div><strong>{statistics?.totalResenas ?? '—'}</strong><span>reseñas en total</span></div>
          <div><strong>{loading ? '—' : pageInfo.totalElements}</strong><span>{activeFilterCount ? 'con estos filtros' : 'en la lista'}</span></div>
        </div>
        <div className={styles.histogram}>
          <RatingHistogram
            title="Mis valoraciones"
            loading={statisticsLoading}
            error={statisticsError}
            porCalificacion={statistics?.porCalificacion}
            total={statistics?.totalResenas ?? 0}
          />
        </div>
      </div>

      <div className={styles.toolbar}>
        <label className={styles.sort}>
          Ordenar por
          <select value={`${filters.orden}:${filters.direccion}`} onChange={handleSortChange}>
            {SORT_OPTIONS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
          </select>
        </label>
        <button type="button" className={styles.filterToggle} aria-expanded={filtersOpen} aria-controls="diary-filters" onClick={() => setFiltersOpen((open) => !open)}>
          <SlidersHorizontal size={16} /> Filtrar
          {activeFilterCount > 0 && <span className={styles.filterCount}>{activeFilterCount}</span>}
        </button>
        {activeFilterCount > 0 && (
          <button type="button" className={styles.clearFilters} onClick={clearFilters}><X size={14} /> Limpiar filtros</button>
        )}
      </div>

      {filtersOpen && (
        <form id="diary-filters" className={styles.filters} onSubmit={applyFilters}>
          <fieldset>
            <legend>Fecha de visionado</legend>
            <label>Desde<input type="date" value={draft.fechaDesde || ''} max={draft.fechaHasta || today} onChange={updateDraft('fechaDesde')} /></label>
            <label>Hasta<input type="date" value={draft.fechaHasta || ''} min={draft.fechaDesde || undefined} max={today} onChange={updateDraft('fechaHasta')} /></label>
          </fieldset>
          <fieldset>
            <legend>Calificación</legend>
            <label>Mínima
              <select value={draft.calificacionMin || ''} onChange={updateDraft('calificacionMin')}>
                <option value="">Cualquiera</option>
                {RATING_STEPS.map((step) => <option key={step} value={step}>{step} ★</option>)}
              </select>
            </label>
            <label>Máxima
              <select value={draft.calificacionMax || ''} onChange={updateDraft('calificacionMax')}>
                <option value="">Cualquiera</option>
                {RATING_STEPS.map((step) => <option key={step} value={step}>{step} ★</option>)}
              </select>
            </label>
          </fieldset>
          <div className={styles.filterActions}>
            <Button type="submit">Aplicar filtros</Button>
            {filterError && <span className={styles.filterError} role="alert">{filterError}</span>}
          </div>
        </form>
      )}

      {error && <Alert>{error}</Alert>}

      {loading ? (
        <div className={styles.list}>{Array.from({ length: 3 }).map((_, i) => <div className={styles.skeleton} key={i} />)}</div>
      ) : reviews.length ? (
        <div className={styles.list}>
          {reviews.map((review) => <ReviewCard key={review.id} review={review} onDelete={handleDelete} deleting={deletingId === review.id} onReviewUpdated={handleReviewUpdated} />)}
          {pageInfo.number + 1 < pageInfo.totalPages && (
            <div className={styles.loadMoreWrap}>
              <Button variant="secondary" onClick={() => loadReviews(pageInfo.number + 1)} disabled={loadingMore}>
                {loadingMore ? 'Cargando...' : `Ver más (${reviews.length} de ${pageInfo.totalElements})`}
              </Button>
            </div>
          )}
        </div>
      ) : !error && (
        <div className={styles.empty}>
          <div className={styles.emptyIcon}><Film size={26} /></div>
          {activeFilterCount ? (
            <>
              <h2>Ninguna reseña coincide con los filtros</h2>
              <p>Probá ampliar el rango de fechas o de calificación.</p>
            </>
          ) : (
            <>
              <h2>Tu diario está vacío</h2>
              <p>Cuando reseñes una película, va a aparecer acá.</p>
            </>
          )}
        </div>
      )}

      {editingProfile && <ProfileEditDialog onClose={() => setEditingProfile(false)} />}
    </div>
  )
}
