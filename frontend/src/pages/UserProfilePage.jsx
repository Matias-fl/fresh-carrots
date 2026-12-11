import { useEffect, useState } from 'react'
import { Link, useLocation, useParams, useSearchParams } from 'react-router-dom'
import { CalendarDays, Film } from 'lucide-react'
import { reviewsApi } from '../api/reviewsApi'
import { moviesApi } from '../api/moviesApi'
import { MoviePoster } from '../components/movies/MoviePoster'
import { StarRating } from '../components/movies/StarRating'
import { useAuth } from '../context/AuthContext'
import { ReviewLikeButton } from '../components/reviews/ReviewLikeButton'
import styles from '../styles/UserProfilePage.module.css'

const formatDate = (date) => {
  if (!date) return ''
  const [year, month, day] = String(date).slice(0, 10).split('-').map(Number)
  if (!year || !month || !day) return String(date)
  return new Intl.DateTimeFormat('es-AR', { day: '2-digit', month: 'short', year: 'numeric' })
    .format(new Date(year, month - 1, day))
}

export default function UserProfilePage() {
  const { username } = useParams()
  const location = useLocation()
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedPage = Number(searchParams.get('pagina') || 1)
  const page = Number.isSafeInteger(requestedPage) && requestedPage > 0 ? requestedPage - 1 : 0
  const { user, isAuthenticated } = useAuth()
  const [profileData, setProfileData] = useState(null)
  const currentData = profileData?.username === username ? profileData : null
  const reviews = currentData?.content || []
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [visibleSpoilers, setVisibleSpoilers] = useState(() => new Set())
  const ownProfile = (user?.username || user?.usuario || user?.nombreUsuario)?.toLowerCase() === username.toLowerCase()
  const nombreAlNavegar = location.state?.nombreVisible?.trim()
  const nombrePropio = ownProfile ? user?.nombreVisible?.trim() : null
  const nombreVisible = reviews[0]?.nombreVisible?.trim()
    || nombreAlNavegar || nombrePropio || (loading ? null : username)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError('')
    setVisibleSpoilers(new Set())
    reviewsApi.byUser(username, page)
      .then(async (data) => {
        if (cancelled) return
        const profileReviews = data.content
        setProfileData({ ...data, username })
        setLoading(false)
        const movieIdsWithoutPoster = [...new Set(profileReviews
          .filter((review) => !review.posterUrl)
          .map((review) => review.peliculaId))]
        const posters = await Promise.all(movieIdsWithoutPoster.map(async (movieId) => {
          try {
            const movie = await moviesApi.getById(movieId)
            return [movieId, movie.posterUrl]
          } catch {
            return [movieId, null]
          }
        }))
        const posterByMovieId = new Map(posters)
        if (!cancelled) setProfileData((current) => ({
          ...current,
          content: current.content.map((review) => ({
            ...review,
            posterUrl: review.posterUrl || posterByMovieId.get(review.peliculaId),
          })),
        }))
      })
      .catch(() => { if (!cancelled) setError('No se pudieron cargar las reseñas de este perfil.') })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [username, page, isAuthenticated, user?.username, user?.usuario])

  const goToPage = (nextPage) => {
    const params = new URLSearchParams(searchParams)
    if (nextPage === 0) params.delete('pagina')
    else params.set('pagina', String(nextPage + 1))
    setSearchParams(params, { state: location.state })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const updateReviewLikes = (updated) => {
    setProfileData((current) => {
      if (!current || current.username !== username) return current
      const previous = current.content.find((review) => review.id === updated.id)
      if (!previous) return current
      return {
        ...current,
        totalLikes: current.totalLikes + updated.cantidadMeGusta - (previous.cantidadMeGusta ?? 0),
        content: current.content.map((review) => review.id === updated.id ? { ...review, ...updated } : review),
      }
    })
  }

  return (
    <section className={styles.page}>
      <Link to={location.state?.from || '/'} className={styles.back}>← {location.state?.from ? 'Volver a la película' : 'Volver al catálogo'}</Link>
      <header className={styles.header}>
        <div className={styles.avatar}>{(nombreVisible || 'U').charAt(0).toUpperCase()}</div>
        <div><span className={styles.kicker}>Perfil de reseñador</span><h1>{nombreVisible || 'Cargando perfil…'}</h1><p>{currentData ? `${currentData.totalElements} reseñas · ${currentData.totalLikes} Me gusta` : loading ? 'Cargando reseñas…' : 'Reseñas no disponibles'}</p></div>
      </header>
      {loading ? <p className={styles.message}>Cargando reseñas…</p>
        : error ? <p className={styles.message} role="alert">{error}</p>
          : reviews.length === 0 ? <div className={styles.empty}><Film size={24} /><p>{currentData?.totalElements ? 'No hay reseñas en esta página.' : 'Este perfil todavía no tiene reseñas.'}</p>{page > 0 && <button type="button" onClick={() => goToPage(0)}>Ir a la primera página</button>}</div>
            : <section className={styles.list} aria-label={`Reseñas de ${nombreVisible}`}>
              {reviews.map((review) => {
                const spoilerHidden = review.spoiler && !ownProfile && !visibleSpoilers.has(review.id)
                return <article className={styles.review} key={review.id}>
                  <Link to={`/peliculas/${review.peliculaId}`} className={styles.posterLink} aria-label={`Ver ${review.tituloPelicula}`}>
                    <MoviePoster src={review.posterUrl} title={review.tituloPelicula} />
                  </Link>
                  <div className={styles.body}>
                    <div className={styles.top}>
                      <div><Link to={`/peliculas/${review.peliculaId}`} className={styles.movieTitle}>{review.tituloPelicula}</Link><span className={styles.date}><CalendarDays size={14} />{formatDate(review.fecha)}</span></div>
                        <div className={styles.rating} aria-label={`${review.calificacion} estrellas`}>
                            <StarRating rating={review.calificacion} size={15} gap={2} filledColor="currentColor" emptyColor="currentColor" />
                        </div>
                    </div>
                    {spoilerHidden ? <div className={styles.spoiler}>
                      <strong>Esta reseña contiene spoilers</strong>
                      <p className={styles.blurred}>{review.texto}</p>
                      <button type="button" onClick={() => setVisibleSpoilers((current) => new Set(current).add(review.id))}>Mostrar reseña</button>
                    </div> : <p className={styles.text}>{review.texto}</p>}
                    <ReviewLikeButton key={`${review.id}-${user?.username || user?.usuario || 'guest'}`} review={review} own={ownProfile} onUpdate={updateReviewLikes} />
                  </div>
                </article>
              })}
            </section>}
      {currentData && (currentData.totalPages > 1 || page > 0) && (
        <nav className={styles.pagination} aria-label="Páginas de reseñas">
          <button type="button" disabled={loading || page === 0} onClick={() => goToPage(page - 1)}>Anterior</button>
          <span role="status" aria-live="polite">Página {page + 1} de {Math.max(currentData.totalPages, page + 1)}</span>
          <button type="button" disabled={loading || page + 1 >= currentData.totalPages} onClick={() => goToPage(page + 1)}>Siguiente</button>
        </nav>
      )}
    </section>
  )
}
