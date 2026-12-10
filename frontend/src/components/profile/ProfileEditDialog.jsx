import { useEffect, useRef, useState } from 'react'
import { ImagePlus, Save, Trash2, X } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { authApi } from '../../api/authApi'
import { useAuth } from '../../context/AuthContext'
import { Button } from '../common/Button'
import { UserAvatar } from '../common/UserAvatar'
import { getErrorMessage } from '../../utils/errors'
import dialogStyles from '../../styles/ReviewEditDialog.module.css'
import styles from '../../styles/ProfileEditDialog.module.css'

// Mismas reglas que valida el backend (PerfilUpdateRequest y AvatarStorage).
export const MAX_AVATAR_BYTES = 2 * 1024 * 1024
export const AVATAR_TYPES = ['image/png', 'image/jpeg']

export const profileSchema = z.object({
  nombreVisible: z.string().trim()
    .min(1, 'Ingresá un nombre visible.')
    .max(80, 'El nombre visible puede tener hasta 80 caracteres.'),
})

/** Devuelve un mensaje de error si el archivo no cumple las reglas del backend, o '' si es válido. */
export function validateAvatarFile(file) {
  if (!file) return ''
  if (!AVATAR_TYPES.includes(file.type)) return 'Elegí una imagen JPG o PNG.'
  if (file.size > MAX_AVATAR_BYTES) return 'La imagen no puede superar 2 MB.'
  return ''
}

export function ProfileEditDialog({ onClose }) {
  const { user, updateProfile } = useAuth()
  const fileInputRef = useRef(null)
  const [avatarUrl, setAvatarUrl] = useState(user?.avatarUrl || '')
  const [file, setFile] = useState(null)
  const [preview, setPreview] = useState(null)
  const [fileError, setFileError] = useState('')
  const [error, setError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(profileSchema),
    defaultValues: { nombreVisible: user?.nombreVisible || user?.username || '' },
  })

  // Libera la URL temporal de la vista previa cuando cambia el archivo o se cierra el diálogo.
  useEffect(() => {
    if (!file) return undefined
    const objectUrl = URL.createObjectURL(file)
    setPreview(objectUrl)
    return () => URL.revokeObjectURL(objectUrl)
  }, [file])

  useEffect(() => {
    const handleKeyDown = (event) => { if (event.key === 'Escape' && !isSubmitting) onClose() }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [onClose, isSubmitting])

  const handleFileChange = (event) => {
    const selected = event.target.files?.[0] || null
    event.target.value = ''
    const message = validateAvatarFile(selected)
    setFileError(message)
    if (message) return
    setFile(selected)
  }

  const removeAvatar = () => {
    setFile(null)
    setPreview(null)
    setAvatarUrl('')
    setFileError('')
  }

  const onSubmit = async ({ nombreVisible }) => {
    setError('')
    try {
      // 1) Si hay un archivo nuevo, se sube y el backend devuelve su ruta (/api/avatars/uuid.png).
      // 2) Esa ruta se asocia al usuario con PUT /auth/me junto con el nombre visible.
      const finalAvatarUrl = file ? (await authApi.uploadAvatar(file)).avatarUrl : (avatarUrl || null)
      await updateProfile({ nombreVisible: nombreVisible.trim(), avatarUrl: finalAvatarUrl })
      onClose()
    } catch (err) {
      setError(getErrorMessage(err, 'No pudimos guardar tu perfil. Intentá nuevamente.'))
    }
  }

  const currentImage = preview || avatarUrl

  return (
    <div className={dialogStyles.backdrop} onMouseDown={(event) => { if (event.target === event.currentTarget && !isSubmitting) onClose() }}>
      <section className={dialogStyles.dialog} role="dialog" aria-modal="true" aria-labelledby="edit-profile-title">
        <button type="button" className={dialogStyles.close} onClick={onClose} disabled={isSubmitting} aria-label="Cerrar"><X size={18} /></button>
        <span className={dialogStyles.eyebrow}>Tu cuenta</span>
        <h2 id="edit-profile-title">Editar perfil</h2>
        <p className={dialogStyles.movieTitle}>@{user?.username}</p>

        <form onSubmit={handleSubmit(onSubmit)} noValidate>
          <span className={dialogStyles.label}>Foto de perfil</span>
          <div className={styles.avatarRow}>
            {preview
              ? <span className={styles.previewWrap}><img src={preview} alt="Vista previa del avatar" /></span>
              : <UserAvatar src={avatarUrl} name={user?.nombreVisible || user?.username} size={72} />}
            <div className={styles.avatarActions}>
              <input ref={fileInputRef} type="file" accept={AVATAR_TYPES.join(',')} hidden onChange={handleFileChange} />
              <Button type="button" variant="secondary" onClick={() => fileInputRef.current?.click()} disabled={isSubmitting}>
                <ImagePlus size={15} /> Elegir imagen
              </Button>
              {currentImage && (
                <Button type="button" variant="ghostDanger" onClick={removeAvatar} disabled={isSubmitting}>
                  <Trash2 size={15} /> Quitar
                </Button>
              )}
              <small className={styles.hint}>JPG o PNG, hasta 2 MB.</small>
            </div>
          </div>
          {fileError && <p className={dialogStyles.error} role="alert">{fileError}</p>}

          <label className={dialogStyles.label} htmlFor="profile-display-name">Nombre visible</label>
          <input id="profile-display-name" className={styles.input} maxLength={80} autoComplete="nickname" {...register('nombreVisible')} />
          {errors.nombreVisible && <p className={dialogStyles.error} role="alert">{errors.nombreVisible.message}</p>}

          {error && <p className={dialogStyles.error} role="alert">{error}</p>}
          <div className={dialogStyles.actions}>
            <Button type="button" variant="secondary" onClick={onClose} disabled={isSubmitting}>Cancelar</Button>
            <Button type="submit" loading={isSubmitting}><Save size={15} /> Guardar perfil</Button>
          </div>
        </form>
      </section>
    </div>
  )
}
