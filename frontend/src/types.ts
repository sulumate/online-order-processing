export type Role = 'CUSTOMER' | 'ADMIN'

export interface User {
  id: string
  email: string
  displayName: string
  role: Role
  createdAt: string
}

export interface Session {
  accessToken: string
  tokenType: string
  expiresInSeconds: number
  user: User
}

export interface Product {
  id: string
  sku: string
  name: string
  description: string
  price: number
  stock: number
  available: boolean
}

export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface CheckoutItem {
  productId: string
  quantity: number
}

export interface CheckoutRequest {
  items: CheckoutItem[]
  shippingCity: string
  shippingAddress: string
  paymentToken: string
}

export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED'
export type PaymentStatus = 'PENDING' | 'AUTHORIZED' | 'REFUNDED'
export type ShipmentStatus = 'PENDING' | 'SCHEDULED' | 'CANCELLED'

export interface OrderItem {
  productId: string
  sku: string
  productName: string
  unitPrice: number
  quantity: number
  subtotal: number
}

export interface Order {
  id: string
  orderNumber: string
  status: OrderStatus
  total: number
  shippingCity: string
  shippingAddress: string
  paymentStatus: PaymentStatus
  paymentReference?: string
  shipmentStatus: ShipmentStatus
  trackingNumber?: string
  items: OrderItem[]
  createdAt: string
  updatedAt: string
}

export interface ProblemDetails {
  title?: string
  status?: number
  detail?: string
  code?: string
  errors?: Record<string, string>
}
