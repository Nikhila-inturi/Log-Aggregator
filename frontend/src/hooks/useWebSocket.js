import { useEffect, useRef } from 'react';
import { useDispatch } from 'react-redux';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { addLiveLog } from '../store';

export const useWebSocket = () => {
  const dispatch = useDispatch();
  const clientRef = useRef(null);

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
      connectHeaders: { Authorization: `Bearer ${localStorage.getItem('token')}` },
      reconnectDelay: 5000,
      onConnect: () => {
        // Subscribe to all incoming logs
        client.subscribe('/topic/logs', (msg) => {
          const event = JSON.parse(msg.body);
          if (event.logEntry) dispatch(addLiveLog(event.logEntry));
        });
      },
    });
    client.activate();
    clientRef.current = client;
    return () => clientRef.current?.deactivate();
  }, [dispatch]);
};
