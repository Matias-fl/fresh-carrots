import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { StarRating } from './StarRating'

describe('StarRating', () => {
  it('permite elegir medias estrellas', async () => {
    const onRate = vi.fn()
    render(<StarRating rating={0} onRate={onRate} />)

    await userEvent.click(screen.getByRole('button', { name: '3.5 estrellas' }))
    await userEvent.click(screen.getByRole('button', { name: '5 estrellas' }))

    expect(onRate).toHaveBeenNthCalledWith(1, 3.5)
    expect(onRate).toHaveBeenNthCalledWith(2, 5)
  })

  it('es de solo lectura si no recibe onRate', () => {
    render(<StarRating rating={4} />)
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })
})
