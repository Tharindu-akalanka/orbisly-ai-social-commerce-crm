export type UserRole = 'OWNER' | 'ADMIN' | 'AGENT' | 'READONLY';

export interface AppUser {
  id: string;
  email: string;
  name: string;
  role: UserRole;
  tenantId: string;
  active: boolean;
}

export interface AuthSession {
  token: string;
  user: AppUser;
}

export type ChannelType = 'WHATSAPP' | 'MESSENGER' | 'WEB' | 'INTERNAL';

export interface Customer {
  id: string;
  displayName: string;
  phone?: string;
  email?: string;
  languagePreference?: string;
  tags?: string[];
  createdAt: string;
}

export interface Conversation {
  id: string;
  tenantId: string;
  customerId: string;
  customerName: string;
  channel: ChannelType;
  channelIdentifier: string;
  status: 'OPEN' | 'PENDING' | 'RESOLVED' | 'CLOSED';
  lastMessageSnippet?: string;
  lastMessageAt?: string;
  unreadCount?: number;
}

export interface Message {
  id: string;
  conversationId: string;
  direction: 'INBOUND' | 'OUTBOUND';
  content: string;
  senderType: 'CUSTOMER' | 'AGENT' | 'AI_APPROVED';
  createdAt: string;
  status: 'SENT' | 'DELIVERED' | 'READ' | 'FAILED';
}

export interface AiSuggestion {
  replyText: string;
  confidence: number;
  detectedLanguage: string;
  sourceFactSnippet?: string;
  suggestedAction?: 'REPLY' | 'ASK_MEASUREMENT' | 'CREATE_ORDER' | 'ESCALATE';
}

export interface ProductVariant {
  id: string;
  sku: string;
  name: string;
  price: number;
  availableStock: number;
}

export interface Product {
  id: string;
  tenantId: string;
  name: string;
  sku: string;
  description?: string;
  price: number;
  currency: string;
  availableStock: number;
  category?: string;
  status: 'ACTIVE' | 'ARCHIVED' | 'OUT_OF_STOCK';
  variants?: ProductVariant[];
}

export type OrderStatus = 'DRAFT' | 'PENDING_PAYMENT' | 'PAYMENT_REVIEW' | 'CONFIRMED' | 'FULFILLED' | 'CANCELLED';

export interface OrderItem {
  id: string;
  productId: string;
  productName: string;
  sku: string;
  unitPrice: number;
  quantity: number;
  totalPrice: number;
}

export interface Order {
  id: string;
  tenantId: string;
  orderNumber: string;
  customerId: string;
  customerName: string;
  status: OrderStatus;
  currency: string;
  subtotal: number;
  deliveryFee: number;
  total: number;
  items: OrderItem[];
  createdAt: string;
}
