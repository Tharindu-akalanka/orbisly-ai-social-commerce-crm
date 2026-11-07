import { Platform } from 'react-native';
import { Storage } from './storage';
import { AppUser, Conversation, Product, Order } from '../types';

// Default host based on platform
const getDefaultBaseUrl = () => {
  if (process.env.EXPO_PUBLIC_API_BASE_URL) return process.env.EXPO_PUBLIC_API_BASE_URL.replace(/\/+$/, '');
  if (Platform.OS === 'web' && typeof window !== 'undefined') return `${window.location.origin}/api/v1`;
  if (Platform.OS === 'android') {
    return 'http://10.0.2.2:8080/api/v1';
  }
  return 'http://localhost:8080/api/v1';
};

let customBaseUrl: string | null = null;

export async function setApiBaseUrl(url: string) {
  customBaseUrl = url.replace(/\/+$/, '');
  await Storage.saveBaseUrl(customBaseUrl);
}

export async function getApiBaseUrl(): Promise<string> {
  if (customBaseUrl) return customBaseUrl;
  const saved = await Storage.getBaseUrl();
  if (saved) {
    customBaseUrl = saved;
    return saved;
  }
  return getDefaultBaseUrl();
}

export class ApiError extends Error {
  status: number;
  fieldErrors: Record<string, string>;

  constructor(message: string, status: number, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: any;
  headers?: Record<string, string>;
  anonymous?: boolean;
}

export async function apiRequest<T = any>(endpoint: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, headers = {}, anonymous = false } = options;
  const baseUrl = await getApiBaseUrl();
  const token = await Storage.getToken();

  const reqHeaders: Record<string, string> = {
    Accept: 'application/json',
    ...headers,
  };

  if (body !== undefined) {
    reqHeaders['Content-Type'] = 'application/json';
  }

  if (token && !anonymous) {
    reqHeaders['Authorization'] = `Bearer ${token}`;
  }

  const url = `${baseUrl}${endpoint.startsWith('/') ? endpoint : '/' + endpoint}`;

