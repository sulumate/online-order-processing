import type {
  CheckoutRequest,
  Order,
  PageResponse,
  ProblemDetails,
  Product,
  Session,
} from './types'

const API_URL = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly fieldErrors: Record<string, string>

  constructor(status: number, problem: ProblemDetails) {
    super(problem.detail ?? problem.title ?? 'Something went wrong')
    this.name = 'ApiError'
    this.status = status
    this.code = problem.code ?? 'REQUEST_FAILED'
    this.fieldErrors = problem.errors ?? {}
  }
}

async function request<T>(path: string, options: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(options.headers)
  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`${API_URL}${path}`, { ...options, headers })
  if (!response.ok) {
    let problem: ProblemDetails
    try {
      problem = (await response.json()) as ProblemDetails
    } catch {
      problem = { detail: `Request failed with status ${response.status}` }
    }
    throw new ApiError(response.status, problem)
  }
  return (await response.json()) as T
}

export const api = {
  products(query = '') {
    const search = new URLSearchParams({ query, size: '24' })
    return request<PageResponse<Product>>(`/api/v1/products?${search}`)
  },

  login(email: string, password: string) {
    return request<Session>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    })
  },

  register(email: string, displayName: string, password: string) {
    return request<Session>('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify({ email, displayName, password }),
    })
  },

  orders(token: string) {
    return request<PageResponse<Order>>('/api/v1/orders?size=30', {}, token)
  },

  checkout(payload: CheckoutRequest, idempotencyKey: string, token: string) {
    return request<Order>(
      '/api/v1/orders',
      {
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body: JSON.stringify(payload),
      },
      token,
    )
  },

  cancelOrder(orderId: string, token: string) {
    return request<Order>(`/api/v1/orders/${orderId}/cancel`, { method: 'POST' }, token)
  },
}
