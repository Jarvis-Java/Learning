import { useCallback, useEffect, useMemo, useState } from 'react';
import { MapPin, Search, Store, ShoppingBag, Truck, ShieldCheck, LayoutDashboard, LogIn, LogOut, RefreshCw, X } from 'lucide-react';
import { getNearbyStores, getStoreProducts, type StoreProduct } from './api/client';
import { apiRequest } from './api/gateway';
import { completeLogin, identity, login, logout, type IdentityClaims } from './auth/oidc';
import { roleDescriptions } from './features/role/roleCatalog';
import type { UserRole, NearbyStore } from './types';
import { filterStores } from './features/stores/storeSearch';

const roles: UserRole[] = ['CUSTOMER', 'MERCHANT_OWNER', 'STORE_OPERATOR', 'DELIVERY_PARTNER', 'SUPPORT', 'PLATFORM_ADMIN', 'FINANCE_AUDITOR'];
const DEFAULT_LAT = 18.5590;
const DEFAULT_LON = 73.8070;
const roleFromClaim = (role: string): UserRole | null => roles.includes(role as UserRole) ? role as UserRole : role === 'SUPPORT_AGENT' ? 'SUPPORT' : null;
type CartLine = { product: StoreProduct; quantity: number };
type CheckoutResponse = { order: { id: string; status: string; totalAmount: number }; result: string };

