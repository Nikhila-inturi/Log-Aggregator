import React, { useEffect, useState } from 'react';
import { Provider, useDispatch, useSelector } from 'react-redux';
import { store, login, logout, fetchLogs, fetchStats, fetchServices } from './store';
import { useWebSocket } from './hooks/useWebSocket';

// ─── Constants ────────────────────────────────────────────────────────────────
const LEVEL_STYLES = {
  ERROR: { bg: '#fee2e2', color: '#991b1b', border: '#fca5a5' },
  WARN:  { bg: '#fef9c3', color: '#854d0e', border: '#fde047' },
  INFO:  { bg: '#dbeafe', color: '#1e40af', border: '#93c5fd' },
  DEBUG: { bg: '#f3f4f6', color: '#374151', border: '#d1d5db' },
};

const LevelBadge = ({ level }) => {
  const s = LEVEL_STYLES[level] || LEVEL_STYLES.DEBUG;
  return (
    <span style={{ padding: '2px 8px', borderRadius: '4px', fontSize: '11px', fontWeight: '700',
      backgroundColor: s.bg, color: s.color, border: `1px solid ${s.border}`, letterSpacing: '0.05em' }}>
      {level}
    </span>
  );
};

const formatTime = ts => ts ? new Date(ts).toLocaleTimeString() : '';

// ─── Stats Bar ────────────────────────────────────────────────────────────────
const StatsBar = () => {
  const stats = useSelector(s => s.logs.stats);
  const cards = [
    { label: 'Total Logs', value: stats?.totalLogs, color: '#6366f1' },
    { label: 'Errors',     value: stats?.errorCount, color: '#ef4444' },
    { label: 'Warnings',   value: stats?.warnCount,  color: '#f59e0b' },
    { label: 'Info',       value: stats?.infoCount,  color: '#3b82f6' },
    { label: 'Debug',      value: stats?.debugCount, color: '#9ca3af' },
  ];
  return (
    <div style={{ display: 'flex', gap: '12px', flexWrap: 'wrap', marginBottom: '24px' }}>
      {cards.map(c => (
        <div key={c.label} style={{ background: 'white', borderRadius: '10px', padding: '16px 20px',
          boxShadow: '0 1px 6px rgba(0,0,0,0.06)', borderLeft: `4px solid ${c.color}`, minWidth: '130px' }}>
          <div style={{ fontSize: '26px', fontWeight: '700', color: '#111' }}>{c.value ?? '—'}</div>
          <div style={{ fontSize: '12px', color: '#6b7280', marginTop: '2px' }}>{c.label}</div>
        </div>
      ))}
    </div>
  );
};

// ─── Search Bar ───────────────────────────────────────────────────────────────
const SearchBar = ({ onSearch }) => {
  const services = useSelector(s => s.logs.services);
  const [filters, setFilters] = useState({ keyword: '', serviceName: '', level: '', environment: '' });

  const handleSearch = () => onSearch({ ...filters, page: 0, size: 20 });

  const inputStyle = { padding: '8px 12px', border: '1px solid #d1d5db', borderRadius: '8px', fontSize: '13px', background: 'white' };
  const selectStyle = { ...inputStyle, cursor: 'pointer' };

  return (
    <div style={{ background: 'white', borderRadius: '12px', padding: '16px 20px',
      boxShadow: '0 1px 6px rgba(0,0,0,0.06)', marginBottom: '16px',
      display: 'flex', gap: '10px', alignItems: 'center', flexWrap: 'wrap' }}>
      <input
        style={{ ...inputStyle, flex: 1, minWidth: '200px' }}
        placeholder="Search logs — e.g. NullPointerException..."
        value={filters.keyword}
        onChange={e => setFilters({ ...filters, keyword: e.target.value })}
        onKeyDown={e => e.key === 'Enter' && handleSearch()}
      />
      <select style={selectStyle} value={filters.serviceName}
        onChange={e => setFilters({ ...filters, serviceName: e.target.value })}>
        <option value="">All Services</option>
        {services.map(s => <option key={s} value={s}>{s}</option>)}
      </select>
      <select style={selectStyle} value={filters.level}
        onChange={e => setFilters({ ...filters, level: e.target.value })}>
        <option value="">All Levels</option>
        {['ERROR', 'WARN', 'INFO', 'DEBUG'].map(l => <option key={l} value={l}>{l}</option>)}
      </select>
      <select style={selectStyle} value={filters.environment}
        onChange={e => setFilters({ ...filters, environment: e.target.value })}>
        <option value="">All Environments</option>
        {['dev', 'staging', 'prod'].map(e => <option key={e} value={e}>{e}</option>)}
      </select>
      <button onClick={handleSearch}
        style={{ padding: '8px 20px', background: '#4f46e5', color: 'white', border: 'none',
          borderRadius: '8px', fontSize: '13px', fontWeight: '600', cursor: 'pointer' }}>
        Search
      </button>
    </div>
  );
};

