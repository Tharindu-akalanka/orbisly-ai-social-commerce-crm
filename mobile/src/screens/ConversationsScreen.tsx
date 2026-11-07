import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  FlatList,
  TouchableOpacity,
  StyleSheet,
  RefreshControl,
  ActivityIndicator,
  Alert,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useFocusEffect } from 'expo-router';
import { Api } from '../services/api';
import { Conversation, ChannelType } from '../types';

interface Props {
  navigation: any;
}

export const ConversationsScreen: React.FC<Props> = ({ navigation }) => {
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [customerMap, setCustomerMap] = useState<Record<string, { displayName: string; phone?: string }>>({});
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [seeding, setSeeding] = useState(false);
  const [activeFilter, setActiveFilter] = useState<'ALL' | ChannelType>('ALL');

  const fetchConversationsAndCustomers = useCallback(async () => {
    try {
      const [convRes, custRes] = await Promise.all([
        Api.conversations.getPage(0, 50).catch(() => ({ content: [] })),
        Api.customers.getPage(0, 100).catch(() => ({ content: [] })),
      ]);

      const map: Record<string, { displayName: string; phone?: string }> = {};
      custRes.content?.forEach((c) => {
        map[c.id] = { displayName: c.displayName, phone: c.phone };
      });
      setCustomerMap(map);
      setConversations(convRes.content || []);
    } catch (err) {
      console.warn('Failed to load conversations:', err);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(useCallback(() => { void fetchConversationsAndCustomers(); }, [fetchConversationsAndCustomers]));

  const onRefresh = () => {
    setRefreshing(true);
    fetchConversationsAndCustomers();
  };

  const handleSeedDemoData = async () => {
    try {
      setSeeding(true);
      await Api.seedDemoStore();
      Alert.alert('Demo Store Ready!', 'Sample WhatsApp chats, products, orders, and AI knowledge have been loaded.');
      await fetchConversationsAndCustomers();
    } catch (err: any) {
      Alert.alert('Error', err?.message || 'Failed to seed demo data');
    } finally {
      setSeeding(false);
    }
  };

  const handleSimulateNewChat = async () => {
    try {
      setLoading(true);
      const cust = await Api.customers.create({
        displayName: 'Amal Silva',
        phone: '+9471' + Math.floor(1000000 + Math.random() * 9000000),
        preferredLanguage: 'si',
      });
      const conv = await Api.conversations.create(cust.id, 'WHATSAPP');
      await Api.conversations.sendMessage(
        conv.id,
        'Mata Blue Denim 32 eka ganna puluwanda? Payment karanne kohomada?',
        'INBOUND'
      );
      await fetchConversationsAndCustomers();
      navigation.navigate('Chat', {
        conversation: {
          ...conv,
          customerName: cust.displayName,
          channel: 'WHATSAPP',
        },
      });
    } catch (err: any) {
      Alert.alert('Error', err?.message || 'Failed to simulate chat');
    } finally {
      setLoading(false);
    }
  };

  const filteredConversations = conversations.filter((c) => {
    if (activeFilter === 'ALL') return true;
    return c.channel === activeFilter;
  });

  const getChannelBadge = (channel: ChannelType) => {
    switch (channel) {
      case 'WHATSAPP':
        return { label: 'WhatsApp', color: '#25D366', icon: 'logo-whatsapp' as const };
      case 'MESSENGER':
        return { label: 'Messenger', color: '#0084FF', icon: 'logo-facebook' as const };
      default:
        return { label: 'Web / Chat', color: '#6B7280', icon: 'chatbubble-ellipses' as const };
    }
  };

  const renderItem = ({ item }: { item: Conversation }) => {
    const badge = getChannelBadge(item.channel);
    const customer = customerMap[item.customerId];
    const customerTitle = customer?.displayName || item.customerName || `Customer #${item.customerId?.substring(0, 6)}`;
    const phoneSubtitle = customer?.phone ? ` (${customer.phone})` : '';

    return (
      <TouchableOpacity
        style={styles.conversationItem}
        activeOpacity={0.7}
        onPress={() =>
          navigation.navigate('Chat', {
            conversation: {
              ...item,
              customerName: customerTitle,
            },
          })
        }
      >
        <View style={[styles.avatar, { backgroundColor: badge.color + '20' }]}>
          <Ionicons name={badge.icon} size={22} color={badge.color} />
        </View>

        <View style={styles.contentCol}>
          <View style={styles.topRow}>
            <Text style={styles.customerName} numberOfLines={1}>
              {customerTitle}
              <Text style={styles.phoneText}>{phoneSubtitle}</Text>
            </Text>
            <View style={[styles.channelTag, { backgroundColor: badge.color + '15' }]}>
              <Text style={[styles.channelTagText, { color: badge.color }]}>{badge.label}</Text>
            </View>
          </View>

          <View style={styles.bottomRow}>
            <Text style={styles.snippet} numberOfLines={1}>
              {item.lastMessageSnippet || 'Tap to open chat thread & see AI replies'}
            </Text>
            <Ionicons name="chevron-forward" size={16} color="#9CA3AF" />
          </View>
        </View>
      </TouchableOpacity>
    );
  };

  return (
    <View style={styles.container}>
      {/* Top Bar with Filter & Simulate button */}
      <View style={styles.topBar}>
        <View style={styles.filterRow}>
          {(['ALL', 'WHATSAPP', 'MESSENGER'] as const).map((filter) => (
            <TouchableOpacity
              key={filter}
              style={[styles.filterChip, activeFilter === filter && styles.activeFilterChip]}
              onPress={() => setActiveFilter(filter)}
            >
              <Text style={[styles.filterText, activeFilter === filter && styles.activeFilterText]}>
                {filter === 'ALL' ? 'All' : filter === 'WHATSAPP' ? 'WhatsApp' : 'Messenger'}
              </Text>
            </TouchableOpacity>
          ))}
        </View>

        <TouchableOpacity style={styles.simulateBtn} onPress={handleSimulateNewChat}>
          <Ionicons name="add" size={18} color="#FFFFFF" />
          <Text style={styles.simulateBtnText}>Simulate Chat</Text>
        </TouchableOpacity>
      </View>

      {loading || seeding ? (
        <View style={styles.centered}>
          <ActivityIndicator size="large" color="#2563EB" />
          <Text style={styles.loadingText}>
            {seeding ? 'Generating sample products, WhatsApp chats & AI knowledge...' : 'Loading conversations...'}
          </Text>
        </View>
      ) : filteredConversations.length === 0 ? (
        <View style={styles.emptyContainer}>
          <View style={styles.emptyCard}>
            <View style={styles.emptyIconCircle}>
              <Ionicons name="chatbubbles" size={36} color="#2563EB" />
            </View>
            <Text style={styles.emptyTitle}>Your Workspace is Live!</Text>
            <Text style={styles.emptySubtitle}>
              You currently have no customer messages. You can load sample store data (WhatsApp chats, products, orders & AI suggestions) with 1 click to test everything immediately.
            </Text>

            <TouchableOpacity style={styles.seedButton} onPress={handleSeedDemoData}>
              <Ionicons name="sparkles" size={18} color="#FFFFFF" />
              <Text style={styles.seedButtonText}>Load Demo Store Data</Text>
            </TouchableOpacity>

            <TouchableOpacity style={styles.simulateOutlineBtn} onPress={handleSimulateNewChat}>
              <Ionicons name="chatbubble-ellipses-outline" size={18} color="#2563EB" />
              <Text style={styles.simulateOutlineText}>Simulate New Inbound Message</Text>
            </TouchableOpacity>
          </View>
        </View>
      ) : (
        <FlatList
          data={filteredConversations}
          keyExtractor={(item) => item.id}
          renderItem={renderItem}
          refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
          contentContainerStyle={styles.listContainer}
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
    paddingHorizontal: 12,
    paddingVertical: 10,
    backgroundColor: '#FFFFFF',
    borderBottomWidth: 1,
    borderBottomColor: '#E5E7EB',
  },
  filterRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  filterChip: {
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 16,
    backgroundColor: '#F3F4F6',
    marginRight: 6,
  },
  activeFilterChip: {
    backgroundColor: '#2563EB',
  },
  filterText: {
    fontSize: 12,
    fontWeight: '500',
    color: '#4B5563',
  },
  activeFilterText: {
    color: '#FFFFFF',
    fontWeight: '600',
  },
  simulateBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#16A34A',
    paddingHorizontal: 10,
    paddingVertical: 6,
    borderRadius: 8,
  },
  simulateBtnText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '600',
    marginLeft: 3,
  },
  listContainer: {
    paddingVertical: 8,
  },
  conversationItem: {
    flexDirection: 'row',
    padding: 16,
    backgroundColor: '#FFFFFF',
    borderBottomWidth: 1,
    borderBottomColor: '#F3F4F6',
    alignItems: 'center',
  },
  avatar: {
    width: 48,
    height: 48,
    borderRadius: 24,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 14,
  },
  contentCol: {
    flex: 1,
  },
  topRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  customerName: {
    fontSize: 15,
    fontWeight: '600',
    color: '#111827',
    flex: 1,
    marginRight: 8,
  },
  phoneText: {
    fontSize: 12,
    fontWeight: '400',
    color: '#6B7280',
  },
  bottomRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  snippet: {
    fontSize: 13,
    color: '#6B7280',
    flex: 1,
    marginRight: 8,
  },
  channelTag: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 6,
  },
  channelTagText: {
    fontSize: 11,
    fontWeight: '600',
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
    fontSize: 13,
    textAlign: 'center',
  },
  emptyContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    padding: 20,
  },
  emptyCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 24,
    alignItems: 'center',
    borderWidth: 1,
    borderColor: '#E5E7EB',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.05,
    shadowRadius: 8,
    elevation: 2,
    width: '100%',
  },
  emptyIconCircle: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: '#EFF6FF',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: 16,
  },
  emptyTitle: {
    fontSize: 18,
    fontWeight: '700',
    color: '#111827',
    marginBottom: 8,
  },
  emptySubtitle: {
    fontSize: 13,
    color: '#6B7280',
    textAlign: 'center',
    lineHeight: 19,
    marginBottom: 20,
  },
  seedButton: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#2563EB',
    paddingVertical: 12,
    paddingHorizontal: 20,
    borderRadius: 10,
    width: '100%',
    marginBottom: 10,
  },
  seedButtonText: {
    color: '#FFFFFF',
    fontSize: 14,
    fontWeight: '600',
    marginLeft: 8,
  },
  simulateOutlineBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#EFF6FF',
    paddingVertical: 12,
    paddingHorizontal: 20,
    borderRadius: 10,
    width: '100%',
  },
  simulateOutlineText: {
    color: '#2563EB',
    fontSize: 14,
    fontWeight: '600',
    marginLeft: 8,
  },
});
