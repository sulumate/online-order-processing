import { ArrowUpRight, Plus } from 'lucide-react'
import { money } from '../format'
import type { Product } from '../types'
import { ProductVisual } from './ProductVisual'

interface ProductCardProps {
  product: Product
  inCart: number
  onAdd: (product: Product) => void
}

export function ProductCard({ product, inCart, onAdd }: ProductCardProps) {
  const canAdd = product.available && inCart < product.stock

  return (
    <article className="product-card">
      <ProductVisual sku={product.sku} />
      <div className="product-card__body">
        <div className="product-card__eyebrow">
          <span>{product.sku}</span>
          <span className={product.available ? 'stock stock--ready' : 'stock stock--empty'}>
            {product.available ? `${product.stock} ready` : 'Sold out'}
          </span>
        </div>
        <h3>{product.name}</h3>
        <p>{product.description}</p>
        <div className="product-card__footer">
          <strong>{money.format(product.price)}</strong>
          <button
            className="icon-button icon-button--add"
            type="button"
            onClick={() => onAdd(product)}
            disabled={!canAdd}
            aria-label={`Add ${product.name} to cart`}
          >
            {canAdd ? <Plus aria-hidden="true" /> : <ArrowUpRight aria-hidden="true" />}
          </button>
        </div>
      </div>
    </article>
  )
}
