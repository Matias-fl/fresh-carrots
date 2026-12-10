import { averageFromDistribution, buildRatingDistribution, RATING_STEPS } from './ratings'

describe('ratings', () => {
  it('tiene los 10 pasos de media estrella entre 0.5 y 5', () => {
    expect(RATING_STEPS).toEqual([0.5, 1, 1.5, 2, 2.5, 3, 3.5, 4, 4.5, 5])
  })

  it('normaliza las claves "1.0" que serializa Jackson y completa con ceros', () => {
    const distribution = buildRatingDistribution({ '1.0': 2, '4.5': 1 })
    expect(distribution).toHaveLength(10)
    expect(distribution.find((d) => d.rating === 1).count).toBe(2)
    expect(distribution.find((d) => d.rating === 4.5).count).toBe(1)
    expect(distribution.find((d) => d.rating === 3).count).toBe(0)
  })

  it('calcula el promedio ponderado o null si no hay valoraciones', () => {
    expect(averageFromDistribution(buildRatingDistribution({ '1.0': 1, '5.0': 1 }))).toBe(3)
    expect(averageFromDistribution(buildRatingDistribution({}))).toBeNull()
  })
})
