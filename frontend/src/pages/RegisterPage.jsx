import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { LockKeyhole, Mail, UserRound } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { useAuth } from '../context/AuthContext'
import { Button } from '../components/common/Button'
import { Alert } from '../components/common/Alert'
import { getErrorMessage } from '../utils/errors'
import styles from '../styles/Auth.module.css'

const schema = z.object({
  username: z.string().min(3, 'El usuario debe tener al menos 3 caracteres.').max(30, 'El usuario puede tener hasta 30 caracteres.')
    .regex(/^[a-zA-Z0-9_.]+$/, 'Usá solo letras, números, punto o guion bajo.'),
  email: z.string().email('Ingresá un email válido.'),
  password: z.string().min(6, 'La contraseña debe tener al menos 6 caracteres.')
    .refine((p) => new TextEncoder().encode(p).length <= 72, 'La contraseña es demasiado larga (máximo 72 caracteres).'),
  confirmPassword: z.string(),
}).refine((data) => data.password === data.confirmPassword, {
  path: ['confirmPassword'],
  message: 'Las contraseñas no coinciden.',
})

export default function RegisterPage() {
  const { register: createAccount, login } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })

  const onSubmit = async (data) => {
    const { confirmPassword, ...payload } = data
    void confirmPassword
    setError('')
    try {
      await createAccount(payload)
    } catch (err) {
      setError(getErrorMessage(err, 'No pudimos crear la cuenta.'))
      return
    }
    try {
      await login({ email: payload.email, password: payload.password })
      navigate('/diario', { replace: true })
    } catch {
      // La cuenta ya quedó creada: si el login automático falla, que entre a mano.
      navigate('/login', { replace: true })
    }
  }

  return (
    <div className={styles.page}>
      <div className={styles.card}>
        <div className={styles.heading}>
          <span className={styles.logo}>f</span>
          <span className={styles.kicker}>Tu historia empieza acá</span>
          <h1>Creá tu cuenta</h1>
          <p>Armá tu diario y llevá el registro de cada película.</p>
        </div>
        {error && <Alert>{error}</Alert>}
        <form onSubmit={handleSubmit(onSubmit)} className={styles.form} noValidate>
          <label>
            Usuario
            <div className={styles.inputWrap}><UserRound size={18} /><input placeholder="bautyfilms" {...register('username')} /></div>
            {errors.username && <small>{errors.username.message}</small>}
          </label>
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
          <label>
            Repetí la contraseña
            <div className={styles.inputWrap}><LockKeyhole size={18} /><input type="password" placeholder="••••••••" {...register('confirmPassword')} /></div>
            {errors.confirmPassword && <small>{errors.confirmPassword.message}</small>}
          </label>
          <Button type="submit" loading={isSubmitting}>Crear cuenta</Button>
        </form>
        <p className={styles.switch}>¿Ya tenés cuenta? <Link to="/login">Iniciá sesión</Link></p>
      </div>
    </div>
  )
}
