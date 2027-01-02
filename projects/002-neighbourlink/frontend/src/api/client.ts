import { apiGet } from './gateway';
import type { NearbyStore } from '../types';

export async function getNearbyStores(lat: number, lon: number, radiusKm = 5): Promise<NearbyStore[]> {
  const query = new URLSearchParams({ lat: String(lat), lon: String(lon), radiusKm: String(radiusKm), limit: '30' });
  return apiGet<NearbyStore[]>(`/api/v1/discovery/stores?${query.toString()}`);
}

export type StoreProduct = {
  id: string; storeId: string; sku: string; name: string; description?: string;
  category: string; price: number; currency: string; active: boolean;
};
export function getStoreProducts(storeId: string): Promise<StoreProduct[]> {
  return apiGet<StoreProduct[]>(`/api/v1/catalog/stores/${encodeURIComponent(storeId)}/products`);
}
