import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { LockKeyhole } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { authApi } from '../api/authApi'
import { Button } from '../components/common/Button'
import { Alert } from '../components/common/Alert'
import { getErrorMessage } from '../utils/errors'
import styles from '../styles/Auth.module.css'

const schema = z.object({
  password: z.string().min(6, 'La contraseña debe tener al menos 6 caracteres.')
    .refine((p) => new TextEncoder().encode(p).length <= 72, 'La contraseña es demasiado larga (máximo 72 caracteres).'),
  confirmPassword: z.string(),
}).refine((data) => data.password === data.confirmPassword, {
  message: 'Las contraseñas no coinciden.',
  path: ['confirmPassword'],
})

export default function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const token = searchParams.get('token') || ''
  const [error, setError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({ resolver: zodResolver(schema) })

  const onSubmit = async ({ password }) => {
    setError('')
    try {
      await authApi.resetPassword({ token, password })
      navigate('/login', { replace: true, state: { message: 'Tu contraseña fue actualizada. Ya podés iniciar sesión.' } })
    } catch (err) {
      setError(getErrorMessage(err, 'El enlace no es válido o venció. Solicitá uno nuevo.'))
    }
  }

  return (
    <div className={styles.page}>
      <div className={styles.card}>
        <div className={styles.heading}>
          <span className={styles.logo}>f</span>
          <span className={styles.kicker}>Nueva contraseña</span>
          <h1>Elegí una contraseña</h1>
          <p>Usá al menos 6 caracteres para proteger tu cuenta.</p>
        </div>
        {!token && <Alert>El enlace está incompleto. Solicitá uno nuevo para continuar.</Alert>}
        {error && <Alert>{error}</Alert>}
        <form onSubmit={handleSubmit(onSubmit)} className={styles.form} noValidate>
          <label>
            Nueva contraseña
            <div className={styles.inputWrap}><LockKeyhole size={18} /><input type="password" autoComplete="new-password" placeholder="••••••••" {...register('password')} /></div>
            {errors.password && <small>{errors.password.message}</small>}
          </label>
          <label>
            Confirmar contraseña
            <div className={styles.inputWrap}><LockKeyhole size={18} /><input type="password" autoComplete="new-password" placeholder="••••••••" {...register('confirmPassword')} /></div>
            {errors.confirmPassword && <small>{errors.confirmPassword.message}</small>}
          </label>
          <Button type="submit" loading={isSubmitting} disabled={!token}>Guardar contraseña</Button>
        </form>
        <p className={styles.switch}><Link to="/login">Volver a iniciar sesión</Link></p>
      </div>
    </div>
  )
}
