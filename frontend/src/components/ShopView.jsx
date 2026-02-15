import { useState, useEffect } from 'react'
import { getShopProducts, shopPurchase } from '../api/client'
import './ShopView.css'

const DEFAULT_ICON = '/mora.png'
const CURRENCY_ICONS = { mora: '/mora.png', primogem: '/primogem.png' }

export default function ShopView({ user, onUserUpdate }) {
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)
  const [buyingId, setBuyingId] = useState(null)
  const [quantities, setQuantities] = useState({})
  const [confirmProduct, setConfirmProduct] = useState(null)

  const mora = user?.mora ?? 0
  const primogems = user?.primogems ?? 0

  useEffect(() => {
    getShopProducts()
      .then((list) => setProducts(Array.isArray(list) ? list : []))
      .catch(() => setProducts([]))
      .finally(() => setLoading(false))
  }, [])

  const setQty = (productId, value) => {
    const n = parseInt(value, 10)
    setQuantities((prev) => ({ ...prev, [productId]: isNaN(n) || n < 1 ? 1 : n }))
  }

  const getQty = (productId) => quantities[productId] ?? 1

  const isPrimogemProduct = (p) => (p.pricePrimogems ?? 0) > 0
  const getTotalCost = (p, qty) => (isPrimogemProduct(p) ? (p.pricePrimogems ?? 0) * qty : (p.priceMora ?? 0) * qty)
  const canAffordProduct = (p, qty) => {
    const cost = getTotalCost(p, qty)
    return isPrimogemProduct(p) ? cost <= primogems : cost <= mora
  }

  const handleBuyClick = (product) => {
    const qty = getQty(product.id)
    if (qty < 1) {
      setMessage('请选择购买数量')
      return
    }
    const totalCost = getTotalCost(product, qty)
    if (!canAffordProduct(product, qty)) {
      setMessage(isPrimogemProduct(product) ? '原石不足' : '摩拉不足')
      return
    }
    setMessage(null)
    setConfirmProduct({ product, qty, totalCost })
  }

  const handleConfirmBuy = () => {
    if (!confirmProduct) return
    const { product, qty } = confirmProduct
    setConfirmProduct(null)
    setBuyingId(product.id)
    shopPurchase(product.id, qty)
      .then(() => {
        setMessage('购买成功')
        onUserUpdate?.()
      })
      .catch((e) => setMessage(e.message || '购买失败'))
      .finally(() => setBuyingId(null))
  }

  if (loading) {
    return (
      <div className="shop-view">
        <h2 className="shop-title">商店</h2>
        <p className="shop-loading">加载中…</p>
      </div>
    )
  }

  return (
    <div className="shop-view">
      <h2 className="shop-title">商店</h2>
      <div className="shop-currency">
        <span className="shop-currency-item">
          <img src={CURRENCY_ICONS.mora} alt="摩拉" className="shop-currency-icon" />
          <strong>{mora.toLocaleString()}</strong>
          <span className="shop-currency-name">摩拉</span>
        </span>
        <span className="shop-currency-item">
          <img src={CURRENCY_ICONS.primogem} alt="原石" className="shop-currency-icon" />
          <strong>{primogems.toLocaleString()}</strong>
          <span className="shop-currency-name">原石</span>
        </span>
      </div>
      <div className="shop-list">
        {products.length === 0 ? (
          <p className="shop-empty">暂无商品</p>
        ) : (
          products.map((p) => {
            const qty = getQty(p.id)
            const totalCost = getTotalCost(p, qty)
            const canAfford = canAffordProduct(p, qty)
            const usePrimogems = isPrimogemProduct(p)
            return (
              <div key={p.id} className="shop-item">
                <img
                  className="shop-item-icon"
                  src={p.iconPath || DEFAULT_ICON}
                  alt={p.name}
                  onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
                />
                <div className="shop-item-info">
                  <span className="shop-item-name">
                    {(p.quantityPerPurchase ?? 1)} 个 {p.name}
                  </span>
                  <span className="shop-item-price">
                    <img src={usePrimogems ? CURRENCY_ICONS.primogem : CURRENCY_ICONS.mora} alt={usePrimogems ? '原石' : '摩拉'} className="shop-price-icon" />
                    {usePrimogems ? (p.pricePrimogems ?? 0) + ' 原石/份' : (p.priceMora ?? 0) + ' 摩拉/份'}
                  </span>
                </div>
                <div className="shop-item-buy">
                  <label className="shop-qty-label">数量</label>
                  <input
                    type="number"
                    min={1}
                    value={qty}
                    onChange={(e) => setQty(p.id, e.target.value)}
                    className="shop-qty-input"
                  />
                  <button
                    type="button"
                    className="btn-primary shop-buy-btn"
                    onClick={() => handleBuyClick(p)}
                    disabled={buyingId != null || !canAfford}
                  >
                    {buyingId === p.id ? '购买中…' : (
                      <>
                        <img src={usePrimogems ? CURRENCY_ICONS.primogem : CURRENCY_ICONS.mora} alt="" className="shop-buy-icon" />
                        购买（共 {totalCost} {usePrimogems ? '原石' : '摩拉'}）
                      </>
                    )}
                  </button>
                </div>
              </div>
            )
          })
        )}
      </div>
      {message && <p className="shop-message">{message}</p>}

      {confirmProduct && (
        <div className="shop-confirm-overlay" onClick={() => setConfirmProduct(null)} role="dialog" aria-modal="true" aria-labelledby="shop-confirm-title">
          <div className="shop-confirm-modal" onClick={(e) => e.stopPropagation()}>
            <h3 id="shop-confirm-title" className="shop-confirm-title">确认购买</h3>
            <div className="shop-confirm-body">
              <img
                className="shop-confirm-icon"
                src={confirmProduct.product.iconPath || DEFAULT_ICON}
                alt={confirmProduct.product.name}
                onError={(e) => { e.target.onerror = null; e.target.src = DEFAULT_ICON }}
              />
              <div className="shop-confirm-info">
                <p className="shop-confirm-name">{confirmProduct.product.name}</p>
                <p className="shop-confirm-qty">数量：{confirmProduct.qty} 份（每份 {(confirmProduct.product.quantityPerPurchase ?? 1)} 个）</p>
                <p className="shop-confirm-total">
                  {isPrimogemProduct(confirmProduct.product) ? (
                    <>
                      <img src={CURRENCY_ICONS.primogem} alt="原石" className="shop-confirm-currency-icon" />
                      共 {confirmProduct.totalCost} 原石
                    </>
                  ) : (
                    <>
                      <img src={CURRENCY_ICONS.mora} alt="摩拉" className="shop-confirm-currency-icon" />
                      共 {confirmProduct.totalCost} 摩拉
                    </>
                  )}
                </p>
              </div>
            </div>
            <div className="shop-confirm-actions">
              <button type="button" className="btn-sm shop-confirm-cancel" onClick={() => setConfirmProduct(null)}>取消</button>
              <button type="button" className="btn-primary shop-confirm-ok" onClick={handleConfirmBuy} disabled={buyingId != null}>
                {buyingId === confirmProduct?.product?.id ? '购买中…' : '确认购买'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