  const response = await fetch(url, {
    method,
    headers: reqHeaders,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (response.status === 204) {
    return null as any;
  }

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    throw new ApiError(
      data?.message || `Request failed with status ${response.status}`,
      response.status,
      data?.fieldErrors || {}
    );
  }

  return data as T;
}

export const Api = {
  // Authentication
  auth: {
    login: async (email: string, password: string) => {
      const res = await apiRequest<{
        accessToken: string;
        expiresAt: string;
        userId: string;
        tenantId: string;
        email: string;
        role: string;
      }>('/auth/login', {
        method: 'POST',
        body: { email, password },
        anonymous: true,
      });
      await Storage.saveToken(res.accessToken);
      const user: AppUser = {
        id: res.userId,
        email: res.email,
        name: res.email.split('@')[0],
        role: res.role as any,
        tenantId: res.tenantId,
        active: true,
      };
      await Storage.saveUser(JSON.stringify(user));
      return { token: res.accessToken, user };
    },

    register: async (details: {
      businessName: string;
      currency?: string;
      ownerName: string;
      ownerEmail: string;
      password: string;
    }) => {
      await apiRequest('/tenants', {
        method: 'POST',
        body: {
          currency: 'LKR',
          ...details,
        },
        anonymous: true,
      });
      return Api.auth.login(details.ownerEmail, details.password);
    },

    logout: async () => {
      try {
        await apiRequest('/auth/logout', { method: 'POST' });
      } catch {
        // ignore logout errors on client
      } finally {
        await Storage.clearToken();
        await Storage.clearUser();
      }
    },
  },

  // Account
  account: {
    getProfile: () => apiRequest<AppUser>('/account'),
  },

  // Customers
  customers: {
    getPage: (page = 0, size = 100) =>
      apiRequest<{ content: { id: string; displayName: string; phone?: string; email?: string }[] }>(
        `/customers/page?page=${page}&size=${size}`
      ),

    create: (details: { displayName: string; email?: string; phone?: string; preferredLanguage?: string }) =>
      apiRequest<{ id: string; displayName: string; phone?: string; email?: string }>('/customers', {
        method: 'POST',
        body: {
          preferredLanguage: 'si',
          ...details,
        },
      }),
  },

  // Conversations
  conversations: {
    getPage: (page = 0, size = 50) =>
      apiRequest<{ content: Conversation[]; totalElements: number; totalPages: number }>(
        `/conversations/page?page=${page}&size=${size}`
      ),

    create: (customerId: string, channel = 'WHATSAPP') =>
      apiRequest<Conversation>('/conversations', {
        method: 'POST',
        body: { customerId, channel },
      }),

    getMessages: (conversationId: string) =>
      apiRequest<any[]>(`/conversations/${conversationId}/messages`),

    sendMessage: (conversationId: string, text: string, direction: 'INBOUND' | 'OUTBOUND' = 'OUTBOUND') =>
      apiRequest<any>(`/conversations/${conversationId}/messages`, {
        method: 'POST',
        body: {
          direction,
          messageType: 'TEXT',
          body: text,
        },
      }),
  },

  // AI Assistance
  ai: {
    preview: (message: string, language?: string, conversationId?: string, productId?: string) =>
      apiRequest<{
        mode: string;
        detectedLanguage: string;
        intent: string;
        suggestedReply: string;
        confidence: number;
        approvalRequired: boolean;
        sourceFacts: { category: string; factKey: string; factValue: string; language: string }[];
      }>('/ai/preview', {
        method: 'POST',
        body: {
          message,
          language,
          conversationId,
          productId,
        },
      }),
  },

  // Business Knowledge
  knowledge: {
    create: (fact: { category: string; factKey: string; factValue: string; language?: string; productId?: string }) =>
      apiRequest('/business-knowledge/facts', {
        method: 'POST',
        body: {
          language: 'si',
          ...fact,
        },
      }),
  },

  // Products & Catalog
  products: {
    getPage: (page = 0, size = 50) =>
      apiRequest<{ content: (Product & { priceMinor: number })[]; totalElements: number; totalPages: number }>(
        `/catalog/products/page?page=${page}&size=${size}`
      ).then(result => ({ ...result, content: result.content.map(product => ({ ...product, price: product.priceMinor / 100 })) })),

    create: (product: {
      name: string;
      price: number;
      currency?: string;
      sku?: string;
      description?: string;
      availabilityStatus?: string;
    }) =>
      apiRequest<Product>('/catalog/products', {
        method: 'POST',
        body: {
          currency: 'LKR',
          availabilityStatus: 'IN_STOCK',
          ...product,
          priceMinor: Math.round(product.price * 100),
        },
      }),
  },

  // Orders
  orders: {
    getPage: (page = 0, size = 50) =>
      apiRequest<{ content: Order[]; totalElements: number; totalPages: number }>(
        `/orders/page?page=${page}&size=${size}`
      ),

    create: (customerId: string, productId: string, quantity = 1) =>
      apiRequest<Order>('/orders', {
        method: 'POST',
        body: {
          customerId,
          items: [{ productId, quantity }],
        },
      }),

    submitPaymentReview: (orderId: string) =>
      apiRequest<Order>(`/orders/${orderId}/submit-payment-review`, { method: 'POST' }),

    confirmPayment: (orderId: string) =>
      apiRequest<Order>(`/orders/${orderId}/payment-action/APPROVE`, {
        method: 'POST',
        body: {
          reason: 'Verified bank slip',
        },
      }),
  },

  // Seed Demo Data
  async seedDemoStore() {
    try {
      // 1. Create sample products
      const p1 = await Api.products.create({
        name: 'Slim-Fit Denim Jeans (Blue)',
        price: 4200,
        sku: 'DNM-SLIM-32',
        description: 'Premium stretch denim with 5-pocket styling and tapered leg. Available sizes: 30, 32, 34.',
      });

      await Api.products.create({
        name: 'Classic Cotton Polo Shirt (Black)',
        price: 2650,
        sku: 'POLO-BLK-M',
        description: 'Breathable 100% cotton pique polo shirt with ribbed collar and regular fit.',
      });

      await Api.products.create({
        name: 'Casual Twill Chino Pant (Beige)',
        price: 3800,
        sku: 'CHINO-BEG-32',
        description: 'Smart casual cotton twill chinos suitable for everyday work and weekend wear.',
      });

      // 2. Create sample customers
      const c1 = await Api.customers.create({
        displayName: 'Kasun Perera',
        phone: '+94771234567',
        email: 'kasun@gmail.test',
        preferredLanguage: 'si',
      });

      const c2 = await Api.customers.create({
        displayName: 'Fathima Rizvi',
        phone: '+94719876543',
        email: 'fathima@gmail.test',
        preferredLanguage: 'en',
      });

      // 3. Create Business Knowledge Facts for AI
      await Api.knowledge.create({
        category: 'SHIPPING',
        factKey: 'colombo_delivery',
        factValue: 'Colombo ඇතුළත delivery ගාස්තුව රු. 350 කි. දින 1-2ක් ඇතුළත ලැබේ. දිවයින පුරා රු. 450 කි.',
        language: 'si',
      });

      await Api.knowledge.create({
        category: 'FAQ',
        factKey: 'jeans_sizes',
        factValue: 'Denim Jeans sizes 30, 32, 34 සහ 36 තොග ඇත. Waist සහ Length මිමි ලබාදිය හැක.',
        language: 'si',
      });

      // 4. Create Conversations & Inbound messages
      const conv1 = await Api.conversations.create(c1.id, 'WHATSAPP');
      await Api.conversations.sendMessage(
        conv1.id,
        'Meka thiyenawada? Size 32 thiyenawada? Colombo walata delivery charge eka kiyada?',
        'INBOUND'
      );

      const conv2 = await Api.conversations.create(c2.id, 'MESSENGER');
      await Api.conversations.sendMessage(
        conv2.id,
        'Hello, do you have the black cotton polo in size Medium? How can I pay?',
        'INBOUND'
      );

      // 5. Create Sample Order
      if (p1?.id && c1?.id) {
        const order = await Api.orders.create(c1.id, p1.id, 1);
        if (order?.id) {
          await Api.orders.submitPaymentReview(order.id);
        }
      }

      return true;
    } catch (err) {
      console.warn('Seed demo store error:', err);
      throw err;
    }
  },
};
