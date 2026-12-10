import styles from '../../styles/components.module.css'

export function Button({ children, variant = 'primary', loading = false, ...props }) {
  return (
    <button className={`${styles.button} ${styles[variant] || ''}`} disabled={loading || props.disabled} {...props}>
      {loading ? <span className={styles.spinner} /> : children}
    </button>
  )
}
