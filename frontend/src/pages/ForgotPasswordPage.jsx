import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Mail } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { authApi } from '../api/authApi'
import { Button } from '../components/common/Button'
import { Alert } from '../components/common/Alert'
import { getErrorMessage } from '../utils/errors'
import styles from '../styles/Auth.module.css'

const schema = z.object({ email: z.string().email('Ingresá un email válido.') })

export default function ForgotPasswordPage() {
  const [success, setSuccess] = useState('')
  const [error, setError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })

  const onSubmit = async ({ email }) => {
    setError('')
    setSuccess('')
    try {
      const message = await authApi.forgotPassword(email)
      setSuccess(typeof message === 'string' ? message : 'Si el email está registrado, recibirás un enlace para recuperar tu contraseña.')
    } catch (err) {
      setError(getErrorMessage(err, 'No pudimos solicitar la recuperación. Intentá nuevamente.'))
    }
  }

  return (
    <div className={styles.page}>
      <div className={styles.card}>
        <div className={styles.heading}>
          <span className={styles.logo}>f</span>
          <span className={styles.kicker}>Recuperá tu cuenta</span>
          <h1>¿Olvidaste tu contraseña?</h1>
          <p>Ingresá el email de tu cuenta y te enviaremos un enlace para crear una nueva.</p>
        </div>
        {error && <Alert>{error}</Alert>}
        {success && <Alert type="success">{success}</Alert>}
        <form onSubmit={handleSubmit(onSubmit)} className={styles.form} noValidate>
          <label>
            Email
            <div className={styles.inputWrap}><Mail size={18} /><input type="email" autoComplete="email" placeholder="vos@ejemplo.com" {...register('email')} /></div>
            {errors.email && <small>{errors.email.message}</small>}
          </label>
          <Button type="submit" loading={isSubmitting}>Enviar enlace</Button>
        </form>
        <p className={styles.switch}><Link to="/login">Volver a iniciar sesión</Link></p>
      </div>
    </div>
  )
}
