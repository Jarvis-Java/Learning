import type { UserRole } from '../../types';
export const roleDescriptions: Record<UserRole,string> = {
 CUSTOMER: 'Discover stores, compare availability, order and track fulfilment.',
 MERCHANT_OWNER: 'Manage business profile, branches, catalogue, pricing and team.',
 STORE_OPERATOR: 'Accept orders, reserve stock, prepare and hand over deliveries.',
 DELIVERY_PARTNER: 'Accept delivery jobs, navigate routes and update proof of delivery.',
 SUPPORT: 'Resolve customer and merchant cases with audited actions.',
 PLATFORM_ADMIN: 'Manage onboarding, categories, service zones, roles and platform policies.',
 FINANCE_AUDITOR: 'Review payment reconciliation, refunds and financial audit trails.'
};
