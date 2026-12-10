import { Star } from 'lucide-react'

const halfStyle = {
  position: 'absolute', top: 0, width: '50%', height: '100%',
  background: 'none', border: 'none', padding: 0, cursor: 'pointer',
}

export function StarRating({
                             rating = 0,
                             onRate = null,
                             maxStars = 5,
                             size = 20,
                             gap = 4,
                             filledColor = '#ffca28',
                             emptyColor = '#374151',
                           }) {
  const interactive = typeof onRate === 'function'

  return (
      <div style={{ display: 'flex', gap }}>
        {Array.from({ length: maxStars }).map((_, index) => {
          const fill = rating >= index + 1 ? 100 : rating >= index + 0.5 ? 50 : 0

          return (
              <span key={index} style={{ position: 'relative', display: 'inline-block', width: size, height: size }}>
                <Star size={size} color={emptyColor} style={{ display: 'block' }} />

                <Star
                    size={size}
                    color={filledColor}
                    fill={filledColor}
                    style={{ position: 'absolute', top: 0, left: 0, clipPath: `inset(0 ${100 - fill}% 0 0)` }}
                />

                {interactive && (
                    <>
                      <button type="button" aria-label={`${index + 0.5} estrellas`} onClick={() => onRate(index + 0.5)} style={{ ...halfStyle, left: 0 }} />
                      <button type="button" aria-label={`${index + 1} estrellas`} onClick={() => onRate(index + 1)} style={{ ...halfStyle, right: 0 }} />
                    </>
                )}
          </span>
          )
        })}
      </div>
  )
}