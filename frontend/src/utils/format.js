export function formatDate(value) {
  if (!value) return 'Sin fecha'
  // LocalDate del backend llega como yyyy-MM-dd. Parsearlo como UTC puede
  // mostrar el día anterior en zonas horarias negativas; construir fecha local evita ese desfase.
  const localDateMatch = typeof value === 'string' && /^(\d{4})-(\d{2})-(\d{2})$/.exec(value)
  const date = localDateMatch
    ? new Date(Number(localDateMatch[1]), Number(localDateMatch[2]) - 1, Number(localDateMatch[3]))
    : new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('es-AR', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(date)
}

export function getInitials(name = '') {
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('') || 'FC'
}

/**
 * Convierte una ruta devuelta por el backend (por ejemplo `/api/avatars/uuid.png`)
 * en una URL absoluta apuntando al servidor de Spring. Las URLs absolutas se devuelven tal cual.
 */
export function resolveAssetUrl(path, origin) {
  if (!path) return null
  if (/^https?:\/\//i.test(path)) return path
  return `${origin.replace(/\/$/, '')}${path.startsWith('/') ? '' : '/'}${path}`
}

/** Fecha de hoy en formato yyyy-MM-dd según la zona horaria local (para inputs type="date"). */
export function todayIsoDate(now = new Date()) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}
