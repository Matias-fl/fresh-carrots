import { useState } from 'react'
import { API_ORIGIN } from '../../config/env'
import { resolveAssetUrl } from '../../utils/format'
import styles from '../../styles/components.module.css'

/**
 * Avatar circular del usuario. Muestra la imagen (URL externa o `/api/avatars/...` del backend)
 * y, si no hay imagen o falla la carga, la inicial del nombre.
 */
export function UserAvatar({ src, name = '', size = 30, className = '' }) {
  const url = resolveAssetUrl(src, API_ORIGIN)
  // Se guarda qué URL falló (y no un booleano) para que, si cambia el avatar, se vuelva a intentar.
  const [failedUrl, setFailedUrl] = useState(null)
  const initial = name.trim().charAt(0).toUpperCase() || 'U'
  const showImage = url && failedUrl !== url

  return (
    <span
      className={`${styles.avatar} ${className}`}
      style={{ width: size, height: size, fontSize: Math.round(size * 0.4) }}
      aria-hidden="true"
    >
      {showImage ? <img src={url} alt="" onError={() => setFailedUrl(url)} /> : initial}
    </span>
  )
}
