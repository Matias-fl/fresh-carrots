import { useRef, useEffect, useMemo } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { MoviePoster } from './MoviePoster'
import styles from '../../styles/MovieCarousel.module.css'

const MIN_ITEMS_PARA_LOOP = 10

export function MovieCarousel({ title, items = [], icon: Icon }) {
  const scrollRef = useRef(null)
  const pausedRef = useRef(false)

  const isLooping = items.length > MIN_ITEMS_PARA_LOOP

  const doubledItems = useMemo(
      () => (isLooping ? [...items, ...items] : items),
      [items, isLooping]
  )

  const scroll = (direction) => {
    const el = scrollRef.current
    if (!el) return
    el.scrollBy({ left: direction * el.clientWidth * 0.75, behavior: 'smooth' })
  }

  useEffect(() => {
    const el = scrollRef.current
    if (!el || !isLooping) return

    const PX_POR_SEGUNDO = 30
    let animationId = null
    let running = false
    let ultimoFrame = null
    let resto = 0
    let halfWidth = 0

    const medir = () => { halfWidth = el.scrollWidth / 2 }
    medir()
    window.addEventListener('resize', medir)

    const step = (ahora) => {
      if (ultimoFrame === null) ultimoFrame = ahora
      const segundos = Math.min((ahora - ultimoFrame) / 1000, 0.1)
      ultimoFrame = ahora

      if (!pausedRef.current) {
        resto += PX_POR_SEGUNDO * segundos
        const px = Math.floor(resto)
        if (px > 0) {
          resto -= px
          el.scrollLeft += px
          if (halfWidth > 0 && el.scrollLeft >= halfWidth) el.scrollLeft -= halfWidth
        }
      }

      animationId = requestAnimationFrame(step)
    }

    const start = () => {
      if (running) return
      running = true
      ultimoFrame = null
      resto = 0
      animationId = requestAnimationFrame(step)
    }

    const stop = () => {
      running = false
      if (animationId !== null) cancelAnimationFrame(animationId)
      animationId = null
    }

    const observer = new IntersectionObserver(([entry]) => {
      if (entry.isIntersecting) start()
      else stop()
    })
    observer.observe(el)

    return () => {
      stop()
      observer.disconnect()
      window.removeEventListener('resize', medir)
    }
  }, [isLooping])

  if (items.length === 0) return null

  return (
      <section
          className={styles.carousel}
          onMouseEnter={() => { pausedRef.current = true }}
          onMouseLeave={() => { pausedRef.current = false }}
      >
        <div className={styles.carouselHeader}>
          <h2>
            {Icon && <Icon size={18} />}
            {title}
          </h2>
        </div>

        <div className={styles.carouselBody}>
          <button className={`${styles.navBtn} ${styles.navLeft}`} onClick={() => scroll(-1)} aria-label="Anterior">
            <ChevronLeft size={28} />
          </button>

          <div ref={scrollRef} className={styles.scrollContainer}>
            <div className={styles.scrollRow}>
              {doubledItems.map((item, index) => (
                  <Link
                      key={`${item.id}-${index}`}
                      to={`/peliculas/${item.id}`}
                      className={styles.card}
                  >
                    <MoviePoster src={item.posterUrl} title={item.titulo} />
                    <span className={styles.cardTitle}>{item.titulo}</span>
                    {item.anio && <span className={styles.cardYear}>{item.anio}</span>}
                  </Link>
              ))}
            </div>
          </div>

          <button className={`${styles.navBtn} ${styles.navRight}`} onClick={() => scroll(1)} aria-label="Siguiente">
            <ChevronRight size={28} />
          </button>
        </div>
      </section>
  )
}