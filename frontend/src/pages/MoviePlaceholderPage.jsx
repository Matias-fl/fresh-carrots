import { Film } from 'lucide-react'
import { Link } from 'react-router-dom'
import styles from '../styles/PlaceholderPage.module.css'

export default function MoviePlaceholderPage() {
  return (
    <div className={styles.page}>
      <Film size={42} />
      <h1>Ficha de película</h1>
      <p>Esta pantalla queda preparada para que el equipo de catálogo conecte el detalle, rating y reseña.</p>
      <Link to="/">Volver al catálogo</Link>
    </div>
  )
}
