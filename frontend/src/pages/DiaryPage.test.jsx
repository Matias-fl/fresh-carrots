import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'
import { authApi } from '../api/authApi'
import { reviewsApi } from '../api/reviewsApi'
import { storage } from '../utils/storage'
import DiaryPage, { filtersFromParams, validateDiaryFilters } from './DiaryPage'

const usuario = { id: 1, username: 'ana', email: 'ana@test.com', nombreVisible: 'Ana', avatarUrl: null }
const resena = {
  id: 10, movieId: 603, movieTitle: 'Matrix', anioPelicula: 1999, moviePosterUrl: 'https://img/p.jpg',
  rating: 4.5, text: 'Gran película', spoiler: false, watchedAt: '2024-05-01',
}
const pagina = (content, number = 0, totalPages = 1, totalElements = content.length) =>
  ({ content, number, size: 20, totalElements, totalPages })

const renderDiary = (path = '/diario') => {
  storage.setToken('jwt')
  storage.setUser(usuario)
  vi.spyOn(authApi, 'me').mockResolvedValue(usuario)
  return render(<MemoryRouter initialEntries={[path]}><AuthProvider><DiaryPage /></AuthProvider></MemoryRouter>)
}

afterEach(() => vi.restoreAllMocks())

describe('filtros del diario', () => {
  it('lee orden y filtros desde la URL', () => {
    const params = new URLSearchParams('orden=calificacion:asc&fechaDesde=2024-01-01&calificacionMin=3')
    expect(filtersFromParams(params)).toEqual({
      orden: 'calificacion', direccion: 'asc', fechaDesde: '2024-01-01', calificacionMin: '3',
    })
  })

  it('usa "más recientes" por defecto', () => {
    expect(filtersFromParams(new URLSearchParams())).toEqual({ orden: 'fecha', direccion: 'desc' })
  })

  it('valida rangos invertidos igual que el backend', () => {
    expect(validateDiaryFilters({ fechaDesde: '2024-02-01', fechaHasta: '2024-01-01' })).toMatch(/fecha/)
    expect(validateDiaryFilters({ calificacionMin: '4', calificacionMax: '2' })).toMatch(/calificación/)
    expect(validateDiaryFilters({ fechaDesde: '2024-01-01', calificacionMin: '1', calificacionMax: '5' })).toBe('')
  })
})

describe('DiaryPage', () => {
  it('muestra las reseñas y las estadísticas del usuario', async () => {
    vi.spyOn(reviewsApi, 'mine').mockResolvedValue(pagina([resena]))
    vi.spyOn(reviewsApi, 'userStatistics').mockResolvedValue({ totalResenas: 7, porCalificacion: { '4.5': 7 } })
    renderDiary()

    expect(await screen.findByText('Matrix')).toBeInTheDocument()
    expect(screen.getByText('Gran película')).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'El diario de Ana' })).toBeInTheDocument()
    expect(await screen.findByText('7 valoraciones')).toBeInTheDocument()
    expect(reviewsApi.userStatistics).toHaveBeenCalledWith('ana')
  })

  it('pide al backend el orden elegido', async () => {
    const mine = vi.spyOn(reviewsApi, 'mine').mockResolvedValue(pagina([resena]))
    vi.spyOn(reviewsApi, 'userStatistics').mockResolvedValue({ totalResenas: 1, porCalificacion: {} })
    renderDiary()
    await screen.findByText('Matrix')

    await userEvent.selectOptions(screen.getByLabelText('Ordenar por'), 'calificacion:desc')
    await waitFor(() => expect(mine).toHaveBeenLastCalledWith({ orden: 'calificacion', direccion: 'desc' }, 0))
  })

  it('aplica filtros de calificación y muestra un estado vacío específico', async () => {
    const mine = vi.spyOn(reviewsApi, 'mine').mockResolvedValueOnce(pagina([resena])).mockResolvedValue(pagina([]))
    vi.spyOn(reviewsApi, 'userStatistics').mockResolvedValue({ totalResenas: 1, porCalificacion: {} })
    renderDiary()
    await screen.findByText('Matrix')

    await userEvent.click(screen.getByRole('button', { name: /Filtrar/ }))
    const form = document.getElementById('diary-filters')
    await userEvent.selectOptions(within(form).getByLabelText('Mínima'), '5')
    await userEvent.click(within(form).getByRole('button', { name: 'Aplicar filtros' }))

    await waitFor(() => expect(mine).toHaveBeenLastCalledWith({ orden: 'fecha', direccion: 'desc', calificacionMin: '5' }, 0))
    expect(await screen.findByText('Ninguna reseña coincide con los filtros')).toBeInTheDocument()
  })

  it('"Ver más" agrega la página siguiente y desaparece en la última', async () => {
    const otra = { ...resena, id: 11, movieTitle: 'Alien', text: 'Otra' }
    const mine = vi.spyOn(reviewsApi, 'mine')
      .mockResolvedValueOnce(pagina([resena], 0, 2, 2))
      .mockResolvedValueOnce(pagina([otra], 1, 2, 2))
    vi.spyOn(reviewsApi, 'userStatistics').mockResolvedValue({ totalResenas: 2, porCalificacion: {} })
    renderDiary()
    await screen.findByText('Matrix')

    await userEvent.click(screen.getByRole('button', { name: 'Ver más (1 de 2)' }))

    expect(await screen.findByText('Alien')).toBeInTheDocument()
    expect(screen.getByText('Matrix')).toBeInTheDocument()
    expect(mine).toHaveBeenLastCalledWith({ orden: 'fecha', direccion: 'desc' }, 1)
    expect(screen.queryByRole('button', { name: /Ver más/ })).not.toBeInTheDocument()
  })

  it('muestra el mensaje de error del backend', async () => {
    vi.spyOn(reviewsApi, 'mine').mockRejectedValue({ response: { status: 400, data: { mensaje: 'La direccion debe ser asc o desc.' } } })
    vi.spyOn(reviewsApi, 'userStatistics').mockResolvedValue({ totalResenas: 0, porCalificacion: {} })
    renderDiary('/diario?orden=fecha:arriba')
    expect(await screen.findByText('La direccion debe ser asc o desc.')).toBeInTheDocument()
  })
})
