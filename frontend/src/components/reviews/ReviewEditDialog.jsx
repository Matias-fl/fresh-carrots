import { useEffect, useState } from 'react'
import { X, Save } from 'lucide-react'
import { StarRating } from '../movies/StarRating'
import { Button } from '../common/Button'
import styles from '../../styles/ReviewEditDialog.module.css'

export function ReviewEditDialog({ review, saving = false, error = '', onClose, onSave }) {
  const [rating, setRating] = useState(review?.rating ?? review?.estrellas ?? 0)
  const [text, setText] = useState(review?.text ?? review?.texto ?? '')
  const [spoiler, setSpoiler] = useState(Boolean(review?.spoiler))

  useEffect(() => {
    const handleKeyDown = (event) => { if (event.key === 'Escape' && !saving) onClose() }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [onClose, saving])

  if (!review) return null
  const submit = (event) => {
    event.preventDefault()
    if (!rating || !text.trim()) return
    onSave({ calificacion: rating, texto: text.trim(), spoiler })
  }

  return (
    <div className={styles.backdrop} onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) onClose() }}>
      <section className={styles.dialog} role="dialog" aria-modal="true" aria-labelledby="edit-review-title">
        <button type="button" className={styles.close} onClick={onClose} disabled={saving} aria-label="Cerrar"><X size={18} /></button>
        <span className={styles.eyebrow}>Tu opinión, tus palabras</span>
        <h2 id="edit-review-title">Editar reseña</h2>
        <p className={styles.movieTitle}>{review.movieTitle || review.tituloPelicula || 'Película'}</p>
        <form onSubmit={submit}>
          <label className={styles.label}>Tu puntuación</label>
          <div className={styles.rating}><StarRating rating={rating} onRate={setRating} /></div>
          <label className={styles.label} htmlFor="review-edit-text">Tu reseña</label>
          <textarea id="review-edit-text" value={text} onChange={(event) => setText(event.target.value)} maxLength={5000} required rows={6} placeholder="Contá qué te pareció…" />
          <label className={styles.spoilerOption}>
            <input type="checkbox" checked={spoiler} onChange={(event) => setSpoiler(event.target.checked)} />
            Esta reseña contiene spoilers
          </label>
          <div className={styles.counter}>{text.length}/5000 caracteres</div>
          {error && <p className={styles.error} role="alert">{error}</p>}
          <div className={styles.actions}>
            <Button type="button" variant="secondary" onClick={onClose} disabled={saving}>Cancelar</Button>
            <Button type="submit" disabled={saving || !rating || !text.trim()} loading={saving}><Save size={15} /> Guardar cambios</Button>
          </div>
        </form>
      </section>
    </div>
  )
}
