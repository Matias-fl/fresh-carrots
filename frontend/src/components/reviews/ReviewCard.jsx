import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarDays, Trash2, Pencil } from 'lucide-react'
import { Button } from '../common/Button'
import { MoviePoster } from '../movies/MoviePoster'
import { StarRating } from '../movies/StarRating'
import { ReviewEditDialog } from './ReviewEditDialog'
import { reviewsApi } from '../../api/reviewsApi'
import { formatDate } from '../../utils/format'
import { getErrorMessage } from '../../utils/errors'
import styles from '../../styles/ReviewCard.module.css'

export function ReviewCard({ review, onDelete, deleting, onReviewUpdated }) {
  const [editing, setEditing] = useState(false)
  const [saving, setSaving] = useState(false)
  const [editError, setEditError] = useState('')
  const handleSave = async (payload) => {
    setSaving(true)
    setEditError('')
    try {
      const saved = await reviewsApi.update(review.id, {
        calificacion: payload.calificacion,
        texto: payload.texto,
        spoiler: payload.spoiler,
      })
      onReviewUpdated?.(review.id, {
        ...review,
        rating: saved.calificacion ?? saved.rating ?? payload.calificacion,
        text: saved.texto ?? saved.text ?? payload.texto,
        spoiler: saved.spoiler ?? payload.spoiler,
      })
      setEditing(false)
    } catch (error) {
      setEditError(getErrorMessage(error, 'No se pudo guardar la reseña. Intentá nuevamente.'))
    } finally { setSaving(false) }
  }

  return (
    <>
      <article className={styles.card}>
        <MoviePoster src={review.moviePosterUrl} title={review.movieTitle} />
        <div className={styles.content}>
          <div className={styles.top}>
            <div><h3><Link className={styles.movieTitle} to={`/peliculas/${review.movieId}`}>{review.movieTitle}</Link></h3><span className={styles.date}><CalendarDays size={14} /> {formatDate(review.watchedAt)}</span></div>
            <div className={styles.rating} aria-label={`${review.rating} estrellas`}>
              <StarRating rating={review.rating} size={15} gap={2} filledColor="currentColor" emptyColor="currentColor" />
            </div>
          </div>
          <p>{review.text}</p>
          <div className={styles.actions}>
            <Button variant="secondary" onClick={() => { setEditError(''); setEditing(true) }}><Pencil size={15} /> Editar reseña</Button>
            <Button variant="ghostDanger" onClick={() => onDelete(review.id)} loading={deleting}><Trash2 size={15} /> Borrar reseña</Button>
          </div>
        </div>
      </article>
      {editing && <ReviewEditDialog review={review} saving={saving} error={editError} onClose={() => setEditing(false)} onSave={handleSave} />}
    </>
  )
}
