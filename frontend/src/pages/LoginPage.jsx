import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { LockKeyhole, Mail } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { useAuth } from '../context/AuthContext'
import { Button } from '../components/common/Button'
import { Alert } from '../components/common/Alert'
import { getErrorMessage } from '../utils/errors'
import styles from '../styles/Auth.module.css'

const schema = z.object({
  email: z.string().email('Ingresá un email válido.'),
  password: z.string().min(6, 'La contraseña debe tener al menos 6 caracteres.'),
})

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  return <LoginForm login={login} navigate={navigate} location={location} />
}

function LoginForm({ login, navigate, location }) {
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState(location.state?.message || '')
  useEffect(() => {
    if (!location.state?.message) return
    navigate(location.pathname, { replace: true, state: location.state.from ? { from: location.state.from } : null })
  }, [location.pathname, location.state, navigate])
  useEffect(() => {
    if (!successMessage) return
    const timeout = window.setTimeout(() => setSuccessMessage(''), 5000)
    return () => window.clearTimeout(timeout)
  }, [successMessage])
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(schema),
  })

  const onSubmit = async (data) => {
    setError('')
    try {
      await login(data)
      navigate(location.state?.from || '/diario', { replace: true })
    } catch (err) {
      setError(err.response?.status === 401
        ? 'Email o contraseña incorrectos.'
        : getErrorMessage(err, 'No pudimos iniciar sesión. Intentá nuevamente.'))
    }
  }

  return (
    <div className={styles.page}>
      <div className={styles.card}>
        <div className={styles.heading}>
          <span className={styles.logo}>f</span>
          <span className={styles.kicker}>Bienvenido de nuevo</span>
          <h1>Entrá a tu diario</h1>
          <p>Continuá registrando todo lo que ves.</p>
        </div>

        {successMessage && <Alert type="success">{successMessage}</Alert>}
        {error && <Alert>{error}</Alert>}
        <form onSubmit={handleSubmit(onSubmit)} className={styles.form} noValidate>
          <label>
            Email
            <div className={styles.inputWrap}><Mail size={18} /><input type="email" placeholder="vos@ejemplo.com" {...register('email')} /></div>
            {errors.email && <small>{errors.email.message}</small>}
          </label>
          <label>
            Contraseña
            <div className={styles.inputWrap}><LockKeyhole size={18} /><input type="password" placeholder="••••••••" {...register('password')} /></div>
            {errors.password && <small>{errors.password.message}</small>}
          </label>
          <Button type="submit" loading={isSubmitting}>Iniciar sesión</Button>
        </form>

        <p className={styles.switch}>¿Todavía no tenés cuenta? <Link to="/registro">Registrate</Link></p>
        <p className={`${styles.switch} ${styles.forgotLink}`}><Link to="/recuperar-contrasenia">¿Olvidaste tu contraseña?</Link></p>
      </div>
    </div>
  )
}