export default function App() {
  const [claims, setClaims] = useState<IdentityClaims | null>(() => identity());
  const [stores, setStores] = useState<NearbyStore[]>([]);
  const [products, setProducts] = useState<StoreProduct[]>([]);
  const [cart, setCart] = useState<CartLine[]>([]);
  const [checkoutBusy, setCheckoutBusy] = useState(false);
  const [deliveryLat, setDeliveryLat] = useState('18.5590');
  const [deliveryLon, setDeliveryLon] = useState('73.8070');
  const [orderNotice, setOrderNotice] = useState('');
  const [selectedStore, setSelectedStore] = useState<NearbyStore | null>(null);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('Sign in to discover live stores and catalogues.');

  const refreshStores = useCallback(async () => {
    if (!identity()) { setStores([]); return; }
    setLoading(true); setError('');
    try {
      const result = await getNearbyStores(DEFAULT_LAT, DEFAULT_LON, 8);
      setStores(result);
      setNotice(`${result.length} nearby stores loaded from NeighbourLink services.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to load stores.');
    } finally { setLoading(false); }
  }, []);

  useEffect(() => {
    let alive = true;
    completeLogin().then(() => {
      if (!alive) return;
      const current = identity(); setClaims(current);
      if (current) void refreshStores();
    }).catch(e => setError(e instanceof Error ? e.message : 'Sign-in failed.'));
    return () => { alive = false; };
  }, [refreshStores]);

  const visibleStores = useMemo(() => filterStores(stores, query), [stores, query]);

  async function openStore(store: NearbyStore) {
    if (selectedStore && selectedStore.id !== store.id && cart.length) { setCart([]); setOrderNotice('Cart cleared because you switched to a different store.'); }
    setSelectedStore(store); setProducts([]); setError('');
    try { setProducts(await getStoreProducts(store.id)); }
    catch (e) { setError(e instanceof Error ? e.message : 'Unable to load this store catalogue.'); }
  }

  function addToCart(product: StoreProduct) {
    setCart(current => {
      const existing = current.find(line => line.product.id === product.id);
      return existing
        ? current.map(line => line.product.id === product.id ? { ...line, quantity: line.quantity + 1 } : line)
        : [...current, { product, quantity: 1 }];
    });
    setOrderNotice('');
  }

  function changeQuantity(productId: string, quantity: number) {
    setCart(current => quantity <= 0 ? current.filter(line => line.product.id !== productId)
      : current.map(line => line.product.id === productId ? { ...line, quantity } : line));
  }

  async function checkout() {
    if (!selectedStore || !claims?.sub || !claims.tenant_id || cart.length === 0) {
      setError('A customer identity, tenant membership and at least one cart item are required.');
      return;
    }
    const lat = Number(deliveryLat); const lon = Number(deliveryLon);
    if (!Number.isFinite(lat) || lat < -90 || lat > 90 || !Number.isFinite(lon) || lon < -180 || lon > 180) {
      setError('Enter valid delivery coordinates.'); return;
    }
    setCheckoutBusy(true); setError(''); setOrderNotice('');
    try {
      const payload = {
        storeId: selectedStore.id,
        dropLatitude: lat,
        dropLongitude: lon,
        lines: cart.map(line => ({ sku: line.product.sku, quantity: line.quantity }))
      };
      const result = await apiRequest<CheckoutResponse>('/api/v1/checkout', {
        method: 'POST',
        headers: { 'Idempotency-Key': crypto.randomUUID() },
        body: JSON.stringify(payload)
      });
      setOrderNotice(`Order ${result.order.id} created. Status: ${result.order.status}. Sandbox payment flow: ${result.result}.`);
      setCart([]);
    } catch (e) { setError(e instanceof Error ? e.message : 'Checkout failed.'); }
    finally { setCheckoutBusy(false); }
  }

  async function signIn() {
    try { await login(); } catch (e) { setError(e instanceof Error ? e.message : 'Unable to start sign-in.'); }
  }

  const userLabel = claims?.name ?? claims?.preferred_username ?? claims?.email ?? 'Signed-in user';
  const userRoles = claims?.realm_access?.roles?.map(roleFromClaim).filter((r): r is UserRole => r !== null) ?? [];
  const activeRole = userRoles[0] ?? null;

  return <main>
    <header>
      <div className="brand"><span className="logo"><Store/></span><div><b>NeighbourLink</b><small>Local commerce, connected</small></div></div>
      <div className="header-actions"><span className="env">CONNECTED APPLICATION</span>
        {claims ? <><span className="user-label">{userLabel}</span><button className="auth-button secondary" onClick={logout}><LogOut size={16}/> Sign out</button></>
          : <button className="auth-button" onClick={signIn}><LogIn size={16}/> Sign in</button>}
      </div>
    </header>
    <section className="hero"><span className="eyebrow">HYPERLOCAL COMMERCE PLATFORM</span><h1>Local businesses.<br/><em>One connected neighbourhood.</em></h1>
      <p>Discover nearby stores, browse their catalogues and connect with neighbourhood businesses through one platform.</p>
      <div className="search"><Search/><input value={query} onChange={e=>setQuery(e.target.value)} placeholder="Search stores, categories and services" aria-label="Search stores"/><button onClick={()=>void refreshStores()} disabled={!claims || loading}>Search</button></div>
      <div className="place"><MapPin size={16}/> Aundh, Pune · Demo search coordinates</div>
      <div className="connection-status"><span className={claims ? 'status-dot online' : 'status-dot'} />{claims ? 'Authenticated session' : 'Authentication required'} · {notice}</div>
    </section>
    <section className="role-panel"><div><span className="eyebrow">YOUR ACCESS</span><h2>Role and permissions</h2><p>Roles are read from the signed-in identity token. This selector does not grant permissions.</p></div>
      <div className="role-chips">{userRoles.length ? userRoles.map(r=><span key={r}>{r.replaceAll('_',' ')}</span>) : <span>Sign in to load roles</span>}</div>
      <div className="role-description"><LayoutDashboard/><span>{activeRole ? roleDescriptions[activeRole] : 'Your role-specific workspace will appear after your identity provider assigns an application role.'}</span></div>
    </section>
    <section className="stores"><div className="heading"><div><span className="eyebrow">DISCOVER NEARBY</span><h2>Stores around you</h2><p>Live results from the Discovery Service.</p></div><button className="secondary" onClick={()=>void refreshStores()} disabled={!claims || loading}><RefreshCw size={16}/> Refresh</button></div>
      {error && <div className="error-banner" role="alert">{error}</div>}
      {!claims ? <div className="empty-state"><ShieldCheck size={30}/><h3>Sign in to continue</h3><p>NeighbourLink uses Keycloak authentication before accessing store and catalogue APIs.</p><button className="view" onClick={signIn}>Sign in securely</button></div>
        : loading ? <div className="empty-state">Loading nearby stores…</div>
        : visibleStores.length ? <div className="cards">{visibleStores.map((store,i)=><article className="card" key={store.id}><div className={`art art${i%3}`}><Store size={32}/><span>{store.category}</span></div><div className="body"><h3>{store.name}</h3><p>{store.category} · {store.address}</p><div className="meta"><span><MapPin size={14}/>{store.distanceKm.toFixed(1)} km</span><span>Live listing</span></div><button className="view" onClick={()=>void openStore(store)}>Browse catalogue</button></div></article>)}</div>
        : <div className="empty-state"><Store size={30}/><h3>No stores found</h3><p>Try another search or refresh the nearby store list.</p></div>}
    </section>
    {selectedStore && <section className="catalog-panel"><div className="heading"><div><span className="eyebrow">STORE CATALOGUE</span><h2>{selectedStore.name}</h2><p>{selectedStore.address}</p></div><button className="secondary" onClick={()=>setSelectedStore(null)}><X size={16}/> Close</button></div>
      {products.length ? <div className="product-list">{products.map(product=><article className="product" key={product.id}><div><b>{product.name}</b><small>{product.sku} · {product.category}</small><p>{product.description}</p></div><strong>{product.currency} {Number(product.price).toFixed(2)}</strong><button className="view add-cart" onClick={()=>addToCart(product)}>Add to cart</button></article>)}</div> : <div className="empty-state">No active products were returned for this store.</div>}
    </section>}
    {claims && <section className="cart-panel"><div className="heading"><div><span className="eyebrow">CUSTOMER CHECKOUT</span><h2>Your cart</h2><p>Sandbox payment only. Delivery coordinates are demo defaults; update them for your test.</p></div></div>
      {cart.length ? <><div className="product-list">{cart.map(line=><article className="product" key={line.product.id}><div><b>{line.product.name}</b><small>{line.product.sku}</small></div><div className="quantity-control"><button onClick={()=>changeQuantity(line.product.id,line.quantity-1)} aria-label={`Decrease ${line.product.name}`}>−</button><span>{line.quantity}</span><button onClick={()=>changeQuantity(line.product.id,line.quantity+1)} aria-label={`Increase ${line.product.name}`}>+</button></div><strong>{line.product.currency} {(line.product.price*line.quantity).toFixed(2)}</strong></article>)}</div>
        <div className="delivery-coordinates"><label>Delivery latitude<input value={deliveryLat} onChange={e=>setDeliveryLat(e.target.value)} /></label><label>Delivery longitude<input value={deliveryLon} onChange={e=>setDeliveryLon(e.target.value)} /></label></div>
        <div className="cart-total"><b>Total</b><strong>{cart[0].product.currency} {cart.reduce((sum,line)=>sum+line.product.price*line.quantity,0).toFixed(2)}</strong></div>
        <button className="checkout-button" onClick={()=>void checkout()} disabled={checkoutBusy}>{checkoutBusy?'Processing checkout…':'Place sandbox order'}</button>
      </> : <div className="empty-state">Your cart is empty. Browse a store catalogue to add products.</div>}
      {orderNotice && <div className="success-banner" role="status">{orderNotice}</div>}
    </section>}
    <section className="capabilities"><div><ShoppingBag/><b>Commerce</b><span>Store discovery and catalogue browsing</span></div><div><Truck/><b>Fulfilment</b><span>Order and delivery workflows are under development</span></div><div><ShieldCheck/><b>Trust & operations</b><span>OIDC authentication and role-aware API access</span></div></section>
    <footer><b>NeighbourLink</b><span>Review build · Sandbox payments only · No live orders</span></footer>
  </main>;
}
