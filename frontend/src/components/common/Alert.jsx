import { AlertCircle, CheckCircle2, X } from 'lucide-react'
import styles from '../../styles/components.module.css'

export function Alert({ children, type = 'error', onClose }) {
  const Icon = type === 'success' ? CheckCircle2 : AlertCircle
  return (
    <div className={`${styles.alert} ${styles[type]}`}>
      <Icon size={18} />
      <span>{children}</span>
      {onClose && <button onClick={onClose} aria-label="Cerrar"><X size={16} /></button>}
    </div>
  )
}
