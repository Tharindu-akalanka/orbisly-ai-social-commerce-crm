import React, { useState } from 'react';
import { View, Text, StyleSheet, TouchableOpacity, ScrollView, Alert, ActivityIndicator } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useAuth } from '../context/AuthContext';
import { Api } from '../services/api';

export const SettingsScreen: React.FC = () => {
  const { user, logout, baseUrl } = useAuth();
  const [seeding, setSeeding] = useState(false);

  const handleSeedData = async () => {
    try {
      setSeeding(true);
      await Api.seedDemoStore();
      Alert.alert('Demo Data Loaded!', 'Created products, WhatsApp conversations, orders, and business facts successfully.');
    } catch (err: any) {
      Alert.alert('Error', err?.message || 'Failed to seed demo data');
    } finally {
      setSeeding(false);
    }
  };

  const handleSignOut = () => {
    Alert.alert('Sign Out', 'Are you sure you want to sign out?', [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Sign Out', style: 'destructive', onPress: () => logout() },
    ]);
  };

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.content}>
      {/* User Card */}
      <View style={styles.userCard}>
        <View style={styles.avatar}>
          <Text style={styles.avatarText}>
            {user?.name ? user.name.substring(0, 2).toUpperCase() : 'OR'}
          </Text>
        </View>
        <View style={styles.userInfo}>
          <Text style={styles.userName}>{user?.name || 'Agent User'}</Text>
          <Text style={styles.userEmail}>{user?.email || 'user@orbisly.lk'}</Text>
          <View style={styles.roleBadge}>
            <Text style={styles.roleText}>{user?.role || 'AGENT'}</Text>
          </View>
        </View>
      </View>

      {/* Workspace / Tenant Info */}
      <View style={styles.section}>
        <Text style={styles.sectionHeader}>WORKSPACE DETAILS</Text>
        <View style={styles.card}>
          <View style={styles.row}>
            <Text style={styles.rowLabel}>Tenant ID</Text>
            <Text style={styles.rowValue} numberOfLines={1}>
              {user?.tenantId ? user.tenantId.substring(0, 12) + '...' : 'Default Tenant'}
            </Text>
          </View>
          <View style={[styles.row, styles.borderTop]}>
            <Text style={styles.rowLabel}>Supported Languages</Text>
            <Text style={styles.rowValue}>Sinhala, Tamil, English</Text>
          </View>
          <View style={[styles.row, styles.borderTop]}>
            <Text style={styles.rowLabel}>API Endpoint</Text>
            <Text style={styles.rowValue} numberOfLines={1}>
              {baseUrl}
            </Text>
          </View>
        </View>
      </View>

      {/* AI Controls Status */}
      <View style={styles.section}>
        <Text style={styles.sectionHeader}>AI ASSISTANT POLICY</Text>
        <View style={styles.card}>
          <View style={styles.row}>
            <View style={styles.aiLabelCol}>
              <Text style={styles.rowLabelBold}>Human-in-the-Loop</Text>
              <Text style={styles.rowSubtext}>All AI suggestions require agent approval</Text>
            </View>
            <View style={styles.activePill}>
              <Text style={styles.activePillText}>ENFORCED</Text>
            </View>
          </View>
          <View style={[styles.row, styles.borderTop]}>
            <View style={styles.aiLabelCol}>
              <Text style={styles.rowLabelBold}>Emergency Kill-Switch</Text>
              <Text style={styles.rowSubtext}>Tenant safety kill-switch operational</Text>
            </View>
            <View style={styles.readyPill}>
              <Text style={styles.readyPillText}>READY</Text>
            </View>
          </View>
        </View>
      </View>

      {/* Demo Data Quick Action */}
      <View style={styles.section}>
        <Text style={styles.sectionHeader}>DEVELOPER DEMO DATA</Text>
        <TouchableOpacity
          style={styles.seedActionButton}
          onPress={handleSeedData}
          disabled={seeding}
        >
          {seeding ? (
            <ActivityIndicator size="small" color="#2563EB" />
          ) : (
            <>
              <Ionicons name="sparkles" size={18} color="#2563EB" />
              <Text style={styles.seedActionText}>Re-populate Demo Store Data</Text>
            </>
          )}
        </TouchableOpacity>
      </View>

      {/* Sign Out */}
      <TouchableOpacity style={styles.signOutButton} onPress={handleSignOut}>
        <Ionicons name="log-out-outline" size={20} color="#DC2626" />
        <Text style={styles.signOutText}>Sign Out of Workspace</Text>
      </TouchableOpacity>

      <Text style={styles.footerNote}>Orbisly AI Social Commerce CRM v1.0.0</Text>
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#F9FAFB',
  },
  content: {
    padding: 16,
    paddingBottom: 32,
  },
  userCard: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    padding: 16,
    borderRadius: 14,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    marginBottom: 20,
  },
  avatar: {
    width: 54,
    height: 54,
    borderRadius: 27,
    backgroundColor: '#2563EB',
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 14,
  },
  avatarText: {
    color: '#FFFFFF',
    fontSize: 20,
    fontWeight: '700',
  },
  userInfo: {
    flex: 1,
  },
  userName: {
    fontSize: 17,
    fontWeight: '700',
    color: '#111827',
  },
  userEmail: {
    fontSize: 13,
    color: '#6B7280',
    marginTop: 2,
  },
  roleBadge: {
    alignSelf: 'flex-start',
    backgroundColor: '#EFF6FF',
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 6,
    marginTop: 6,
  },
  roleText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#2563EB',
  },
  section: {
    marginBottom: 20,
  },
  sectionHeader: {
    fontSize: 11,
    fontWeight: '700',
    color: '#6B7280',
    marginBottom: 8,
    marginLeft: 4,
    letterSpacing: 0.5,
  },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    overflow: 'hidden',
  },
  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: 14,
  },
  borderTop: {
    borderTopWidth: 1,
    borderTopColor: '#F3F4F6',
  },
  rowLabel: {
    fontSize: 14,
    color: '#4B5563',
  },
  rowLabelBold: {
    fontSize: 14,
    fontWeight: '600',
    color: '#111827',
  },
  rowSubtext: {
    fontSize: 12,
    color: '#9CA3AF',
    marginTop: 2,
  },
  rowValue: {
    fontSize: 14,
    fontWeight: '500',
    color: '#111827',
    maxWidth: '55%',
  },
  aiLabelCol: {
    flex: 1,
    marginRight: 8,
  },
  activePill: {
    backgroundColor: '#DCFCE7',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 6,
  },
  activePillText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#15803D',
  },
  readyPill: {
    backgroundColor: '#EFF6FF',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 6,
  },
  readyPillText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#2563EB',
  },
  seedActionButton: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#EFF6FF',
    borderWidth: 1,
    borderColor: '#BFDBFE',
    padding: 13,
    borderRadius: 10,
  },
  seedActionText: {
    color: '#2563EB',
    fontSize: 14,
    fontWeight: '600',
    marginLeft: 8,
  },
  signOutButton: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#FEE2E2',
    padding: 14,
    borderRadius: 10,
    marginTop: 12,
  },
  signOutText: {
    color: '#DC2626',
    fontSize: 15,
    fontWeight: '600',
    marginLeft: 8,
  },
  footerNote: {
    textAlign: 'center',
    fontSize: 12,
    color: '#9CA3AF',
    marginTop: 24,
  },
});
