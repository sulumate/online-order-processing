import { useDeferredValue, useEffect, useMemo, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ArrowRight,
  Boxes,
  Check,
  CircleUserRound,
  DatabaseZap,
  LogOut,
  Menu,
  PackageCheck,
  RefreshCcw,
  Search,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  Workflow,
  X,
} from 'lucide-react'
import { api, ApiError } from './api'
import { AuthDialog } from './components/AuthDialog'
import { CartPanel, type CartLine } from './components/CartPanel'
import { OrderHistory } from './components/OrderHistory'
import { ProductCard } from './components/ProductCard'
import type { CheckoutRequest, Product, Session } from './types'

type View = 'shop' | 'orders'

interface CartEntry {
  product: Product
  quantity: number
}

interface ToastMessage {
  title: string
  detail: string
}

function readStorage<T>(key: string, fallback: T): T {
  try {
    const stored = localStorage.getItem(key)
    return stored ? (JSON.parse(stored) as T) : fallback
  } catch {
    return fallback
  }
}

function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    const friendly: Record<string, string> = {
      PAYMENT_DECLINED: 'The demo payment was declined. Choose Approve and try again.',
      DELIVERY_UNAVAILABLE: 'Delivery is available in Astana, Aktobe and Almaty for this demo.',
      INSUFFICIENT_STOCK: 'Another order used this stock first. Refresh the catalog and try again.',
      INVALID_CREDENTIALS: 'The email or password does not match.',
      RESOURCE_CONFLICT: 'This request conflicts with an earlier checkout. Please retry.',
    }
    return friendly[error.code] ?? error.message
  }
  return error instanceof Error ? error.message : 'Something unexpected happened.'
}

