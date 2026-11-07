import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  FlatList,
  StyleSheet,
  ActivityIndicator,
  RefreshControl,
  TouchableOpacity,
  Alert,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useFocusEffect } from 'expo-router';
import { Api } from '../services/api';
import { Order, OrderStatus } from '../types';

export const OrdersScreen: React.FC = () => {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [actionLoading, setActionLoading] = useState<string | null>(null);

  const fetchOrders = useCallback(async () => {
    try {
      const res = await Api.orders.getPage(0, 50);
      setOrders(res.content || []);
    } catch (err) {
      console.warn('Failed to load orders:', err);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(useCallback(() => { void fetchOrders(); }, [fetchOrders]));

  const onRefresh = () => {
    setRefreshing(true);
    fetchOrders();
  };

  const handleConfirmPayment = async (orderId: string) => {
    try {
      setActionLoading(orderId);
      await Api.orders.confirmPayment(orderId);
      Alert.alert('Payment Confirmed', 'Order marked as CONFIRMED successfully.');
      fetchOrders();
    } catch (err: any) {
      Alert.alert('Error', err?.message || 'Failed to confirm payment');
    } finally {
      setActionLoading(null);
    }
  };

  const handleCreateSampleOrder = async () => {
    try {
      setLoading(true);
      const [custRes, prodRes] = await Promise.all([
        Api.customers.getPage(0, 10),
        Api.products.getPage(0, 10),
      ]);

      const customer = custRes.content?.[0];
      const product = prodRes.content?.[0];

      if (!customer || !product) {
        Alert.alert('Prerequisite Required', 'Please add or load demo products and customers first!');
        return;
      }

      const ord = await Api.orders.create(customer.id, product.id, 1);
      if (ord?.id) {
        await Api.orders.submitPaymentReview(ord.id);
      }
      Alert.alert('Order Created', 'Sample draft order created & submitted for payment review!');
      fetchOrders();
    } catch (err: any) {
      Alert.alert('Error', err?.message || 'Failed to create order');
    } finally {
      setLoading(false);
    }
  };

  const getStatusBadge = (status: OrderStatus) => {
    switch (status) {
      case 'CONFIRMED':
        return { label: 'CONFIRMED', bg: '#DCFCE7', text: '#15803D' };
      case 'PAYMENT_REVIEW':
        return { label: 'PAYMENT REVIEW', bg: '#FEF3C7', text: '#D97706' };
      case 'DRAFT':
        return { label: 'DRAFT', bg: '#F3F4F6', text: '#6B7280' };
      case 'CANCELLED':
        return { label: 'CANCELLED', bg: '#FEE2E2', text: '#B91C1C' };
      default:
        return { label: status, bg: '#F3F4F6', text: '#374151' };
    }
  };

  const renderOrderItem = ({ item }: { item: Order }) => {
    const badge = getStatusBadge(item.status);
    const isUnderReview = item.status === 'PAYMENT_REVIEW';

    return (
      <View style={styles.card}>
        <View style={styles.cardHeader}>
          <View style={styles.orderIdGroup}>
            <Ionicons name="receipt-outline" size={16} color="#4B5563" />
            <Text style={styles.orderNumber}>
              {item.orderNumber || 'Order #' + item.id.substring(0, 8)}
            </Text>
          </View>
          <View style={[styles.statusBadge, { backgroundColor: badge.bg }]}>
            <Text style={[styles.statusText, { color: badge.text }]}>{badge.label}</Text>
          </View>
        </View>

        <Text style={styles.customerName}>
          Customer: {item.customerName || (item.customerId ? 'Customer #' + item.customerId.substring(0, 8) : 'Walk-in')}
        </Text>

        {item.createdAt && (
          <Text style={styles.dateText}>
            Placed: {new Date(item.createdAt).toLocaleDateString()} at{' '}
            {new Date(item.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
          </Text>
        )}

        <View style={styles.cardFooter}>
          <View>
            <Text style={styles.totalLabel}>Total</Text>
            <Text style={styles.totalAmount}>
              {item.currency || 'LKR'} {Number(item.total || 0).toLocaleString()}
            </Text>
          </View>

          {isUnderReview && (
            <TouchableOpacity
              style={styles.confirmBtn}
              onPress={() => handleConfirmPayment(item.id)}
              disabled={actionLoading === item.id}
            >
              {actionLoading === item.id ? (
                <ActivityIndicator size="small" color="#FFFFFF" />
              ) : (
                <>
                  <Ionicons name="checkmark-circle-outline" size={16} color="#FFFFFF" />
                  <Text style={styles.confirmBtnText}>Confirm Slip</Text>
                </>
              )}
            </TouchableOpacity>
          )}
        </View>
      </View>
    );
  };

  return (
    <View style={styles.container}>
      <View style={styles.topBar}>
        <Text style={styles.topBarTitle}>Commerce Orders</Text>
        <TouchableOpacity style={styles.newOrderBtn} onPress={handleCreateSampleOrder}>
          <Ionicons name="add" size={16} color="#FFFFFF" />
          <Text style={styles.newOrderText}>Create Order</Text>
        </TouchableOpacity>
      </View>

      {loading ? (
        <View style={styles.centered}>
          <ActivityIndicator size="large" color="#2563EB" />
          <Text style={styles.loadingText}>Loading orders...</Text>
        </View>
      ) : orders.length === 0 ? (
        <View style={styles.centered}>
          <Ionicons name="bag-check-outline" size={54} color="#9CA3AF" />
          <Text style={styles.emptyTitle}>No orders yet</Text>
          <Text style={styles.emptySubtitle}>
            When customers place orders via WhatsApp or Messenger, they appear here.
          </Text>
          <TouchableOpacity style={styles.createFirstBtn} onPress={handleCreateSampleOrder}>
            <Ionicons name="add-circle" size={18} color="#FFFFFF" />
            <Text style={styles.createFirstText}>Create Sample Order</Text>
          </TouchableOpacity>
        </View>
      ) : (
        <FlatList
          data={orders}
          keyExtractor={(item) => item.id}
          renderItem={renderOrderItem}
          refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
          contentContainerStyle={styles.listContent}
        />
      )}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#F9FAFB',
  },
  topBar: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 16,
    paddingVertical: 10,
    backgroundColor: '#FFFFFF',
    borderBottomWidth: 1,
    borderBottomColor: '#E5E7EB',
  },
  topBarTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: '#111827',
  },
  newOrderBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#2563EB',
    paddingHorizontal: 10,
    paddingVertical: 6,
    borderRadius: 8,
  },
  newOrderText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '600',
    marginLeft: 3,
  },
  listContent: {
    padding: 16,
  },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    padding: 16,
    marginBottom: 12,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.04,
    shadowRadius: 3,
    elevation: 1,
  },
  cardHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  orderIdGroup: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  orderNumber: {
    fontSize: 14,
    fontWeight: '700',
    color: '#111827',
    marginLeft: 6,
  },
  statusBadge: {
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 6,
  },
  statusText: {
    fontSize: 11,
    fontWeight: '700',
  },
  customerName: {
    fontSize: 14,
    color: '#374151',
    fontWeight: '500',
    marginBottom: 2,
  },
  dateText: {
    fontSize: 12,
    color: '#9CA3AF',
    marginBottom: 12,
  },
  cardFooter: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    borderTopWidth: 1,
    borderTopColor: '#F3F4F6',
    paddingTop: 10,
  },
  totalLabel: {
    fontSize: 11,
    color: '#6B7280',
    textTransform: 'uppercase',
  },
  totalAmount: {
    fontSize: 16,
    fontWeight: '700',
    color: '#111827',
  },
  confirmBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#16A34A',
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 8,
  },
  confirmBtnText: {
    color: '#FFFFFF',
    fontSize: 13,
    fontWeight: '600',
    marginLeft: 4,
  },
  centered: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    padding: 32,
  },
  loadingText: {
    marginTop: 12,
    color: '#6B7280',
    fontSize: 14,
  },
  emptyTitle: {
    fontSize: 17,
    fontWeight: '600',
    color: '#374151',
    marginTop: 16,
  },
  emptySubtitle: {
    fontSize: 13,
    color: '#9CA3AF',
    textAlign: 'center',
    marginTop: 6,
    marginBottom: 18,
    lineHeight: 18,
  },
  createFirstBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#2563EB',
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderRadius: 8,
  },
  createFirstText: {
    color: '#FFFFFF',
    fontSize: 14,
    fontWeight: '600',
    marginLeft: 6,
  },
});
