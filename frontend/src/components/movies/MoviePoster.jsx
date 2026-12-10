import { Film } from 'lucide-react'
import styles from '../../styles/MoviePoster.module.css'

export function MoviePoster({ src, alt = '', title, className = '' }) {
  return (
    <div className={`${styles.poster} ${className}`}>
      {src ? <img src={src} alt={alt} loading="lazy" decoding="async" /> : (
        <div className={styles.placeholder}>
          <Film size={30} />
          {title && <span>{title}</span>}
        </div>
      )}
    </div>
  )
}
