import { useState } from 'react'
import { ThumbsUp } from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { reviewsApi } from '../../api/reviewsApi'
import styles from '../../styles/ReviewLikeButton.module.css'

export function ReviewLikeButton({ review, own = false, onUpdate }) {
  const { isAuthenticated } = useAuth()
  const [result, setResult] = useState(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const liked = result?.meGusta ?? review.meGusta ?? false
  const count = result?.cantidadMeGusta ?? review.cantidadMeGusta ?? 0

  const toggle = async () => {
    if (saving || !isAuthenticated || own) return
    setSaving(true)
    setError('')
    try {
      const updated = await reviewsApi.like(review.id, !liked)
      setResult(updated)
      onUpdate?.(updated)
    } catch {
      setError('No se pudo actualizar el me gusta. Intentá nuevamente.')
    } finally {
      setSaving(false)
    }
  }

  return <div className={styles.container}>
    <button type="button" className={styles.button} aria-pressed={liked}
      aria-label={`${liked ? 'Quitar me gusta' : 'Dar me gusta'} (${count})`}
      aria-busy={saving}
      disabled={!isAuthenticated || own || saving} onClick={toggle}
      title={own ? 'No podés dar me gusta a tu propia reseña' : !isAuthenticated ? 'Iniciá sesión para dar me gusta' : undefined}>
      <ThumbsUp size={14} aria-hidden="true" fill={liked ? 'currentColor' : 'none'} />
      <span className={styles.count}>{count}</span>
    </button>
    {error && <p role="alert">{error}</p>}
  </div>
}
