import { afterEach, describe, expect, it, vi } from 'vitest'
import { api } from './api'

describe('api client', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('sends authentication and the idempotency key during checkout', async () => {
    const response = new Response(JSON.stringify({ id: 'order-1' }), {
      status: 201,
      headers: { 'Content-Type': 'application/json' },
    })
    const fetchMock = vi.fn().mockResolvedValue(response)
    vi.stubGlobal('fetch', fetchMock)

    await api.checkout(
      {
        items: [{ productId: 'product-1', quantity: 1 }],
        shippingCity: 'Astana',
        shippingAddress: '12 Student Avenue',
        paymentToken: 'tok_demo_success',
      },
      'retry-key-123',
      'jwt-token',
    )

    const [, options] = fetchMock.mock.calls[0] as [string, RequestInit]
    const headers = new Headers(options.headers)
    expect(headers.get('Authorization')).toBe('Bearer jwt-token')
    expect(headers.get('Idempotency-Key')).toBe('retry-key-123')
  })

  it('keeps backend problem codes for useful UI errors', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({ code: 'PAYMENT_DECLINED', detail: 'The demo gateway declined this payment' }),
          { status: 422, headers: { 'Content-Type': 'application/problem+json' } },
        ),
      ),
    )

    await expect(api.login('student@example.com', 'password123')).rejects.toMatchObject({
      status: 422,
      code: 'PAYMENT_DECLINED',
      message: 'The demo gateway declined this payment',
    })
  })
})
