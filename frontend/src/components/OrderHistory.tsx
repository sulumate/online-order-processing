import {
  ArrowLeft,
  CheckCircle2,
  Clock3,
  LoaderCircle,
  MapPin,
  PackageCheck,
  ReceiptText,
  RotateCcw,
  Truck,
} from 'lucide-react'
import { dateTime, money } from '../format'
import type { Order } from '../types'

interface OrderHistoryProps {
  orders: Order[]
  loading: boolean
  cancellingId?: string
  onCancel: (orderId: string) => void
  onShop: () => void
}

export function OrderHistory({ orders, loading, cancellingId, onCancel, onShop }: OrderHistoryProps) {
  if (loading) {
    return (
      <div className="orders-state">
        <LoaderCircle className="spin" aria-hidden="true" />
        <h2>Loading your orders…</h2>
      </div>
    )
  }

  if (orders.length === 0) {
    return (
      <div className="orders-state">
        <div className="orders-state__icon"><ReceiptText aria-hidden="true" /></div>
        <p className="overline">Order history</p>
        <h2>Nothing here yet.</h2>
        <p>Your first confirmed checkout will appear here with payment and delivery status.</p>
        <button className="button button--dark" type="button" onClick={onShop}>
          <ArrowLeft aria-hidden="true" /> Browse the catalog
        </button>
      </div>
    )
  }

  return (
    <section className="orders-page" aria-labelledby="orders-title">
      <div className="orders-page__header">
        <div>
          <p className="overline">Your activity</p>
          <h1 id="orders-title">Order history</h1>
          <p>Every checkout, payment state and delivery reference in one place.</p>
        </div>
        <button className="button button--light" type="button" onClick={onShop}>
          <ArrowLeft aria-hidden="true" /> Continue shopping
        </button>
      </div>

      <div className="orders-list">
        {orders.map((order) => {
          const cancelled = order.status === 'CANCELLED'
          return (
            <article className="order-card" key={order.id}>
              <div className="order-card__top">
                <div>
                  <span className={`order-status order-status--${order.status.toLowerCase()}`}>
                    {cancelled ? <RotateCcw aria-hidden="true" /> : <CheckCircle2 aria-hidden="true" />}
                    {cancelled ? 'Cancelled & restored' : 'Confirmed'}
                  </span>
                  <h2>{order.orderNumber}</h2>
                  <time dateTime={order.createdAt}>{dateTime.format(new Date(order.createdAt))}</time>
                </div>
                <strong className="order-card__total">{money.format(order.total)}</strong>
              </div>

              <div className="order-progress" aria-label="Order progress">
                <div className="order-progress__step is-done">
                  <span><ReceiptText aria-hidden="true" /></span>
                  <div><strong>Order saved</strong><small>Atomic transaction</small></div>
                </div>
                <i />
                <div className={`order-progress__step ${cancelled ? 'is-cancelled' : 'is-done'}`}>
                  <span>{cancelled ? <RotateCcw aria-hidden="true" /> : <PackageCheck aria-hidden="true" />}</span>
                  <div>
                    <strong>{cancelled ? 'Payment refunded' : 'Payment authorized'}</strong>
                    <small>{order.paymentReference ?? 'Demo gateway'}</small>
                  </div>
                </div>
                <i />
                <div className={`order-progress__step ${cancelled ? 'is-cancelled' : 'is-done'}`}>
                  <span><Truck aria-hidden="true" /></span>
                  <div>
                    <strong>{cancelled ? 'Delivery cancelled' : 'Delivery scheduled'}</strong>
                    <small>{order.trackingNumber ?? order.shippingCity}</small>
                  </div>
                </div>
              </div>

              <div className="order-card__body">
                <div className="order-items">
                  {order.items.map((item) => (
                    <div className="order-item" key={`${order.id}-${item.productId}`}>
                      <span>{item.quantity}×</span>
                      <div><strong>{item.productName}</strong><small>{item.sku}</small></div>
                      <strong>{money.format(item.subtotal)}</strong>
                    </div>
                  ))}
                </div>
                <div className="delivery-address">
                  <MapPin aria-hidden="true" />
                  <div><strong>{order.shippingCity}</strong><span>{order.shippingAddress}</span></div>
                </div>
              </div>

              <div className="order-card__footer">
                <span><Clock3 aria-hidden="true" /> Updated {dateTime.format(new Date(order.updatedAt))}</span>
                {!cancelled && (
                  <button
                    className="button button--danger-light"
                    type="button"
                    onClick={() => onCancel(order.id)}
                    disabled={cancellingId === order.id}
                  >
                    {cancellingId === order.id ? <LoaderCircle className="spin" aria-hidden="true" /> : <RotateCcw aria-hidden="true" />}
                    {cancellingId === order.id ? 'Cancelling…' : 'Cancel & restore stock'}
                  </button>
                )}
              </div>
            </article>
          )
        })}
      </div>
    </section>
  )
}
