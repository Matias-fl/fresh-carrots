import { useEffect, useMemo, useState } from 'react'
import { Search, ArrowRight, Sparkles, SlidersHorizontal, X, Flame } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import { moviesApi } from '../api/moviesApi'
import { MoviePoster } from '../components/movies/MoviePoster'
import { MovieCarousel } from '../components/movies/MovieCarousel'
import { Alert } from '../components/common/Alert'
import styles from '../styles/HomePage.module.css'

const currentYear = new Date().getFullYear()

export default function HomePage() {
  const [params, setParams] = useSearchParams()
  const initial = params.get('query') || ''
  const [query, setQuery] = useState(initial)
  const [year, setYear] = useState(params.get('anio') || '')
  const [selectedGenres, setSelectedGenres] = useState(() => params.getAll('generos'))
  const [selectedPlatforms, setSelectedPlatforms] = useState(() => params.getAll('plataformas'))
  const [genres, setGenres] = useState([])
  const [platforms, setPlatforms] = useState([])
  const [metadataError, setMetadataError] = useState('')
  const [filtersOpen, setFiltersOpen] = useState(false)
  const [movies, setMovies] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [page, setPage] = useState(1)
  const [totalPages, setTotalPages] = useState(1)
  const [trending, setTrending] = useState([])

  // Si la URL cambia (volver atrás, lupa del header) se arranca de la página 1 antes de buscar
  const paramsKey = params.toString()
  const [lastParamsKey, setLastParamsKey] = useState(paramsKey)
  if (paramsKey !== lastParamsKey) {
    setLastParamsKey(paramsKey)
    setPage(1)
    setMovies([])
  }

  const filters = useMemo(() => ({
    anio: params.get('anio') || '',
    generos: params.getAll('generos'),
    plataformas: params.getAll('plataformas'),
  }), [params])

  useEffect(() => {
    setQuery(initial)
    setYear(params.get('anio') || '')
    setSelectedGenres(params.getAll('generos'))
    setSelectedPlatforms(params.getAll('plataformas'))
  }, [initial, params])

  useEffect(() => {
    let active = true
    Promise.all([moviesApi.genres(), moviesApi.platforms()])
      .then(([genreData, platformData]) => {
        if (!active) return
        setGenres(Array.isArray(genreData) ? genreData : [])
        setPlatforms(Array.isArray(platformData) ? platformData : [])
      })
      .catch(() => { if (active) setMetadataError('No se pudieron cargar los filtros. Podés intentar buscar igualmente.') })
    return () => { active = false }
  }, [])

  useEffect(() => {
    let active = true
    moviesApi.trending()
      .then((data) => {
        if (!active) return
        setTrending(Array.isArray(data) ? data : [])
      })
      .catch(() => { /* Silently fail - carousel is optional */ })
    return () => { active = false }
  }, [])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    moviesApi.search(initial, page, filters)
      .then((data) => {
        if (!active) return
        const nuevas = (data.resultados || []).map((movie) => ({
          ...movie,
          title: movie.titulo,
          year: movie.anio,
        }))
        setMovies((prev) => (page === 1 ? nuevas : [...prev, ...nuevas]))
        setTotalPages(data.totalPaginas ?? data.totalPages ?? 1)
      })
      .catch(() => { if (active) setError('No se pudo cargar el catálogo. Verificá que el backend esté corriendo.') })
      .finally(() => active && setLoading(false))
    return () => { active = false }
  }, [initial, page, filters])

  const applySearch = (event) => {
    event?.preventDefault()
    const next = {}
    if (query.trim()) next.query = query.trim()
    if (year) next.anio = year
    selectedGenres.forEach((id) => { next.generos = [...(next.generos || []), id] })
    selectedPlatforms.forEach((id) => { next.plataformas = [...(next.plataformas || []), id] })
    setPage(1)
    setMovies([])
    setParams(next)
  }

  const clearFilters = () => {
    setYear('')
    setSelectedGenres([])
    setSelectedPlatforms([])
    setPage(1)
    setMovies([])
    setParams(query.trim() ? { query: query.trim() } : {})
  }

  const toggle = (value, values, setter) => setter(
    values.includes(String(value)) ? values.filter((item) => item !== String(value)) : [...values, String(value)]
  )
  const hasFilters = Boolean(year || selectedGenres.length || selectedPlatforms.length)

  return (
    <div>
      <section className={styles.hero}>
        <div className={styles.heroCopy}>
          <span className={styles.eyebrow}><Sparkles size={15} /> Tu diario cinéfilo</span>
          <h1>Encontrá una película.<br /><em>Guardá lo que sentiste.</em></h1>
          <p>Explorá películas, puntuá tus favoritas y construí tu propio historial de cine.</p>
          <form className={styles.search} onSubmit={applySearch}>
            <Search size={20} />
            <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Buscar por título..." aria-label="Buscar por título" />
            <button type="submit">Buscar</button>
          </form>
          <div className={styles.filterDisclosure}>
            <button type="button" className={styles.filterToggle} aria-expanded={filtersOpen} aria-controls="movie-filter-options" onClick={() => setFiltersOpen((open) => !open)}>
              <SlidersHorizontal size={17} /> Filtrar {hasFilters && <span className={styles.activeFilterCount}>Activo</span>}
              <span className={styles.chevron}>{filtersOpen ? '−' : '+'}</span>
            </button>
          </div>
          {filtersOpen && <form id="movie-filter-options" className={styles.filters} onSubmit={applySearch}>
            <div className={styles.filterHeading}><SlidersHorizontal size={16} /><strong>Filtrar películas</strong>
              {hasFilters && <button type="button" className={styles.resetFilters} onClick={clearFilters}><X size={14} /> Limpiar</button>}
            </div>
            <div className={styles.filterControls}>
              <label className={styles.yearFilter}>Año
                <input type="number" min="1888" max={currentYear + 10} placeholder="Ej. 2024" value={year} onChange={(e) => setYear(e.target.value)} />
              </label>
              <div className={styles.filterColumn}>
                <span className={styles.filterLabel}>Géneros</span>
                <fieldset className={styles.filterGroup} aria-label="Géneros">
                  {genres.length ? genres.map((genre) => (
                    <label key={genre.id} className={styles.checkOption}>
                      <input type="checkbox" checked={selectedGenres.includes(String(genre.id))} onChange={() => toggle(genre.id, selectedGenres, setSelectedGenres)} />
                      <span>{genre.nombre}</span>
                    </label>
                  )) : <span className={styles.filterHint}>Cargando géneros…</span>}
                </fieldset>
              </div>
              <div className={styles.filterColumn}>
                <span className={styles.filterLabel}>Plataformas</span>
                <fieldset className={styles.filterGroup} aria-label="Plataformas">
                  {platforms.length ? platforms.map((platform) => (
                    <label key={platform.id} className={styles.checkOption}>
                      <input type="checkbox" checked={selectedPlatforms.includes(String(platform.id))} onChange={() => toggle(platform.id, selectedPlatforms, setSelectedPlatforms)} />
                      {platform.logoUrl && <img src={platform.logoUrl} alt="" loading="lazy" style={{ width: 18, height: 18, borderRadius: 4, objectFit: 'cover' }} />}
                      <span>{platform.nombre}</span>
                    </label>
                  )) : <span className={styles.filterHint}>Cargando plataformas…</span>}
                </fieldset>
              </div>
            </div>
            <div className={styles.filterActions}><button type="submit" className={styles.applyFilters}>Aplicar filtros</button><span>Podés combinar año, varios géneros y plataformas.</span></div>
          </form>}
        </div>
      </section>

      {!initial && !hasFilters && <MovieCarousel title="Películas en tendencia" items={trending} icon={Flame} />}

      <section className={styles.catalog}>
        <div className={styles.sectionHeader}>
          <div><span className={styles.kicker}>Catálogo</span><h2>{initial ? `Resultados para “${initial}”` : 'Películas'}</h2></div>
          {(initial || hasFilters) && <Link to="/" onClick={() => { setQuery(''); setYear(''); setSelectedGenres([]); setSelectedPlatforms([]); setPage(1); setMovies([]) }} className={styles.clear}>Ver todo <ArrowRight size={16} /></Link>}
        </div>
        {metadataError && <Alert>{metadataError}</Alert>}
        {error && <Alert>{error}</Alert>}
        {loading && page === 1 ? (
          <div className={styles.loadingGrid}>{Array.from({ length: 8 }).map((_, i) => <div className={styles.skeleton} key={i} />)}</div>
        ) : movies.length ? (
          <div className={styles.grid}>{movies.map((movie) => (
            <Link to={`/peliculas/${movie.id}`} key={movie.id} className={styles.movie}>
              <MoviePoster src={movie.posterUrl} title={movie.title} /><strong>{movie.title}</strong>{movie.year && <span>{movie.year}</span>}
            </Link>
          ))}</div>
        ) : !loading ? (
          <div className={styles.empty}><Search size={30} /><h3>No encontramos películas</h3><p>Probá con otro título o modificá los filtros.</p></div>
        ) : null}
        {page < totalPages && !(loading && page === 1) && <div className={styles.loadMoreWrap}><button className={styles.loadMore} onClick={() => setPage((p) => p + 1)} disabled={loading}>{loading ? 'Cargando...' : 'Cargar más'}</button></div>}
      </section>
    </div>
  )
}
