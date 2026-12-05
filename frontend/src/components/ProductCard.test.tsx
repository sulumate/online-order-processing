import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Product } from '../types'
import { ProductCard } from './ProductCard'

const product: Product = {
  id: '10000000-0000-0000-0000-000000000001',
  sku: 'KEYBOARD-PRO',
  name: 'Orbit Mechanical Keyboard',
  description: 'A focused keyboard for study sessions.',
  price: 38_900,
  stock: 2,
  available: true,
}

describe('ProductCard', () => {
  it('adds an available product to the cart', async () => {
    const add = vi.fn()
    render(<ProductCard product={product} inCart={0} onAdd={add} />)

    await userEvent.click(screen.getByRole('button', { name: /add orbit mechanical keyboard/i }))

    expect(add).toHaveBeenCalledWith(product)
    expect(screen.getByText('2 ready')).toBeInTheDocument()
  })

  it('stops adding when every available unit is already in the cart', () => {
    render(<ProductCard product={product} inCart={2} onAdd={vi.fn()} />)

    expect(screen.getByRole('button', { name: /add orbit mechanical keyboard/i })).toBeDisabled()
  })
})