// ─── Log Table ────────────────────────────────────────────────────────────────
const LogTable = ({ logs, loading }) => {
  const [expanded, setExpanded] = useState(null);

  if (loading) return <div style={{ padding: '40px', textAlign: 'center', color: '#9ca3af' }}>Searching...</div>;

  return (
    <div style={{ background: 'white', borderRadius: '12px', boxShadow: '0 1px 6px rgba(0,0,0,0.06)', overflow: 'hidden' }}>
      <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '13px' }}>
        <thead>
          <tr style={{ background: '#f9fafb' }}>
            {['Time', 'Service', 'Env', 'Level', 'Message', 'Trace ID'].map(h => (
              <th key={h} style={{ padding: '11px 14px', textAlign: 'left', fontSize: '11px',
                fontWeight: '600', color: '#6b7280', textTransform: 'uppercase', letterSpacing: '0.05em',
                borderBottom: '1px solid #f3f4f6' }}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {logs.map((log, i) => (
            <React.Fragment key={log.id || i}>
              <tr
                onClick={() => setExpanded(expanded === log.id ? null : log.id)}
                style={{ borderBottom: '1px solid #f9fafb', cursor: 'pointer',
                  background: log.level === 'ERROR' ? '#fff5f5' : i % 2 === 0 ? 'white' : '#fafafa',
                  ':hover': { background: '#f3f4f6' } }}>
                <td style={{ padding: '10px 14px', color: '#6b7280', whiteSpace: 'nowrap' }}>{formatTime(log.timestamp)}</td>
                <td style={{ padding: '10px 14px', fontWeight: '500', color: '#111' }}>{log.serviceName}</td>
                <td style={{ padding: '10px 14px' }}>
                  <span style={{ fontSize: '11px', background: '#f3f4f6', padding: '2px 6px', borderRadius: '4px', color: '#374151' }}>
                    {log.environment}
                  </span>
                </td>
                <td style={{ padding: '10px 14px' }}><LevelBadge level={log.level} /></td>
                <td style={{ padding: '10px 14px', color: '#374151', maxWidth: '400px',
                  overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {log.message}
                </td>
                <td style={{ padding: '10px 14px', color: '#9ca3af', fontFamily: 'monospace', fontSize: '11px' }}>
                  {log.traceId?.substring(0, 16)}...
                </td>
              </tr>
              {expanded === log.id && (
                <tr>
                  <td colSpan={6} style={{ padding: '0 14px 14px', background: '#f9fafb' }}>
                    <div style={{ background: '#1e1e2e', borderRadius: '8px', padding: '16px', marginTop: '8px' }}>
                      <div style={{ color: '#cdd6f4', fontSize: '12px', marginBottom: '8px' }}>
                        <strong style={{ color: '#89b4fa' }}>Full message:</strong> {log.message}
                      </div>
                      <div style={{ color: '#cdd6f4', fontSize: '12px', marginBottom: '8px' }}>
                        <strong style={{ color: '#89b4fa' }}>Trace ID:</strong> {log.traceId}
                      </div>
                      <div style={{ color: '#cdd6f4', fontSize: '12px', marginBottom: '8px' }}>
                        <strong style={{ color: '#89b4fa' }}>Host:</strong> {log.host}
                      </div>
                      {log.stackTrace && (
                        <div>
                          <strong style={{ color: '#f38ba8', fontSize: '12px' }}>Stack Trace:</strong>
                          <pre style={{ color: '#f38ba8', fontSize: '11px', marginTop: '6px',
                            whiteSpace: 'pre-wrap', wordBreak: 'break-all' }}>{log.stackTrace}</pre>
                        </div>
                      )}
                    </div>
                  </td>
                </tr>
              )}
            </React.Fragment>
          ))}
        </tbody>
      </table>
      {logs.length === 0 && (
        <div style={{ padding: '40px', textAlign: 'center', color: '#9ca3af' }}>No logs found</div>
      )}
    </div>
  );
};

// ─── Live Feed ────────────────────────────────────────────────────────────────
const LiveFeed = () => {
  const liveBuffer = useSelector(s => s.logs.liveBuffer);
  return (
    <div style={{ background: 'white', borderRadius: '12px', boxShadow: '0 1px 6px rgba(0,0,0,0.06)',
      overflow: 'hidden', marginTop: '20px' }}>
      <div style={{ padding: '14px 20px', borderBottom: '1px solid #f3f4f6', display: 'flex', alignItems: 'center', gap: '8px' }}>
        <span style={{ width: '8px', height: '8px', borderRadius: '50%', background: '#22c55e',
          display: 'inline-block', animation: 'pulse 1.5s infinite' }} />
        <h3 style={{ margin: 0, fontSize: '14px', fontWeight: '600', color: '#111' }}>Live Feed</h3>
        <span style={{ fontSize: '12px', color: '#9ca3af' }}>— real-time via WebSocket</span>
        <style>{`@keyframes pulse { 0%,100%{opacity:1} 50%{opacity:0.3} }`}</style>
      </div>
      <div style={{ maxHeight: '300px', overflowY: 'auto', fontFamily: 'monospace', fontSize: '12px' }}>
        {liveBuffer.length === 0 ? (
          <div style={{ padding: '20px', color: '#9ca3af', textAlign: 'center' }}>Waiting for logs...</div>
        ) : liveBuffer.map((log, i) => {
          const s = LEVEL_STYLES[log.level] || LEVEL_STYLES.DEBUG;
          return (
            <div key={i} style={{ padding: '7px 16px', borderBottom: '1px solid #f9fafb',
              display: 'flex', gap: '10px', alignItems: 'flex-start',
              background: log.level === 'ERROR' ? '#fff5f5' : 'transparent' }}>
              <span style={{ color: '#9ca3af', whiteSpace: 'nowrap' }}>{formatTime(log.timestamp)}</span>
              <span style={{ color: s.color, fontWeight: '700', minWidth: '40px' }}>{log.level}</span>
              <span style={{ color: '#6366f1', minWidth: '120px' }}>{log.serviceName}</span>
              <span style={{ color: '#374151' }}>{log.message}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
};

// ─── Dashboard ────────────────────────────────────────────────────────────────
const Dashboard = () => {
  const dispatch = useDispatch();
  const { items, loading, totalHits } = useSelector(s => s.logs);
  const username = useSelector(s => s.auth.username);

  useWebSocket();

  useEffect(() => {
    dispatch(fetchStats());
    dispatch(fetchServices());
    dispatch(fetchLogs({ page: 0, size: 20 }));
  }, [dispatch]);

  return (
    <div style={{ minHeight: '100vh', background: '#f9fafb' }}>
      <div style={{ background: 'white', borderBottom: '1px solid #e5e7eb', padding: '0 32px' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', height: '56px' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
            <div style={{ width: '26px', height: '26px', background: '#4f46e5', borderRadius: '6px',
              display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <span style={{ color: 'white', fontSize: '13px', fontWeight: '700' }}>L</span>
            </div>
            <span style={{ fontWeight: '700', fontSize: '15px', color: '#111' }}>LogAggregator</span>
            <span style={{ fontSize: '12px', color: '#9ca3af' }}>Centralized Log Dashboard</span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
            <span style={{ fontSize: '13px', color: '#374151' }}>{username}</span>
            <button onClick={() => dispatch(logout())}
              style={{ fontSize: '12px', color: '#6b7280', background: 'none',
                border: '1px solid #e5e7eb', padding: '5px 12px', borderRadius: '6px', cursor: 'pointer' }}>
              Sign out
            </button>
          </div>
        </div>
      </div>

      <div style={{ maxWidth: '1400px', margin: '0 auto', padding: '28px 32px' }}>
        <div style={{ marginBottom: '20px' }}>
          <h1 style={{ margin: '0 0 4px', fontSize: '20px', fontWeight: '700', color: '#111' }}>Log Dashboard</h1>
          <p style={{ margin: 0, color: '#6b7280', fontSize: '13px' }}>
            Search and monitor logs across all microservices in real time
          </p>
        </div>

        <StatsBar />
        <SearchBar onSearch={params => dispatch(fetchLogs(params))} />

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
          <span style={{ fontSize: '13px', color: '#6b7280' }}>
            {totalHits.toLocaleString()} results
          </span>
        </div>

        <LogTable logs={items} loading={loading} />
        <LiveFeed />
      </div>
    </div>
  );
};

// ─── Login ────────────────────────────────────────────────────────────────────
const Login = () => {
  const dispatch = useDispatch();
  const { loading, error } = useSelector(s => s.auth);
  const [form, setForm] = useState({ username: 'admin', password: 'admin123' });

  return (
    <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', background: '#f9fafb' }}>
      <div style={{ background: 'white', borderRadius: '16px', padding: '40px', width: '360px',
        boxShadow: '0 4px 24px rgba(0,0,0,0.08)' }}>
        <h1 style={{ margin: '0 0 6px', fontSize: '22px', fontWeight: '700', color: '#111' }}>LogAggregator</h1>
        <p style={{ margin: '0 0 28px', color: '#6b7280', fontSize: '13px' }}>Centralized Log Dashboard</p>

        {error && <div style={{ background: '#fee2e2', color: '#991b1b', padding: '10px', borderRadius: '8px',
          marginBottom: '16px', fontSize: '13px' }}>{error}</div>}

        {['username', 'password'].map(field => (
          <div key={field} style={{ marginBottom: '14px' }}>
            <label style={{ display: 'block', fontSize: '12px', fontWeight: '500', color: '#374151', marginBottom: '5px', textTransform: 'capitalize' }}>{field}</label>
            <input type={field === 'password' ? 'password' : 'text'} value={form[field]}
              onChange={e => setForm({ ...form, [field]: e.target.value })}
              style={{ width: '100%', padding: '9px 12px', border: '1px solid #d1d5db',
                borderRadius: '8px', fontSize: '13px', boxSizing: 'border-box' }} />
          </div>
        ))}

        <button onClick={() => dispatch(login(form))} disabled={loading}
          style={{ width: '100%', padding: '10px', background: '#4f46e5', color: 'white',
            border: 'none', borderRadius: '8px', fontSize: '13px', fontWeight: '600',
            cursor: loading ? 'not-allowed' : 'pointer', opacity: loading ? 0.7 : 1, marginTop: '8px' }}>
          {loading ? 'Signing in...' : 'Sign in'}
        </button>
        <p style={{ marginTop: '12px', fontSize: '11px', color: '#9ca3af', textAlign: 'center' }}>admin / admin123</p>
      </div>
    </div>
  );
};

// ─── Root ─────────────────────────────────────────────────────────────────────
const AppInner = () => {
  const token = useSelector(s => s.auth.token);
  return token ? <Dashboard /> : <Login />;
};

export default function App() {
  return <Provider store={store}><AppInner /></Provider>;
}
