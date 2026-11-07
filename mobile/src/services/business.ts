import { apiRequest } from './api';

export interface Memory { id: string; category: string; factKey: string; factValue: string; status: string; productId?: string }
export interface LearningState { mode: string; ready: boolean; version: number; transcript: { role: string; text: string }[]; pendingFacts: { category: string; title: string; detail: string }[] }
export interface Profile { businessName: string; description: string; replyTone: string; supportedLanguages: string; customRules: string; enabledActions: string }
export interface SetupProgress { profile: Profile | null; activeProductCount: number; businessFactCount: number; channels: { provider: string; status: string; liveEnabled: boolean }[] }
export interface FulfillmentOrder { id: string; customerId: string; status: string; paymentStatus: string; totalMinor: number; currency: string;
  createdAt: string; confirmedAt?: string; trackingNumber?: string; courierName?: string; handedOverAt?: string; deliveredAt?: string; notDeliveredAt?: string;
  deliveryFollowUpAt?: string; items: { productName: string; variantName?: string; quantity: number; lineTotalMinor: number }[] }
export const BusinessApi = {
  setup: () => apiRequest<SetupProgress>('/business-setup'),
  learning: () => apiRequest<LearningState>('/business-learning'),
  memories: () => apiRequest<Memory[]>('/business-knowledge/facts'),
  message: (version: number, message: string, language: string) => apiRequest<LearningState>('/business-learning/messages', { method: 'POST', body: { version, message, language } }),
  remember: (version: number, indexes: number[]) => apiRequest<LearningState>('/business-learning/memories', { method: 'POST', body: { version, indexes } }),
  discard: (version: number) => apiRequest<LearningState>('/business-learning/discard', { method: 'POST', body: { version } }),
  reset: (version: number) => apiRequest<LearningState>('/business-learning/reset', { method: 'POST', body: { version } }),
  archive: (id: string) => apiRequest(`/business-knowledge/facts/${id}/archive`, { method: 'POST' }),
  saveProfile: (profile: Profile) => apiRequest('/business-profile', { method: 'PUT', body: profile }),
  orders: (status: string, from: string, to: string, page: number) => {
    const query = new URLSearchParams({ page: String(page), size: '20' });
    if (status) query.set('status', status);
    if (from) query.set('from', localDateRange(from, to).from!);
    if (to) query.set('to', localDateRange(from, to).to!);
    return apiRequest<{ content: FulfillmentOrder[]; totalPages: number; totalElements: number }>(`/orders/sections?${query}`);
  },
  order: (id: string) => apiRequest<FulfillmentOrder>(`/orders/${id}`),
  dispatch: (id: string, courierName: string, trackingNumber: string) => apiRequest<FulfillmentOrder>(`/orders/${id}/dispatch`, { method: 'POST', body: { courierName, trackingNumber } }),
  receipt: (id: string, received: boolean) => apiRequest<FulfillmentOrder>(`/orders/${id}/delivery-confirmation`, { method: 'POST', body: { received } }),
};
export function localDateRange(from: string, to: string) {
  function parse(value: string) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) throw new Error('Invalid date');
    const date = new Date(`${value}T00:00:00`);
    if (!Number.isFinite(date.getTime()) || dateString(date) !== value) throw new Error('Invalid date');
    return date;
  }
  const start = from ? parse(from) : null; const end = to ? parse(to) : null;
  if (end) end.setDate(end.getDate() + 1);
  if (start && end && start >= end) throw new Error('Invalid date range');
  return { from: start?.toISOString(), to: end?.toISOString() };
}
export function dateString(date: Date) { return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`; }
