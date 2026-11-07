import React, { useState, useEffect, useRef } from 'react';
import {
  View,
  Text,
  FlatList,
  TextInput,
  TouchableOpacity,
  StyleSheet,
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Alert,
  Switch,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Api } from '../services/api';
import { Storage } from '../services/storage';
import { Conversation, Message } from '../types';

interface Props {
  route: { params: { conversation: Conversation } };
  navigation: any;
}

export const ChatScreen: React.FC<Props> = ({ route, navigation }) => {
  const { conversation } = route.params;
  const [messages, setMessages] = useState<Message[]>([]);
  const [inputText, setInputText] = useState('');
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [aiLoading, setAiLoading] = useState(false);
  const [autoPilot, setAutoPilot] = useState(true); // Default to Auto-Pilot ON per user request!
  const [autoReplyingNotice, setAutoReplyingNotice] = useState(false);
  const [aiSuggestion, setAiSuggestion] = useState<{
    suggestedReply: string;
    detectedLanguage: string;
    confidence: number;
    intent: string;
  } | null>(null);

  const flatListRef = useRef<FlatList>(null);

  useEffect(() => {
    // Load saved auto-pilot preference
    Storage.getAutoReply().then((val) => {
      if (val !== null && val !== undefined) {
        // If user explicitly configured it, honor it; otherwise default true
        setAutoPilot(val);
      }
    });
  }, []);

  const toggleAutoPilot = async (val: boolean) => {
    setAutoPilot(val);
    await Storage.saveAutoReply(val);
    if (val) {
      Alert.alert(
        '🤖 AI Auto-Pilot Enabled',
        'Customer messages will now receive instant, automated AI replies based on your store catalog & business knowledge.'
      );
    } else {
      Alert.alert(
        'Human Review Mode',
        'AI will provide suggestions, but requires you to tap "Approve & Send" before sending.'
      );
    }
  };

  const fetchMessages = async () => {
    try {
      const data = await Api.conversations.getMessages(conversation.id);
      setMessages(data || []);

      // If the latest message is inbound, trigger AI suggestion / auto-reply
      const lastMsg = (data || [])[(data || []).length - 1];
      if (lastMsg && lastMsg.direction === 'INBOUND') {
        const textToAnalyze = lastMsg.body || lastMsg.content;
        if (textToAnalyze) {
          fetchAiSuggestion(textToAnalyze);
        }
      }
    } catch (err) {
      console.warn('Failed to load messages:', err);
    } finally {
      setLoading(false);
    }
  };

  const fetchAiSuggestion = async (customerMessage: string) => {
    try {
      setAiLoading(true);
      const res = await Api.ai.preview(customerMessage, 'si', conversation.id);
      if (res && res.suggestedReply) {
        if (autoPilot) {
          // AUTO-PILOT MODE: Automatically send reply without human intervention!
          setAutoReplyingNotice(true);
          setTimeout(async () => {
            try {
              const newMsg = await Api.conversations.sendMessage(
                conversation.id,
                res.suggestedReply,
                'OUTBOUND'
              );
              setMessages((prev) => [...prev, newMsg]);
              setAiSuggestion(null);
            } catch (err) {
              console.warn('Auto-reply failed:', err);
            } finally {
              setAutoReplyingNotice(false);
            }
          }, 800);
        } else {
          // Human-in-the-loop mode
          setAiSuggestion({
            suggestedReply: res.suggestedReply,
            detectedLanguage: res.detectedLanguage || 'si',
            confidence: res.confidence || 0.92,
            intent: res.intent || 'INQUIRY',
          });
        }
      }
    } catch (err) {
      console.warn('AI suggestion error:', err);
    } finally {
      setAiLoading(false);
    }
  };

  useEffect(() => {
    // This legacy component is not mounted by Expo Router; the effect starts an async fetch.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    fetchMessages();
  }, [conversation.id]);

  const handleSendMessage = async (textToSend?: string) => {
    const text = (textToSend || inputText).trim();
    if (!text) return;

    try {
      setSending(true);
      const newMsg = await Api.conversations.sendMessage(conversation.id, text, 'OUTBOUND');
      setMessages((prev) => [...prev, newMsg]);
      setInputText('');
      setAiSuggestion(null);
    } catch (err: any) {
      Alert.alert('Send Failed', err?.message || 'Could not send message');
    } finally {
      setSending(false);
    }
  };

  const handleSimulateInboundCustomerMessage = async () => {
    const samples = [
      'Denim eke Size 32 thiyenawada? Colombo delivery charge eka kiyada?',
      'Polo T-shirt eke Black M size eka thiyenawada? Price eka kiyada?',
      'Online transfer karanna puluwan bank account details ewanna puluwanda?',
      'Order eka danna details tika kiyanna puluwanda?',
    ];
    const randomMsg = samples[Math.floor(Math.random() * samples.length)];

    try {
      setSending(true);
      const newMsg = await Api.conversations.sendMessage(conversation.id, randomMsg, 'INBOUND');
      setMessages((prev) => [...prev, newMsg]);
      // Trigger AI reply (which will auto-reply if autoPilot is ON!)
      fetchAiSuggestion(randomMsg);
    } catch (err: any) {
      Alert.alert('Error', err?.message || 'Could not simulate message');
    } finally {
      setSending(false);
    }
  };

  const handleApproveAiReply = () => {
    if (aiSuggestion) {
      handleSendMessage(aiSuggestion.suggestedReply);
    }
  };

  const handleEditAiReply = () => {
    if (aiSuggestion) {
      setInputText(aiSuggestion.suggestedReply);
    }
  };

  const renderMessageItem = ({ item }: { item: Message }) => {
    const isInbound = item.direction === 'INBOUND';
    const messageContent = (item as any).body || item.content || '';

    return (
      <View
        style={[
          styles.messageRow,
          isInbound ? styles.messageRowInbound : styles.messageRowOutbound,
        ]}
      >
        <View
          style={[
            styles.messageBubble,
            isInbound ? styles.bubbleInbound : styles.bubbleOutbound,
          ]}
        >
          <Text style={[styles.messageText, isInbound ? styles.textInbound : styles.textOutbound]}>
            {messageContent}
          </Text>
          <View style={styles.messageFooter}>
            <Text
              style={[
                styles.messageTime,
                isInbound ? styles.timeInbound : styles.timeOutbound,
              ]}
            >
              {item.createdAt
                ? new Date(item.createdAt).toLocaleTimeString([], {
                    hour: '2-digit',
                    minute: '2-digit',
                  })
                : ''}
            </Text>
            {!isInbound && (
              <Ionicons
                name="checkmark-done"
                size={14}
                color="#BFDBFE"
                style={{ marginLeft: 4 }}
              />
            )}
          </View>
        </View>
      </View>
    );
  };

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      keyboardVerticalOffset={Platform.OS === 'ios' ? 90 : 0}
    >
      {/* Top Banner with Auto-Pilot Switch & Simulation */}
      <View style={styles.topControlBar}>
        <View style={styles.autoPilotGroup}>
          <Ionicons
            name={autoPilot ? 'flash' : 'flash-off-outline'}
            size={16}
            color={autoPilot ? '#16A34A' : '#9CA3AF'}
          />
          <Text style={[styles.autoPilotLabel, autoPilot && styles.autoPilotActiveLabel]}>
            Auto-Reply {autoPilot ? 'ON' : 'OFF'}
          </Text>
          <Switch
            value={autoPilot}
            onValueChange={toggleAutoPilot}
            trackColor={{ false: '#D1D5DB', true: '#86EFAC' }}
            thumbColor={autoPilot ? '#16A34A' : '#F3F4F6'}
            style={{ transform: [{ scaleX: 0.8 }, { scaleY: 0.8 }] }}
          />
        </View>

        <TouchableOpacity style={styles.simActionBtn} onPress={handleSimulateInboundCustomerMessage}>
          <Ionicons name="chatbubble-ellipses" size={13} color="#2563EB" />
          <Text style={styles.simActionText}>Simulate Inbound</Text>
        </TouchableOpacity>
      </View>

      {/* Auto-Replying Live Status Strip */}
      {autoReplyingNotice && (
        <View style={styles.autoReplyingBar}>
          <ActivityIndicator size="small" color="#16A34A" />
          <Text style={styles.autoReplyingText}>
            🤖 AI Agent is automatically answering the customer...
          </Text>
        </View>
      )}

      {/* Messages List */}
      {loading ? (
        <View style={styles.centered}>
          <ActivityIndicator size="large" color="#2563EB" />
        </View>
      ) : (
        <FlatList
          ref={flatListRef}
          data={messages}
          keyExtractor={(item) => item.id || Math.random().toString()}
          renderItem={renderMessageItem}
          contentContainerStyle={styles.messagesContainer}
          onContentSizeChange={() => flatListRef.current?.scrollToEnd({ animated: true })}
        />
      )}

      {/* AI Assistant Suggestion Box (Shown only when Auto-Pilot is OFF) */}
      {aiLoading && !autoPilot ? (
        <View style={styles.aiLoadingBox}>
          <ActivityIndicator size="small" color="#6366F1" />
          <Text style={styles.aiLoadingText}>AI analyzing message & drafting reply...</Text>
        </View>
      ) : aiSuggestion && !autoPilot ? (
        <View style={styles.aiSuggestionBox}>
          <View style={styles.aiHeader}>
            <View style={styles.aiBadge}>
              <Ionicons name="sparkles" size={14} color="#6366F1" />
              <Text style={styles.aiBadgeText}>AI Suggested Reply</Text>
            </View>
            <View style={styles.aiMetaRow}>
              <Text style={styles.aiConfidenceText}>
                {Math.round(aiSuggestion.confidence * 100)}% match
              </Text>
              <TouchableOpacity style={{ marginLeft: 10 }} onPress={() => setAiSuggestion(null)}>
                <Ionicons name="close" size={18} color="#9CA3AF" />
              </TouchableOpacity>
            </View>
          </View>

          <Text style={styles.aiReplyText}>{aiSuggestion.suggestedReply}</Text>

          <View style={styles.aiActionsRow}>
            <TouchableOpacity style={styles.aiApproveBtn} onPress={handleApproveAiReply}>
              <Ionicons name="checkmark" size={16} color="#FFFFFF" />
              <Text style={styles.aiApproveBtnText}>Approve & Send</Text>
            </TouchableOpacity>

            <TouchableOpacity style={styles.aiEditBtn} onPress={handleEditAiReply}>
              <Ionicons name="pencil-outline" size={14} color="#4F46E5" />
              <Text style={styles.aiEditBtnText}>Edit</Text>
            </TouchableOpacity>
          </View>
        </View>
      ) : null}

      {/* Manual Input Bar */}
      <View style={styles.inputBar}>
        <TextInput
          style={styles.textInput}
          placeholder="Type message manually..."
          placeholderTextColor="#9CA3AF"
          value={inputText}
          onChangeText={setInputText}
          multiline
        />
        <TouchableOpacity
          style={[styles.sendButton, (!inputText.trim() || sending) && styles.disabledSend]}
          onPress={() => handleSendMessage()}
          disabled={!inputText.trim() || sending}
        >
          {sending ? (
            <ActivityIndicator size="small" color="#FFFFFF" />
          ) : (
            <Ionicons name="send" size={18} color="#FFFFFF" />
          )}
        </TouchableOpacity>
      </View>
    </KeyboardAvoidingView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#F3F4F6',
  },
  topControlBar: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 6,
    backgroundColor: '#FFFFFF',
    borderBottomWidth: 1,
    borderBottomColor: '#E5E7EB',
  },
  autoPilotGroup: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  autoPilotLabel: {
    fontSize: 12,
    fontWeight: '600',
    color: '#6B7280',
    marginLeft: 5,
    marginRight: 2,
  },
  autoPilotActiveLabel: {
    color: '#16A34A',
    fontWeight: '700',
  },
  simActionBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#EFF6FF',
    paddingHorizontal: 9,
    paddingVertical: 5,
    borderRadius: 6,
  },
  simActionText: {
    fontSize: 11,
    fontWeight: '600',
    color: '#2563EB',
    marginLeft: 4,
  },
  autoReplyingBar: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#DCFCE7',
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderBottomWidth: 1,
    borderBottomColor: '#BBF7D0',
  },
  autoReplyingText: {
    fontSize: 12,
    color: '#15803D',
    fontWeight: '600',
    marginLeft: 8,
  },
  centered: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  messagesContainer: {
    padding: 16,
    paddingBottom: 8,
  },
  messageRow: {
    flexDirection: 'row',
    marginBottom: 10,
  },
  messageRowInbound: {
    justifyContent: 'flex-start',
  },
  messageRowOutbound: {
    justifyContent: 'flex-end',
  },
  messageBubble: {
    maxWidth: '80%',
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 16,
  },
  bubbleInbound: {
    backgroundColor: '#FFFFFF',
    borderBottomLeftRadius: 4,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.05,
    shadowRadius: 2,
    elevation: 1,
  },
  bubbleOutbound: {
    backgroundColor: '#2563EB',
    borderBottomRightRadius: 4,
  },
  messageText: {
    fontSize: 15,
    lineHeight: 21,
  },
  textInbound: {
    color: '#1F2937',
  },
  textOutbound: {
    color: '#FFFFFF',
  },
  messageFooter: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    alignItems: 'center',
    marginTop: 4,
  },
  messageTime: {
    fontSize: 11,
  },
  timeInbound: {
    color: '#9CA3AF',
  },
  timeOutbound: {
    color: '#DBEAFE',
  },

  // AI Box Styles
  aiLoadingBox: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 10,
    backgroundColor: '#EEF2FF',
    borderTopWidth: 1,
    borderTopColor: '#C7D2FE',
  },
  aiLoadingText: {
    fontSize: 12,
    color: '#4F46E5',
    marginLeft: 8,
    fontStyle: 'italic',
  },
  aiSuggestionBox: {
    backgroundColor: '#FFFFFF',
    borderTopLeftRadius: 16,
    borderTopRightRadius: 16,
    padding: 14,
    borderTopWidth: 2,
    borderTopColor: '#6366F1',
    shadowColor: '#6366F1',
    shadowOffset: { width: 0, height: -2 },
    shadowOpacity: 0.1,
    shadowRadius: 6,
    elevation: 4,
  },
  aiHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  aiBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#EEF2FF',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 6,
  },
  aiBadgeText: {
    fontSize: 12,
    fontWeight: '700',
    color: '#4F46E5',
    marginLeft: 4,
  },
  aiMetaRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  aiConfidenceText: {
    fontSize: 11,
    color: '#6B7280',
  },
  aiReplyText: {
    fontSize: 14,
    color: '#1F2937',
    lineHeight: 20,
    marginBottom: 10,
  },
  aiActionsRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  aiApproveBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#4F46E5',
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 8,
    marginRight: 8,
  },
  aiApproveBtnText: {
    color: '#FFFFFF',
    fontSize: 13,
    fontWeight: '600',
    marginLeft: 4,
  },
  aiEditBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#EEF2FF',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
  },
  aiEditBtnText: {
    color: '#4F46E5',
    fontSize: 13,
    fontWeight: '600',
    marginLeft: 4,
  },

  // Input Bar
  inputBar: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderTopWidth: 1,
    borderTopColor: '#E5E7EB',
  },
  textInput: {
    flex: 1,
    minHeight: 40,
    maxHeight: 100,
    backgroundColor: '#F9FAFB',
    borderRadius: 20,
    paddingHorizontal: 16,
    paddingVertical: 8,
    fontSize: 14,
    color: '#111827',
    borderWidth: 1,
    borderColor: '#E5E7EB',
  },
  sendButton: {
    width: 42,
    height: 42,
    borderRadius: 21,
    backgroundColor: '#2563EB',
    justifyContent: 'center',
    alignItems: 'center',
    marginLeft: 8,
  },
  disabledSend: {
    opacity: 0.4,
  },
});
