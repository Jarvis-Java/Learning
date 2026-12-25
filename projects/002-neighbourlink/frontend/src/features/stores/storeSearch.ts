import type { NearbyStore } from '../../types';

export function filterStores(stores: NearbyStore[], query: string): NearbyStore[] {
  const normalized = query.trim().toLocaleLowerCase();
  if (!normalized) return stores;
  return stores.filter(store =>
    `${store.name} ${store.category} ${store.address}`.toLocaleLowerCase().includes(normalized));
}
