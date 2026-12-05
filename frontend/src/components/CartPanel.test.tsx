import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Product, User } from '../types'
import { CartPanel } from './CartPanel'

const product: Product = {
  id: '10000000-0000-0000-0000-000000000002',
  sku: 'MOUSE-AIR',
  name: 'Nimbus Wireless Mouse',
  description: 'A quiet mouse.',
  price: 16_900,
  stock: 12,
  available: true,
}

const user: User = {
  id: '20000000-0000-0000-0000-000000000001',
  email: 'student@orderflow.dev',
  displayName: 'Student Demo',
  role: 'CUSTOMER',
  createdAt: '2026-12-06T00:00:00Z',
}

describe('CartPanel', () => {
  it('asks a guest to sign in before checkout', async () => {
    const authenticate = vi.fn()
    render(
      <CartPanel
        lines={[{ product, quantity: 1 }]}
        busy={false}
        onQuantity={vi.fn()}
        onClear={vi.fn()}
        onAuthenticate={authenticate}
        onCheckout={vi.fn()}
      />,
    )

    await userEvent.click(screen.getByRole('button', { name: /sign in to checkout/i }))

    expect(authenticate).toHaveBeenCalledOnce()
  })

  it('submits the chosen delivery and safe demo payment token', async () => {
    const checkout = vi.fn().mockResolvedValue(undefined)
    render(
      <CartPanel
        lines={[{ product, quantity: 2 }]}
        user={user}
        busy={false}
        onQuantity={vi.fn()}
        onClear={vi.fn()}
        onAuthenticate={vi.fn()}
        onCheckout={checkout}
      />,
    )

    await userEvent.selectOptions(screen.getByLabelText('City'), 'Aktobe')
    await userEvent.click(screen.getByRole('button', { name: /place demo order/i }))

    expect(checkout).toHaveBeenCalledWith({
      items: [{ productId: product.id, quantity: 2 }],
      shippingCity: 'Aktobe',
      shippingAddress: '12 Student Avenue, apartment 8',
      paymentToken: 'tok_demo_success',
    })
  })
})
