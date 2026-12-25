import { describe, expect, it } from 'vitest';
import { filterStores } from './storeSearch';
import type { NearbyStore } from '../../types';

const stores: NearbyStore[] = [
  { id: '1', merchantId: 'm1', name: 'Aundh Fresh Mart', category: 'Grocery', address: 'Aundh, Pune', latitude: 18.559, longitude: 73.807, distanceKm: 0.8 },
  { id: '2', merchantId: 'm2', name: 'Pune Care Pharmacy', category: 'Pharmacy', address: 'Pashan, Pune', latitude: 18.537, longitude: 73.79, distanceKm: 3.4 },
];

describe('filterStores', () => {
  it('returns all stores for a blank query', () => expect(filterStores(stores, '  ')).toHaveLength(2));
  it('matches store names without case sensitivity', () => expect(filterStores(stores, 'FRESH')).toEqual([stores[0]]));
  it('matches category and address', () => {
    expect(filterStores(stores, 'pharmacy')).toEqual([stores[1]]);
    expect(filterStores(stores, 'pashan')).toEqual([stores[1]]);
  });
  it('returns an empty list when nothing matches', () => expect(filterStores(stores, 'bakery')).toEqual([]));
});
