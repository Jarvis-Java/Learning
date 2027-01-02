export type UserRole = 'CUSTOMER' | 'MERCHANT_OWNER' | 'STORE_OPERATOR' | 'DELIVERY_PARTNER' | 'SUPPORT' | 'PLATFORM_ADMIN' | 'FINANCE_AUDITOR';
export type Session = { subject: string; tenantId?: string; roles: UserRole[]; displayName: string };
export type NearbyStore = { id: string; merchantId: string; name: string; category: string; address: string; latitude: number; longitude: number; distanceKm: number };
