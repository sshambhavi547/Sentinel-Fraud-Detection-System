import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

export function connectSocket({ onTransaction, onAlert, onConnect, onDisconnect }) {
  const client = new Client({
    webSocketFactory: () => new SockJS(`${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'}/ws`),
    reconnectDelay: 3000,
    onConnect: () => {
      onConnect?.();
      client.subscribe('/topic/transactions', (message) => {
        onTransaction?.(JSON.parse(message.body));
      });
      client.subscribe('/topic/alerts', (message) => {
        onAlert?.(JSON.parse(message.body));
      });
    },
    onDisconnect: () => onDisconnect?.(),
    onWebSocketClose: () => onDisconnect?.(),
  });

  client.activate();
  return client;
}
