import {
  BriefcaseBusiness,
  Cable,
  Headphones,
  Keyboard,
  LampDesk,
  MousePointer2,
  PackageOpen,
  type LucideIcon,
} from 'lucide-react'

const visuals: Array<[string, LucideIcon, string]> = [
  ['KEYBOARD', Keyboard, 'violet'],
  ['MOUSE', MousePointer2, 'blue'],
  ['HEADSET', Headphones, 'orange'],
  ['LAMP', LampDesk, 'yellow'],
  ['SLEEVE', BriefcaseBusiness, 'green'],
  ['HUB', Cable, 'pink'],
]

interface ProductVisualProps {
  sku: string
  compact?: boolean
}

export function ProductVisual({ sku, compact = false }: ProductVisualProps) {
  const [, Icon, tone] = visuals.find(([prefix]) => sku.includes(prefix)) ?? [
    '',
    PackageOpen,
    'blue',
  ]

  return (
    <div className={`product-visual product-visual--${tone} ${compact ? 'product-visual--compact' : ''}`}>
      <span className="product-visual__orb" />
      <Icon aria-hidden="true" strokeWidth={1.55} />
      {!compact && <span className="product-visual__sku">{sku}</span>}
    </div>
  )
}
