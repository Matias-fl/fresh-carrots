import { useCallback, useEffect, useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { ArrowLeft, Clock, Star, Pencil, Play, X, Film } from 'lucide-react'
import { moviesApi } from '../api/moviesApi'
import { reviewsApi } from '../api/reviewsApi'
import { MoviePoster } from '../components/movies/MoviePoster'
import { StarRating } from '../components/movies/StarRating'
import { ReviewEditDialog } from '../components/reviews/ReviewEditDialog'
import { ReviewLikeButton } from '../components/reviews/ReviewLikeButton'
import { Alert } from '../components/common/Alert'
import { Button } from '../components/common/Button'
import { RatingHistogram } from '../components/stats/RatingHistogram'
import { getErrorMessage } from '../utils/errors'
import { todayIsoDate } from '../utils/format'
import { useAuth } from '../context/AuthContext'
import styles from '../styles/MovieDetailPage.module.css'
import editStyles from '../styles/ReviewCard.module.css'

const formatReviewDate = (date) => {
  if (!date) return ''
  const [year, month, day] = String(date).slice(0, 10).split('-').map(Number)
  if (!year || !month || !day) return String(date)
  return new Intl.DateTimeFormat('es-AR', { day: '2-digit', month: 'short', year: 'numeric' })
    .format(new Date(year, month - 1, day))
}

const mapReview = (review) => ({
  id: review.id,
  meGusta: review.meGusta,
  cantidadMeGusta: review.cantidadMeGusta,
  usuario: review.usuario || review.usuarioId || 'Usuario',
  nombreVisible: review.nombreVisible?.trim() || review.usuario || 'Usuario',
  peliculaId: review.peliculaId,
  movieTitle: review.tituloPelicula || '',
  estrellas: review.calificacion ?? review.rating ?? 0,
  texto: review.texto || review.text || '',
  spoiler: Boolean(review.spoiler),
  fecha: formatReviewDate(review.fecha || review.fechaResena),
})

const preferredProviders = [
  ['netflix'], ['amazon prime video', 'prime video'], ['disney plus', 'disney+'],
  ['max', 'hbo max'], ['apple tv'], ['paramount+'], ['mubi'],
]

const shortProviderName = (name) => {
  const normalized = name.toLowerCase()
  if (normalized.includes('apple tv')) return 'Apple TV'
  if (normalized.includes('prime video') || normalized === 'amazon') return 'Amazon'
  if (normalized.includes('disney')) return 'Disney+'
  if (normalized.includes('hbo') || normalized === 'max') return 'Max'
  if (normalized.includes('paramount')) return 'Paramount+'
  return name
}

export default function MovieDetailPage() {
  const { id } = useParams()
  const { isAuthenticated, user } = useAuth()

  const [movie, setMovie] = useState(null)
  const [availability, setAvailability] = useState({ suscripcion: [], alquiler: [], enlace: null })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [trailerOpen, setTrailerOpen] = useState(false)

  const [userRating, setUserRating] = useState(0)
  const [comment, setComment] = useState('')
  const [spoiler, setSpoiler] = useState(false)
  const [watchedAt, setWatchedAt] = useState(() => todayIsoDate())
  const [reviewFormError, setReviewFormError] = useState('')
  const [visibleSpoilers, setVisibleSpoilers] = useState(() => new Set())
  const [reviews, setReviews] = useState([])
  const [reviewsLoading, setReviewsLoading] = useState(true)
  const [reviewsError, setReviewsError] = useState('')
  const [reviewsPage, setReviewsPage] = useState({ number: 0, totalPages: 0 })
  const [loadingMoreReviews, setLoadingMoreReviews] = useState(false)
  const [submittingReview, setSubmittingReview] = useState(false)
  const [editingReview, setEditingReview] = useState(null)
  const [savingEdit, setSavingEdit] = useState(false)
  const [editError, setEditError] = useState('')

  const [statistics, setStatistics] = useState(null)
  const [statisticsLoading, setStatisticsLoading] = useState(true)
  const [statisticsError, setStatisticsError] = useState('')

  useEffect(() => {
    setLoading(true)
    setError('')
    setAvailability(null)
    setTrailerOpen(false)
    setReviews([])
    setReviewsError('')
    setReviewsLoading(true)

    let cancelled = false
    const getDetail = moviesApi.getById ? moviesApi.getById(id) : moviesApi.get(id)
   
    getDetail
      .then(async (data) => {
        if (cancelled) return
        setMovie(data)
        moviesApi.availability(id)
            .then((result) => { if (!cancelled) setAvailability(result) })
            .catch(() => {})
        try {
          const movieReviews = await reviewsApi.byMovie(id)
          if (!cancelled) {
            setReviews((movieReviews?.content ?? []).map(mapReview))
            setReviewsPage({ number: 0, totalPages: movieReviews?.totalPages ?? 0 })
          }
        } catch (reviewError) {
          console.error('No se pudieron cargar las reseñas de la película:', reviewError)
          if (!cancelled) {
            setReviews([])
            setReviewsError('No se pudieron cargar las reseñas. Comprobá tu conexión e intentá nuevamente.')
          }
        } finally {
          if (!cancelled) setReviewsLoading(false)
        }
      })
      .catch((err) => {
        console.error(err)
        if (!cancelled) setError('No se pudo cargar la información de la película.')
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false)
          setReviewsLoading(false)
        }
      })

    return () => { cancelled = true }
  }, [id, isAuthenticated, user?.username, user?.usuario])

  const loadMoreReviews = async () => {
    setLoadingMoreReviews(true)
    try {
      const next = reviewsPage.number + 1
      const data = await reviewsApi.byMovie(id, next)
      // Una reseña recién publicada ya está arriba y puede reaparecer en la página siguiente.
      setReviews((current) => [...current, ...(data?.content ?? []).map(mapReview).filter((r) => !current.some((c) => c.id === r.id))])
      setReviewsPage({ number: next, totalPages: data?.totalPages ?? 0 })
    } catch (err) {
      setReviewsError(getErrorMessage(err, 'No se pudieron cargar más reseñas.'))
    } finally {
      setLoadingMoreReviews(false)
    }
  }

  const loadStatistics = useCallback(async (movieId, isCurrent = () => true) => {
    if (isCurrent()) {
      setStatisticsLoading(true)
      setStatisticsError('')
    }

    try {
      const data = await moviesApi.statistics(movieId)
      if (isCurrent()) setStatistics(data)
    } catch (error) {
      console.error('No se pudieron cargar las estadísticas de la película:', error)
      if (isCurrent()) {
        setStatistics(null)
        setStatisticsError('No se pudieron cargar las estadísticas.')
      }
    } finally {
      if (isCurrent()) setStatisticsLoading(false)
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    setStatistics(null)

    loadStatistics(id, () => !cancelled)

    return () => {
      cancelled = true
    }
  }, [id, loadStatistics])

  useEffect(() => {
    if (!trailerOpen) return
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') setTrailerOpen(false)
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [trailerOpen])

  const handleReviewSubmit = async (e) => {
    e.preventDefault()
    if (!isAuthenticated || !movie) return
    setReviewFormError('')
    if (userRating === 0) {
      setReviewFormError('Seleccioná una calificación con estrellas.')
      return
    }
    if (!comment.trim()) {
      setReviewFormError('Escribí tu opinión antes de publicar.')
      return
    }
    if (watchedAt && watchedAt > todayIsoDate()) {
      setReviewFormError('La fecha de visionado no puede ser futura.')
      return
    }

    setSubmittingReview(true)
    try {
      const peliculaId = Number(id)
      if (!Number.isSafeInteger(peliculaId) || peliculaId <= 0) {
        throw new Error('El identificador de la película no es válido.')
      }
      const payload = {
        peliculaId,
        calificacion: userRating,
        texto: comment.trim(),
        spoiler,
        fecha: watchedAt || null,
      }

      const savedReview = await reviewsApi.create(payload)
      const newReview = mapReview(savedReview)
      setReviews((currentReviews) => [newReview, ...currentReviews])
      setComment('')
      setUserRating(0)
      setSpoiler(false)
      setWatchedAt(todayIsoDate())
      await loadStatistics(id)
    } catch (err) {
      console.error('Error al guardar la reseña en el servidor:', err)
      setReviewFormError(getErrorMessage(err, 'No se pudo publicar la reseña. Verificá tu conexión o sesión.'))
    } finally {
      setSubmittingReview(false)
    }
  }

  const isOwnReview = (review) => {
    const currentUsername = user?.username || user?.usuario || user?.nombreUsuario
    return Boolean(isAuthenticated && currentUsername && review.usuario === currentUsername)
  }

  const handleEditSave = async (payload) => {
    if (!editingReview) return
    setSavingEdit(true)
    setEditError('')
    try {
      const saved = await reviewsApi.update(editingReview.id, {
        calificacion: payload.calificacion,
        texto: payload.texto,
        spoiler: payload.spoiler,
      })
      setReviews((current) => current.map((review) => review.id === editingReview.id
        ? { ...review, estrellas: saved.calificacion ?? saved.rating ?? payload.calificacion, texto: saved.texto ?? saved.text ?? payload.texto, spoiler: saved.spoiler ?? payload.spoiler }
        : review))
      setEditingReview(null)
      await loadStatistics(id)
    } catch (error) {
      setEditError(getErrorMessage(error, 'No se pudo guardar la reseña. Intentá nuevamente.'))
    } finally { setSavingEdit(false) }
  }

  if (loading) return <div className={styles.container}>Cargando detalle...</div>
  if (error) return <div className={styles.container}><Alert>{error}</Alert></div>
  if (!movie) return null

  const currentYear = new Date().getFullYear()

  // Ignoramos plataformas basura/desconocidas como "Cosmo GO" si la película es un estreno actual
  const excludedProviders = ['cosmo go']

  const availablePlatforms = [...(availability?.suscripcion || []), ...(availability?.alquiler || [])]
    .filter((platform, index, all) => all.findIndex((item) => item.id === platform.id) === index)
    .filter((platform) => !excludedProviders.includes(platform.nombre.toLowerCase().trim()))
    .sort((a, b) => {
      const priority = (name) => {
        const normalized = name.toLowerCase()
        const index = preferredProviders.findIndex((aliases) => aliases.some((provider) => normalized.includes(provider)))
        return index < 0 ? preferredProviders.length : index
      }
      return priority(a.nombre) - priority(b.nombre)
    })

  const streamingPlatforms = availablePlatforms.length > 4 ? availablePlatforms.slice(0, 3) : availablePlatforms
  // Solo estrenos del año sin suscripción; sin datos de disponibilidad (cargando o error) no se muestra
  const isInTheaters = availability != null && Number(movie.anio) >= currentYear && !(availability.suscripcion?.length > 0)

  return (
    <div className={styles.container}>
      <Link to="/" className={styles.backLink}>
        <ArrowLeft size={18} /> Volver al catálogo
      </Link>

      <div className={styles.header}>
        <div className={styles.posterColumn}>
          <div className={styles.posterWrap}>
            <MoviePoster src={movie.posterUrl} title={movie.titulo} />
          </div>

          {movie.trailerUrl ? (
            <button
              type="button"
              className={styles.trailerBtn}
              onClick={() => setTrailerOpen(true)}
            >
              <Play size={16} fill="currentColor" /> Ver tráiler
            </button>
          ) : (
            <button type="button" className={styles.trailerBtn} disabled>
              Tráiler no disponible
            </button>
          )}
        </div>

        <div className={styles.info}>
          <h1>
            {movie.titulo} <span className={styles.year}>({movie.anio})</span>
          </h1>

          <div className={styles.meta}>
            {movie.duracionMinutos > 0 && (
              <span><Clock size={15} /> {movie.duracionMinutos} min</span>
            )}
            {movie.puntaje > 0 && (
              <span className={styles.badge}>
                <Star size={14} fill="#00e676" style={{ marginRight: '4px' }} />
                {Number(movie.puntaje).toFixed(1)} TMDB
              </span>
            )}
            {(streamingPlatforms.length > 0 || isInTheaters) && (
              <span className={styles.providers}>
                {isInTheaters && (
                  <span className={`${styles.badge} ${styles.provider}`} title="Disponible en salas de cine">
                    <Film size={14} />
                    En cines
                  </span>
                )}
                {streamingPlatforms.map((platform) => (
                  <span className={`${styles.badge} ${styles.provider}`} key={platform.id} title={platform.nombre}>
                    {platform.logoUrl && <img src={platform.logoUrl.startsWith('/') ? `https://image.tmdb.org/t/p/w92${platform.logoUrl}` : platform.logoUrl} alt="" />}
                    {shortProviderName(platform.nombre)}
                  </span>
                ))}
              </span>
            )}
          </div>

          {movie.generos && movie.generos.length > 0 && (
            <div className={styles.genres}>
              {movie.generos.map((g, index) => (
                <span key={index} className={styles.genreChip}>{g}</span>
              ))}
            </div>
          )}

          <p className={styles.synopsis}>{movie.sinopsis}</p>

          <div className={styles.detailSummary}>
            {(movie.director || movie.actores?.length > 0) && (
              <div className={styles.credits}>
                {movie.director && (
                  <div className={styles.creditItem}>
                    <span>Director</span>
                    <p>{movie.director}</p>
                  </div>
                )}
                {movie.actores && movie.actores.length > 0 && (
                  <div className={styles.creditItem}>
                    <span>Elenco</span>
                    <p>{movie.actores.join(', ')}</p>
                  </div>
                )}
              </div>
            )}

            <RatingHistogram
              title="Valoración de la comunidad"
              loading={statisticsLoading}
              error={statisticsError}
              porCalificacion={statistics?.porCalificacion}
              total={statistics?.totalResenas ?? 0}
              average={statistics?.promedio ?? null}
            />
          </div>
        </div>
      </div>

      <section className={styles.reviewsSection}>
        <h2>Reseñas de la comunidad</h2>

        {isAuthenticated ? (
          <form className={styles.formCard} onSubmit={handleReviewSubmit}>
            <h3>Calificar esta película</h3>

            <div className={styles.ratingPicker}>
              <span>Tu puntuación:</span>
              <StarRating rating={userRating} onRate={setUserRating} />
            </div>

            <textarea
              className={styles.textarea}
              placeholder={`¿Qué te pareció esta película? Deja tu opinión...`}
              value={comment}
              maxLength={5000}
              onChange={(e) => setComment(e.target.value)}
            />

            <div className={styles.formOptions}>
              <label className={styles.watchedAt}>
                Fecha de visionado
                <input type="date" value={watchedAt} max={todayIsoDate()} onChange={(e) => setWatchedAt(e.target.value)} />
              </label>
              <label className={styles.spoilerOption}>
                <input type="checkbox" checked={spoiler} onChange={(e) => setSpoiler(e.target.checked)} />
                Esta reseña contiene spoilers
              </label>
            </div>

            {reviewFormError && <div className={styles.formError}><Alert>{reviewFormError}</Alert></div>}

            <button type="submit" className={styles.submitBtn} disabled={submittingReview}>
              {submittingReview ? 'Publicando...' : 'Publicar reseña'}
            </button>
          </form>
        ) : (
          <div className={styles.authPromptCard}>
            <p className={styles.authPromptText}>Debes iniciar sesión para dejar una reseña y calificar esta película.</p>
            <Link to="/login" className={styles.loginLinkBtn}>
              Iniciar sesión
            </Link>
          </div>
        )}

        <div className={styles.reviewList}>
          {reviewsLoading ? (
            <p className={styles.emptyReviews}>Cargando reseñas...</p>
          ) : reviewsError ? (
            <p className={styles.emptyReviews} role="alert">{reviewsError}</p>
          ) : reviews.length === 0 ? (
            <p className={styles.emptyReviews}>Aún no hay reseñas. ¡Sé el primero en opinar!</p>
          ) : (
            reviews.map((rev) => (
              <div key={rev.id} className={styles.reviewCard}>
                <div className={styles.reviewHeader}>
                  <div className={styles.userMeta}>
                    <div className={styles.avatar}>
                      {(rev.nombreVisible || 'U').charAt(0).toUpperCase()}
                    </div>
                    <div>
                      <Link className={styles.reviewerLink} to={`/perfil/${encodeURIComponent(rev.usuario)}`} state={{ from: `/peliculas/${id}`, nombreVisible: rev.nombreVisible }}><strong>{rev.nombreVisible}</strong></Link>
                      <div className={styles.date}>{rev.fecha}</div>
                    </div>
                  </div>
                  <StarRating rating={rev.estrellas} />
                </div>
                {rev.spoiler && !isOwnReview(rev) && !visibleSpoilers.has(rev.id) ? (
                  <div className={styles.spoilerWarning}>
                    <strong>Esta reseña contiene spoilers</strong>
                    <p className={`${styles.reviewText} ${styles.blurredReview}`}>{rev.texto}</p>
                    <button type="button" className={styles.showSpoilerBtn} onClick={() => setVisibleSpoilers((current) => new Set(current).add(rev.id))}>
                      Mostrar reseña
                    </button>
                  </div>
                ) : <p className={styles.reviewText}>{rev.texto}</p>}
                <ReviewLikeButton key={`${rev.id}-${user?.username || user?.usuario || 'guest'}`} review={rev} own={isOwnReview(rev)} />
                {isOwnReview(rev) && (
                  <div className={editStyles.actions} style={{ marginTop: '14px' }}>
                    <button type="button" className={styles.editReviewBtn} onClick={() => { setEditError(''); setEditingReview({ ...rev, rating: rev.estrellas, text: rev.texto, movieTitle: movie.titulo }) }}>
                      <Pencil size={14} /> Editar mi reseña
                    </button>
                  </div>
                )}
              </div>
            ))
          )}
          {!reviewsLoading && !reviewsError && reviewsPage.number + 1 < reviewsPage.totalPages && (
            <Button variant="secondary" onClick={loadMoreReviews} disabled={loadingMoreReviews}>
              {loadingMoreReviews ? 'Cargando...' : 'Ver más reseñas'}
            </Button>
          )}
        </div>
      </section>

      {editingReview && (
        <ReviewEditDialog
          review={editingReview}
          saving={savingEdit}
          error={editError}
          onClose={() => setEditingReview(null)}
          onSave={handleEditSave}
        />
      )}

      {trailerOpen && movie.trailerUrl && (
        <div
          className={styles.trailerBackdrop}
          onMouseDown={(e) => {
            if (e.target === e.currentTarget) setTrailerOpen(false)
          }}
        >
          <div className={styles.trailerModal} role="dialog" aria-modal="true" aria-label={`Tráiler de ${movie.titulo}`}>
            <div className={styles.trailerModalHeader}>
              <span>Tráiler — {movie.titulo}</span>
              <button
                type="button"
                className={styles.trailerCloseBtn}
                onClick={() => setTrailerOpen(false)}
                aria-label="Cerrar tráiler"
              >
                <X size={16} /> Salir
              </button>
            </div>
            <div className={styles.trailerVideoWrap}>
              <iframe
                src={`${movie.trailerUrl}?autoplay=1`}
                title={`Tráiler de ${movie.titulo}`}
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                allowFullScreen
              />
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