export default function App() {
  const queryClient = useQueryClient()
  const [session, setSession] = useState<Session | undefined>(() =>
    readStorage<Session | undefined>('orderflow.session', undefined),
  )
  const [cart, setCart] = useState<Record<string, CartEntry>>(() =>
    readStorage<Record<string, CartEntry>>('orderflow.cart', {}),
  )
  const [view, setView] = useState<View>('shop')
  const [search, setSearch] = useState('')
  const deferredSearch = useDeferredValue(search.trim())
  const [authOpen, setAuthOpen] = useState(false)
  const [authBusy, setAuthBusy] = useState(false)
  const [authError, setAuthError] = useState<string>()
  const [checkoutError, setCheckoutError] = useState<string>()
  const [checkoutKey, setCheckoutKey] = useState(() => crypto.randomUUID())
  const [toast, setToast] = useState<ToastMessage>()
  const [mobileMenu, setMobileMenu] = useState(false)
  const cartRef = useRef<HTMLDivElement>(null)

  const productsQuery = useQuery({
    queryKey: ['products', deferredSearch],
    queryFn: () => api.products(deferredSearch),
  })
  const ordersQuery = useQuery({
    queryKey: ['orders', session?.user.id],
    queryFn: () => api.orders(session!.accessToken),
    enabled: Boolean(session),
  })

  const checkoutMutation = useMutation({
    mutationFn: (payload: CheckoutRequest) => api.checkout(payload, checkoutKey, session!.accessToken),
    onSuccess: async (order) => {
      setCart({})
      setCheckoutError(undefined)
      setCheckoutKey(crypto.randomUUID())
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['products'] }),
        queryClient.invalidateQueries({ queryKey: ['orders'] }),
      ])
      setView('orders')
      setToast({
        title: `${order.orderNumber} confirmed`,
        detail: 'Payment authorized, stock reserved and delivery scheduled.',
      })
    },
    onError: (error) => setCheckoutError(errorMessage(error)),
  })

  const cancelMutation = useMutation({
    mutationFn: (orderId: string) => api.cancelOrder(orderId, session!.accessToken),
    onSuccess: async (order) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['products'] }),
        queryClient.invalidateQueries({ queryKey: ['orders'] }),
      ])
      setToast({
        title: `${order.orderNumber} cancelled`,
        detail: 'The payment, shipment and reserved stock were compensated.',
      })
    },
    onError: (error) => setToast({ title: 'Cancellation did not finish', detail: errorMessage(error) }),
  })

  useEffect(() => {
    if (session) localStorage.setItem('orderflow.session', JSON.stringify(session))
    else localStorage.removeItem('orderflow.session')
  }, [session])

  useEffect(() => {
    localStorage.setItem('orderflow.cart', JSON.stringify(cart))
  }, [cart])

  useEffect(() => {
    if (!toast) return
    const timeout = window.setTimeout(() => setToast(undefined), 4800)
    return () => window.clearTimeout(timeout)
  }, [toast])

  const cartLines = useMemo<CartLine[]>(() => Object.values(cart), [cart])
  const cartCount = cartLines.reduce((sum, line) => sum + line.quantity, 0)

  function addToCart(product: Product) {
    setCart((current) => {
      const existing = current[product.id]
      return {
        ...current,
        [product.id]: {
          product,
          quantity: Math.min((existing?.quantity ?? 0) + 1, product.stock),
        },
      }
    })
    setCheckoutKey(crypto.randomUUID())
    setCheckoutError(undefined)
  }

  function changeQuantity(productId: string, next: number) {
    setCart((current) => {
      if (next <= 0) {
        const updated = { ...current }
        delete updated[productId]
        return updated
      }
      const entry = current[productId]
      if (!entry) return current
      return { ...current, [productId]: { ...entry, quantity: Math.min(next, entry.product.stock) } }
    })
    setCheckoutKey(crypto.randomUUID())
    setCheckoutError(undefined)
  }

  function clearCart() {
    setCart({})
    setCheckoutKey(crypto.randomUUID())
    setCheckoutError(undefined)
  }

  async function authenticate(action: () => Promise<Session>) {
    setAuthBusy(true)
    setAuthError(undefined)
    try {
      const nextSession = await action()
      setSession(nextSession)
      setAuthOpen(false)
      setToast({ title: `Welcome, ${nextSession.user.displayName}`, detail: 'Your secure session is ready.' })
    } catch (error) {
      setAuthError(errorMessage(error))
    } finally {
      setAuthBusy(false)
    }
  }

  async function login(email: string, password: string) {
    await authenticate(() => api.login(email, password))
  }

  async function register(email: string, displayName: string, password: string) {
    await authenticate(() => api.register(email, displayName, password))
  }

  function logout() {
    setSession(undefined)
    setView('shop')
    queryClient.removeQueries({ queryKey: ['orders'] })
    setToast({ title: 'Signed out', detail: 'Your local session has been removed.' })
  }

  function openOrders() {
    setMobileMenu(false)
    if (!session) {
      setAuthError(undefined)
      setAuthOpen(true)
      return
    }
    setView('orders')
  }

  function openCart() {
    setView('shop')
    setMobileMenu(false)
    window.setTimeout(() => cartRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 0)
  }

  const apiReady = productsQuery.isSuccess
  const products = productsQuery.data?.items ?? []

  return (
    <div className="app-shell">
      <header className="site-header">
        <button className="brand" type="button" onClick={() => setView('shop')} aria-label="OrderFlow home">
          <span className="brand__mark"><Workflow aria-hidden="true" /></span>
          <span><strong>OrderFlow</strong><small>resilient checkout</small></span>
        </button>

        <nav className={`main-nav ${mobileMenu ? 'is-open' : ''}`} aria-label="Main navigation">
          <button className={view === 'shop' ? 'is-active' : ''} type="button" onClick={() => { setView('shop'); setMobileMenu(false) }}>
            Shop
          </button>
          <button className={view === 'orders' ? 'is-active' : ''} type="button" onClick={openOrders}>
            Orders
          </button>
          <a href="http://localhost:8080/swagger-ui/index.html" target="_blank" rel="noreferrer">
            API docs <ArrowRight aria-hidden="true" />
          </a>
        </nav>

        <div className="header-actions">
          <span className={`api-status ${apiReady ? 'is-online' : productsQuery.isError ? 'is-offline' : ''}`}>
            <i /> {apiReady ? 'API online' : productsQuery.isError ? 'API offline' : 'Connecting'}
          </span>
          <button className="cart-button" type="button" onClick={openCart} aria-label={`Open cart with ${cartCount} items`}>
            <ShoppingBag aria-hidden="true" /><span>{cartCount}</span>
          </button>
          {session ? (
            <div className="account-menu">
              <span className="account-avatar">{session.user.displayName.charAt(0).toUpperCase()}</span>
              <span><strong>{session.user.displayName}</strong><small>{session.user.role.toLowerCase()}</small></span>
              <button type="button" onClick={logout} aria-label="Sign out"><LogOut aria-hidden="true" /></button>
            </div>
          ) : (
            <button className="button button--dark header-signin" type="button" onClick={() => { setAuthError(undefined); setAuthOpen(true) }}>
              <CircleUserRound aria-hidden="true" /> Sign in
            </button>
          )}
          <button className="mobile-menu-button" type="button" onClick={() => setMobileMenu((open) => !open)} aria-label="Toggle menu">
            {mobileMenu ? <X aria-hidden="true" /> : <Menu aria-hidden="true" />}
          </button>
        </div>
      </header>

      {view === 'shop' ? (
        <>
          <section className="hero">
            <div className="hero__content">
              <span className="hero__label"><Sparkles aria-hidden="true" /> Student-built, production-minded</span>
              <h1>Every order gets<br /><em>a safe landing.</em></h1>
              <p>
                A complete ordering experience backed by idempotent checkout, locked inventory,
                compensation and an event outbox.
              </p>
              <div className="hero__actions">
                <button className="button button--coral" type="button" onClick={() => document.getElementById('catalog')?.scrollIntoView({ behavior: 'smooth' })}>
                  Explore the catalog <ArrowRight aria-hidden="true" />
                </button>
                <button className="button button--light" type="button" onClick={openOrders}>
                  View my orders
                </button>
              </div>
            </div>
            <div className="hero__system" aria-label="Order processing flow">
              <div className="system-card system-card--order">
                <span><PackageCheck aria-hidden="true" /></span>
                <div><small>Latest checkout</small><strong>Confirmed safely</strong></div>
                <Check aria-hidden="true" />
              </div>
              <div className="system-card system-card--flow">
                <div className="flow-node"><ShoppingBag aria-hidden="true" /><span>Order</span></div>
                <i />
                <div className="flow-node"><ShieldCheck aria-hidden="true" /><span>Pay</span></div>
                <i />
                <div className="flow-node"><Boxes aria-hidden="true" /><span>Ship</span></div>
              </div>
              <div className="system-note">
                <DatabaseZap aria-hidden="true" />
                <span><strong>One request, one result.</strong><small>Concurrent retries reuse the original order.</small></span>
              </div>
              <span className="hero__shape hero__shape--one" />
              <span className="hero__shape hero__shape--two" />
            </div>
          </section>

          <section className="trust-strip" aria-label="Platform capabilities">
            <div><span>01</span><strong>Idempotent retries</strong><small>No accidental duplicate orders</small></div>
            <div><span>02</span><strong>Atomic stock</strong><small>Pessimistic locking under load</small></div>
            <div><span>03</span><strong>Compensation</strong><small>Refund and restore on failure</small></div>
            <div><span>04</span><strong>Outbox events</strong><small>Reliable lifecycle publishing</small></div>
          </section>

          <main className="store" id="catalog">
            <div className="catalog-column">
              <div className="catalog-heading">
                <div>
                  <p className="overline">Curated essentials</p>
                  <h2>Build your everyday setup.</h2>
                  <p>Useful gear for study, work and the spaces in between.</p>
                </div>
                <label className="search-box">
                  <Search aria-hidden="true" />
                  <span className="sr-only">Search products</span>
                  <input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search the catalog" />
                  {search && <button type="button" onClick={() => setSearch('')} aria-label="Clear search"><X aria-hidden="true" /></button>}
                </label>
              </div>

              {productsQuery.isLoading ? (
                <div className="product-grid" aria-label="Loading products">
                  {Array.from({ length: 6 }, (_, index) => <div className="product-skeleton" key={index} />)}
                </div>
              ) : productsQuery.isError ? (
                <div className="catalog-state">
                  <RefreshCcw aria-hidden="true" />
                  <h3>The catalog API is not reachable.</h3>
                  <p>Start the Spring Boot backend on port 8080, then try again.</p>
                  <button className="button button--dark" type="button" onClick={() => productsQuery.refetch()}>Retry connection</button>
                </div>
              ) : products.length === 0 ? (
                <div className="catalog-state">
                  <Search aria-hidden="true" />
                  <h3>No products match “{deferredSearch}”.</h3>
                  <button className="text-button" type="button" onClick={() => setSearch('')}>Clear the search</button>
                </div>
              ) : (
                <div className="product-grid">
                  {products.map((product) => (
                    <ProductCard
                      key={product.id}
                      product={product}
                      inCart={cart[product.id]?.quantity ?? 0}
                      onAdd={addToCart}
                    />
                  ))}
                </div>
              )}
            </div>
            <div ref={cartRef}>
              <CartPanel
                lines={cartLines}
                user={session?.user}
                busy={checkoutMutation.isPending}
                checkoutError={checkoutError}
                onQuantity={changeQuantity}
                onClear={clearCart}
                onAuthenticate={() => { setAuthError(undefined); setAuthOpen(true) }}
                onCheckout={async (request) => { await checkoutMutation.mutateAsync(request).catch(() => undefined) }}
              />
            </div>
          </main>
        </>
      ) : (
        <main className="orders-shell">
          <OrderHistory
            orders={ordersQuery.data?.items ?? []}
            loading={ordersQuery.isLoading}
            cancellingId={cancelMutation.isPending ? cancelMutation.variables : undefined}
            onCancel={(orderId) => cancelMutation.mutate(orderId)}
            onShop={() => setView('shop')}
          />
        </main>
      )}

      <footer className="site-footer">
        <div className="brand brand--footer">
          <span className="brand__mark"><Workflow aria-hidden="true" /></span>
          <span><strong>OrderFlow</strong><small>portfolio project</small></span>
        </div>
        <p>Designed and engineered as a student project with real failure handling.</p>
        <span>Spring Boot · React · PostgreSQL</span>
      </footer>

      <AuthDialog
        open={authOpen}
        busy={authBusy}
        error={authError}
        onClose={() => setAuthOpen(false)}
        onLogin={login}
        onRegister={register}
      />

      {toast && (
        <div className="toast" role="status">
          <span><Check aria-hidden="true" /></span>
          <div><strong>{toast.title}</strong><p>{toast.detail}</p></div>
          <button type="button" onClick={() => setToast(undefined)} aria-label="Dismiss notification"><X aria-hidden="true" /></button>
        </div>
      )}
    </div>
  )
}
