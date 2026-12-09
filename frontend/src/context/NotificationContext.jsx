import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import api, { resolveBackendOrigin } from '../api/client';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';

const NotificationContext = createContext(null);

export function NotificationProvider({ children }) {
  const { user, token } = useAuth();
  const { addToast } = useToast();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [wsConnected, setWsConnected] = useState(false);

  const fetchNotifications = useCallback(async () => {
    if (!token) return;
    try {
      const [listRes, countRes] = await Promise.all([
        api.get('/notifications?page=0&size=20'),
        api.get('/notifications/unread-count'),
      ]);
      setNotifications(listRes.data?.data?.content || []);
      setUnreadCount(countRes.data?.data?.unreadCount || 0);
    } catch {
      // silent fallback
    }
  }, [token]);

  useEffect(() => {
    if (!user || !token) {
      setNotifications([]);
      setUnreadCount(0);
      setWsConnected(false);
      return;
    }

    fetchNotifications();

    const backendOrigin = resolveBackendOrigin();
    const wsUrl =
      import.meta.env.VITE_WS_URL || (backendOrigin ? `${backendOrigin}/ws` : '/ws');
    let stompClient = null;
    try {
      stompClient = new Client({
        webSocketFactory: () => new SockJS(wsUrl),
        reconnectDelay: 8000,
        onConnect: () => {
          setWsConnected(true);
          stompClient.subscribe(`/topic/notifications/${user.id}`, (message) => {
            try {
              const incoming = JSON.parse(message.body);
              setNotifications((prev) => [incoming, ...prev]);
              setUnreadCount((c) => c + 1);
              addToast(incoming.title, 'info');
            } catch {
              // ignore malformed frame
            }
          });
        },
        onDisconnect: () => setWsConnected(false),
        onStompError: () => setWsConnected(false),
      });
      stompClient.activate();
    } catch {
      setWsConnected(false);
    }

    // Fallback polling every 20s in case WebSocket is unavailable
    const poll = setInterval(fetchNotifications, 20000);

    return () => {
      clearInterval(poll);
      if (stompClient) {
        stompClient.deactivate();
      }
    };
  }, [user, token, fetchNotifications, addToast]);

  const markAsRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
    setUnreadCount((c) => Math.max(0, c - 1));
  };

  const markAllAsRead = async () => {
    await api.patch('/notifications/read-all');
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
    setUnreadCount(0);
  };

  return (
    <NotificationContext.Provider
      value={{ notifications, unreadCount, wsConnected, fetchNotifications, markAsRead, markAllAsRead }}
    >
      {children}
    </NotificationContext.Provider>
  );
}

export function useNotifications() {
  return useContext(NotificationContext);
}
