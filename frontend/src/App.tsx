import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'

type Product = {
  id: string
  name: string
  unit: string
}
type BasketLine = {
  productId: string
  packSize: number
  packCount: number
  subtotalPaise: number
}

type StoreResult = {
  storeName: string
  canFulfil: boolean
  subtotalPaise: number | null
  deliveryPaise: number | null
  totalPaise: number | null
  unfulfilledProducts: string[]
  lines: BasketLine[]

}

function rupees(paise: number | null) {
  return paise === null ? '—' : `₹${(paise / 100).toFixed(2)}`
}

export default function App() {
  const [products, setProducts] = useState<Product[]>([])
  const [quantities, setQuantities] = useState<Record<string, string>>({})
  const [results, setResults] = useState<StoreResult[]>([])
  const [error, setError] = useState('')
  const [comparing, setComparing] = useState(false)

  useEffect(() => {
    async function loadProducts() {
      try {
        const response = await fetch('/api/products')
        if (!response.ok) throw new Error()
        setProducts(await response.json())
      } catch {
        setError('Could not load products. Check that Spring Boot is running.')
      }
    }

    void loadProducts()
  }, [])

  async function compareStores(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setResults([])

    const items = products
      .map(({ id }) => ({
        productId: id,
        quantity: Number(quantities[id] ?? 0),
      }))
      .filter(({ quantity }) => quantity > 0)

    if (items.length === 0) {
      setError('Enter a quantity for at least one product.')
      return
    }

    setComparing(true)
    try {
      const response = await fetch('/api/comparisons/basket', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ items }),
      })
      if (!response.ok) throw new Error(`HTTP ${response.status}`)
      setResults(await response.json())
    } catch (failure) {
      const detail = failure instanceof Error ? ` (${failure.message})` : ''
      setError(`Could not compare the basket${detail}.`)
    } finally {
      setComparing(false)
    }
  }

  return (
    <main style={{ maxWidth: 640, margin: '2rem auto', padding: '0 1rem' }}>
      <h1>BasketWise</h1>
      <form onSubmit={compareStores}>
        {products.map((product) => (
          <p key={product.id}>
            <label>
              {product.name} ({product.unit}){' '}
              <input
                type="number"
                min="0"
                step="1"
                value={quantities[product.id] ?? ''}
                onChange={(event) => {
                  const value = event.currentTarget.value
                  setQuantities((previous) => ({
                    ...previous,
                    [product.id]: value,
                  }))
                }}
              />
            </label>
          </p>
        ))}
        <button disabled={products.length === 0 || comparing}>
          {comparing ? 'Comparing…' : 'Compare stores'}
        </button>
      </form>

      {error && <p role="alert">{error}</p>}

      {results.map((store) => (
        <section key={store.storeName}>
          <h2>{store.storeName}</h2>
          {store.canFulfil ? (
            <>
  <p>
    Items {rupees(store.subtotalPaise)} + delivery{' '}
    {rupees(store.deliveryPaise)} = <strong>{rupees(store.totalPaise)}</strong>
  </p>

  <ul>
    {store.lines.map((line, index) => {
      const product = products.find(({ id }) => id === line.productId)

      return (
        <li key={`${line.productId}-${line.packSize}-${index}`}>
          {product?.name ?? line.productId} · {line.packCount} ×{' '}
          {line.packSize} {product?.unit} · {rupees(line.subtotalPaise)}
        </li>
      )
    })}
  </ul>
</>
          ) : (
            <p>
              Unable to fulfil:{' '}
              {store.unfulfilledProducts
                .map((id) => products.find((product) => product.id === id)?.name ?? id)
                .join(', ')}
            </p>
          )}
        </section>
      ))}
    </main>
  )
}