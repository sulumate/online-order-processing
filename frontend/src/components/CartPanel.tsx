import { useState, type FormEvent } from 'react'
import {
  ArrowRight,
  Check,
  CreditCard,
  LoaderCircle,
  LockKeyhole,
  MapPin,
  Minus,
  Plus,
  ShieldCheck,
  ShoppingBag,
  Trash2,
} from 'lucide-react'
import { money } from '../format'
import type { CheckoutRequest, Product, User } from '../types'
import { ProductVisual } from './ProductVisual'

export interface CartLine {
  product: Product
  quantity: number
}

interface CartPanelProps {
  lines: CartLine[]
  user?: User
  busy: boolean
  checkoutError?: string
  onQuantity: (productId: string, next: number) => void
  onClear: () => void
  onAuthenticate: () => void
  onCheckout: (request: CheckoutRequest) => Promise<void>
}

export function CartPanel({
  lines,
  user,
  busy,
  checkoutError,
  onQuantity,
  onClear,
  onAuthenticate,
  onCheckout,
}: CartPanelProps) {
  const [city, setCity] = useState('Astana')
  const [address, setAddress] = useState('12 Student Avenue, apartment 8')
  const [paymentScenario, setPaymentScenario] = useState<'success' | 'declined'>('success')
  const itemCount = lines.reduce((total, line) => total + line.quantity, 0)
  const total = lines.reduce((sum, line) => sum + line.product.price * line.quantity, 0)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!user) {
      onAuthenticate()
      return
    }
    await onCheckout({
      items: lines.map((line) => ({ productId: line.product.id, quantity: line.quantity })),
      shippingCity: city,
      shippingAddress: address,
      paymentToken: paymentScenario === 'success' ? 'tok_demo_success' : 'tok_demo_declined',
    })
  }

  return (
    <aside className="cart-panel" aria-label="Shopping cart">
      <div className="cart-panel__heading">
        <div>
          <p className="overline">Current order</p>
          <h2>Your cart <span>{itemCount}</span></h2>
        </div>
        {lines.length > 0 && (
          <button className="text-button" type="button" onClick={onClear}>
            Clear
          </button>
        )}
      </div>

      {lines.length === 0 ? (
        <div className="cart-empty">
          <div className="cart-empty__icon"><ShoppingBag aria-hidden="true" /></div>
          <h3>Start with one good pick</h3>
          <p>Your cart is waiting. Products stay here while you explore.</p>
        </div>
      ) : (
        <form className="checkout-form" onSubmit={submit}>
          <div className="cart-lines">
            {lines.map(({ product, quantity }) => (
              <div className="cart-line" key={product.id}>
                <ProductVisual sku={product.sku} compact />
                <div className="cart-line__content">
                  <strong>{product.name}</strong>
                  <span>{money.format(product.price)}</span>
                  <div className="quantity">
                    <button
                      type="button"
                      onClick={() => onQuantity(product.id, quantity - 1)}
                      aria-label={`Decrease ${product.name}`}
                    >
                      {quantity === 1 ? <Trash2 aria-hidden="true" /> : <Minus aria-hidden="true" />}
                    </button>
                    <span aria-label={`${quantity} in cart`}>{quantity}</span>
                    <button
                      type="button"
                      onClick={() => onQuantity(product.id, quantity + 1)}
                      disabled={quantity >= product.stock}
                      aria-label={`Increase ${product.name}`}
                    >
                      <Plus aria-hidden="true" />
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <div className="checkout-divider" />

          <div className="checkout-section">
            <div className="checkout-section__title">
              <MapPin aria-hidden="true" />
              <span>Delivery</span>
            </div>
            <div className="field-row">
              <label>
                <span>City</span>
                <select value={city} onChange={(event) => setCity(event.target.value)}>
                  <option>Astana</option>
                  <option>Aktobe</option>
                  <option>Almaty</option>
                  <option>Karaganda (failure demo)</option>
                </select>
              </label>
              <label className="field-row__wide">
                <span>Address</span>
                <input
                  value={address}
                  onChange={(event) => setAddress(event.target.value)}
                  minLength={8}
                  maxLength={240}
                  required
                />
              </label>
            </div>
          </div>

          <div className="checkout-section">
            <div className="checkout-section__title">
              <CreditCard aria-hidden="true" />
              <span>Demo payment</span>
            </div>
            <div className="payment-choice">
              <label className={paymentScenario === 'success' ? 'is-selected' : ''}>
                <input
                  type="radio"
                  name="payment"
                  value="success"
                  checked={paymentScenario === 'success'}
                  onChange={() => setPaymentScenario('success')}
                />
                <span className="payment-choice__check"><Check aria-hidden="true" /></span>
                Approve
              </label>
              <label className={paymentScenario === 'declined' ? 'is-selected' : ''}>
                <input
                  type="radio"
                  name="payment"
                  value="declined"
                  checked={paymentScenario === 'declined'}
                  onChange={() => setPaymentScenario('declined')}
                />
                <span className="payment-choice__check"><Check aria-hidden="true" /></span>
                Simulate decline
              </label>
            </div>
          </div>

          {checkoutError && <p className="form-error" role="alert">{checkoutError}</p>}

          <div className="cart-summary">
            <span>Total</span>
            <strong>{money.format(total)}</strong>
          </div>
          <button className="button button--coral button--wide" type="submit" disabled={busy}>
            {busy ? <LoaderCircle className="spin" aria-hidden="true" /> : user ? <LockKeyhole aria-hidden="true" /> : <ArrowRight aria-hidden="true" />}
            {busy ? 'Processing safely…' : user ? 'Place demo order' : 'Sign in to checkout'}
          </button>
          <p className="checkout-note">
            <ShieldCheck aria-hidden="true" />
            No real card or payment is used in this portfolio demo.
          </p>
        </form>
      )}
    </aside>
  )
}
