import { configureStore, createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import axios from 'axios';

// ─── Axios instance ───────────────────────────────────────────────────────────
const api = axios.create({ baseURL: 'http://localhost:8080' });
api.interceptors.request.use(c => {
  const token = localStorage.getItem('token');
  if (token) c.headers.Authorization = `Bearer ${token}`;
  return c;
});
api.interceptors.response.use(r => r, e => {
  if (e.response?.status === 401) { localStorage.removeItem('token'); window.location.href = '/'; }
  return Promise.reject(e);
});
export { api };

// ─── Auth slice ───────────────────────────────────────────────────────────────
export const login = createAsyncThunk('auth/login', async (creds, { rejectWithValue }) => {
  try {
    const r = await api.post('/api/v1/auth/login', creds);
    localStorage.setItem('token', r.data.token);
    return r.data;
  } catch (e) { return rejectWithValue('Invalid credentials'); }
});

const authSlice = createSlice({
  name: 'auth',
  initialState: { token: localStorage.getItem('token'), username: null, loading: false, error: null },
  reducers: {
    logout: s => { s.token = null; s.username = null; localStorage.removeItem('token'); }
  },
  extraReducers: b => {
    b.addCase(login.pending, s => { s.loading = true; s.error = null; })
     .addCase(login.fulfilled, (s, a) => { s.loading = false; s.token = a.payload.token; s.username = a.payload.username; })
     .addCase(login.rejected, (s, a) => { s.loading = false; s.error = a.payload; });
  }
});
export const { logout } = authSlice.actions;

// ─── Logs slice ───────────────────────────────────────────────────────────────
export const fetchLogs = createAsyncThunk('logs/search', async (params) => {
  const r = await api.get('/api/v1/logs/search', { params });
  return r.data;
});
export const fetchStats = createAsyncThunk('logs/stats', async () => {
  const r = await api.get('/api/v1/logs/stats');
  return r.data;
});
export const fetchServices = createAsyncThunk('logs/services', async () => {
  const r = await api.get('/api/v1/logs/services');
  return r.data;
});

const logsSlice = createSlice({
  name: 'logs',
  initialState: {
    items: [], totalHits: 0, page: 0, totalPages: 0,
    stats: null, services: [], loading: false, error: null,
    liveBuffer: [],  // holds last 50 real-time log entries from WebSocket
  },
  reducers: {
    addLiveLog: (s, a) => {
      s.liveBuffer.unshift(a.payload);
      if (s.liveBuffer.length > 50) s.liveBuffer.pop();
      // Update stats counters in real time
      if (s.stats) {
        s.stats.totalLogs++;
        const lvl = a.payload.level;
        if (lvl === 'ERROR') s.stats.errorCount++;
        else if (lvl === 'WARN') s.stats.warnCount++;
        else if (lvl === 'INFO') s.stats.infoCount++;
        else if (lvl === 'DEBUG') s.stats.debugCount++;
      }
    },
  },
  extraReducers: b => {
    b.addCase(fetchLogs.pending, s => { s.loading = true; })
     .addCase(fetchLogs.fulfilled, (s, a) => {
       s.loading = false;
       s.items = a.payload.logs;
       s.totalHits = a.payload.totalHits;
       s.page = a.payload.page;
       s.totalPages = a.payload.totalPages;
     })
     .addCase(fetchLogs.rejected, (s, a) => { s.loading = false; s.error = a.error.message; })
     .addCase(fetchStats.fulfilled, (s, a) => { s.stats = a.payload; })
     .addCase(fetchServices.fulfilled, (s, a) => { s.services = a.payload; });
  }
});
export const { addLiveLog } = logsSlice.actions;

// ─── Store ────────────────────────────────────────────────────────────────────
export const store = configureStore({
  reducer: { auth: authSlice.reducer, logs: logsSlice.reducer }
});
