import { useCallback, useEffect, useState, type FormEvent } from 'react';
import {
  ENDPOINTS,
  callApi,
  getStoredToken,
  setAuthToken,
  type ApiLogEntry,
  type AuthResponse,
  type Booking,
  type GroundStation,
  type NotificationItem,
  type Satellite,
} from './api';

type ServiceHealth = 'unknown' | 'up' | 'down';

function toLocalDateTimeInput(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function normalizeIsoLocal(value: string): string {
  return value.length === 16 ? `${value}:00` : value;
}

function futureSlot(daysAhead: number, startHour: number, startMinute: number, durationMinutes: number) {
  const start = new Date();
  start.setDate(start.getDate() + daysAhead);
  start.setHours(startHour, startMinute, 0, 0);
  const end = new Date(start.getTime() + durationMinutes * 60_000);
  return {
    start: toLocalDateTimeInput(start),
    end: toLocalDateTimeInput(end),
  };
}

export default function App() {
  const [satellites, setSatellites] = useState<Satellite[]>([]);
  const [stations, setStations] = useState<GroundStation[]>([]);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);

  const [authUser, setAuthUser] = useState<string | null>(sessionStorage.getItem('gateway_user'));
  const [loginUsername, setLoginUsername] = useState('operator');
  const [loginPassword, setLoginPassword] = useState('operator123');

  const [health, setHealth] = useState<Record<'satellites' | 'stations' | 'bookings' | 'notifications', ServiceHealth>>({
    satellites: 'unknown',
    stations: 'unknown',
    bookings: 'unknown',
    notifications: 'unknown',
  });

  const [logs, setLogs] = useState<ApiLogEntry[]>([]);
  const [selectedLogId, setSelectedLogId] = useState<number | null>(null);
  const [banner, setBanner] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);

  // Satellite form
  const [satName, setSatName] = useState('LEO-1');
  const [satType, setSatType] = useState('Earth Observation');
  const [satPriority, setSatPriority] = useState(5);
  const [satStatus, setSatStatus] = useState('ACTIVE');

  // Ground station form
  const [stName, setStName] = useState('Bangalore Ground Station');
  const [stLocation, setStLocation] = useState('Bengaluru');
  const [stCapacity, setStCapacity] = useState(1);
  const [stStatus, setStStatus] = useState('ACTIVE');

  // Booking form
  const initialSlot = futureSlot(1, 10, 0, 60);
  const [bkSatId, setBkSatId] = useState<string>('1');
  const [bkStationId, setBkStationId] = useState<string>('1');
  const [bkStart, setBkStart] = useState(initialSlot.start);
  const [bkEnd, setBkEnd] = useState(initialSlot.end);

  const pushLog = useCallback((entry: ApiLogEntry) => {
    setLogs((prev) => [entry, ...prev].slice(0, 12));
    setSelectedLogId(entry.id);
  }, []);

  const fetchSatellites = useCallback(async () => {
    const res = await callApi<Satellite[]>('GET', ENDPOINTS.satellites);
    pushLog(res.log);
    setHealth((h) => ({ ...h, satellites: res.ok ? 'up' : 'down' }));
    if (res.ok && res.data) {
      setSatellites(res.data);
      if (res.data.length > 0) {
        setBkSatId((cur) => (res.data!.some((s) => String(s.id) === cur) ? cur : String(res.data![0].id)));
      }
    }
  }, [pushLog]);

  const fetchStations = useCallback(async () => {
    const res = await callApi<GroundStation[]>('GET', ENDPOINTS.stations);
    pushLog(res.log);
    setHealth((h) => ({ ...h, stations: res.ok ? 'up' : 'down' }));
    if (res.ok && res.data) {
      setStations(res.data);
      if (res.data.length > 0) {
        setBkStationId((cur) => (res.data!.some((s) => String(s.id) === cur) ? cur : String(res.data![0].id)));
      }
    }
  }, [pushLog]);

  const fetchBookings = useCallback(async () => {
    const res = await callApi<Booking[]>('GET', ENDPOINTS.bookings);
    pushLog(res.log);
    setHealth((h) => ({ ...h, bookings: res.ok ? 'up' : 'down' }));
    if (res.ok && res.data) {
      setBookings(res.data);
    }
  }, [pushLog]);

  const fetchNotifications = useCallback(async () => {
    const res = await callApi<NotificationItem[]>('GET', ENDPOINTS.notifications);
    pushLog(res.log);
    setHealth((h) => ({ ...h, notifications: res.ok ? 'up' : 'down' }));
    if (res.ok && res.data) {
      setNotifications(res.data);
    }
  }, [pushLog]);

  const refreshAll = useCallback(async () => {
    if (!getStoredToken()) {
      return;
    }
    await Promise.all([fetchSatellites(), fetchStations(), fetchBookings(), fetchNotifications()]);
  }, [fetchSatellites, fetchStations, fetchBookings, fetchNotifications]);

  useEffect(() => {
    refreshAll();
  }, [refreshAll]);

  async function performLogin(username: string, password: string) {
    setBanner(null);
    const res = await callApi<AuthResponse>('POST', ENDPOINTS.login, { username, password });
    pushLog(res.log);
    if (res.ok && res.data) {
      setAuthToken(res.data.token);
      sessionStorage.setItem('gateway_user', `${res.data.username} (${res.data.role})`);
      setAuthUser(`${res.data.username} (${res.data.role})`);
      setBanner({ kind: 'ok', text: `Authenticated at API Gateway as ${res.data.username} (${res.data.role})` });
      await Promise.all([fetchSatellites(), fetchStations(), fetchBookings(), fetchNotifications()]);
    } else {
      const errMsg = (res.log.responseBody as { error?: string } | null)?.error ?? res.log.statusText;
      setBanner({ kind: 'err', text: `Login failed (${res.log.status ?? 'OFFLINE'}): ${errMsg}` });
    }
  }

  function handleLogin(e: FormEvent) {
    e.preventDefault();
    void performLogin(loginUsername.trim(), loginPassword);
  }

  function handleLogout() {
    setAuthToken(null);
    sessionStorage.removeItem('gateway_user');
    setAuthUser(null);
    setBanner({ kind: 'ok', text: 'Signed out — gateway requests will now return 401 Unauthorized' });
  }

  async function handleCreateSatellite(e: FormEvent) {
    e.preventDefault();
    setBanner(null);
    const payload = {
      name: satName.trim(),
      type: satType.trim(),
      priority: Number(satPriority),
      status: satStatus,
    };
    const res = await callApi<Satellite>('POST', ENDPOINTS.satellites, payload);
    pushLog(res.log);
    setHealth((h) => ({ ...h, satellites: res.log.status !== null ? 'up' : 'down' }));

    if (res.ok && res.data) {
      setBanner({ kind: 'ok', text: `Registered satellite #${res.data.id} (${res.data.name})` });
      await fetchSatellites();
      setBkSatId(String(res.data.id));
    } else {
      const errMsg = (res.log.responseBody as { error?: string } | null)?.error ?? res.log.statusText;
      setBanner({ kind: 'err', text: `Satellite POST failed (${res.log.status ?? 'OFFLINE'}): ${errMsg}` });
    }
  }

  async function handleCreateStation(e: FormEvent) {
    e.preventDefault();
    setBanner(null);
    const payload = {
      name: stName.trim(),
      location: stLocation.trim(),
      channelCapacity: Number(stCapacity),
      status: stStatus,
    };
    const res = await callApi<GroundStation>('POST', ENDPOINTS.stations, payload);
    pushLog(res.log);
    setHealth((h) => ({ ...h, stations: res.log.status !== null ? 'up' : 'down' }));

    if (res.ok && res.data) {
      setBanner({ kind: 'ok', text: `Registered station #${res.data.id} (${res.data.name})` });
      await fetchStations();
      setBkStationId(String(res.data.id));
    } else {
      const errMsg = (res.log.responseBody as { error?: string } | null)?.error ?? res.log.statusText;
      setBanner({ kind: 'err', text: `Station POST failed (${res.log.status ?? 'OFFLINE'}): ${errMsg}` });
    }
  }

  async function handleCreateBooking(e: FormEvent) {
    e.preventDefault();
    setBanner(null);
    const payload = {
      satelliteId: Number(bkSatId),
      stationId: Number(bkStationId),
      startTime: normalizeIsoLocal(bkStart),
      endTime: normalizeIsoLocal(bkEnd),
    };
    const res = await callApi<Booking>('POST', ENDPOINTS.bookings, payload);
    pushLog(res.log);
    setHealth((h) => ({ ...h, bookings: res.log.status !== null ? 'up' : 'down' }));

    if (res.ok && res.data) {
      setBanner({
        kind: res.data.status === 'REJECTED' ? 'err' : 'ok',
        text: `Booking #${res.data.id}: ${res.data.status} — ${res.data.message}`,
      });
      await fetchBookings();
      setTimeout(() => { void fetchNotifications(); }, 400);
    } else {
      const errMsg = (res.log.responseBody as { error?: string } | null)?.error ?? res.log.statusText;
      setBanner({ kind: 'err', text: `Booking POST failed (${res.log.status ?? 'OFFLINE'}): ${errMsg}` });
    }
  }

  async function inspectById(url: string) {
    const res = await callApi('GET', url);
    pushLog(res.log);
  }

  const satMap = new Map(satellites.map((s) => [s.id, s]));
  const stationMap = new Map(stations.map((s) => [s.id, s]));
  const selectedLog = logs.find((l) => l.id === selectedLogId) ?? logs[0] ?? null;

  return (
    <div className="app">
      <header className="header">
        <div>
          <h1>Satellite Ground Station Scheduler</h1>
          <p className="subtitle">Routed through API Gateway (:8080 JWT Auth) → Satellites, Stations, Scheduling &amp; Notifications (RabbitMQ)</p>
        </div>
        <div className="health-bar">
          <span className="pill">
            <span className={`dot ${health.satellites}`} /> Satellites
          </span>
          <span className="pill">
            <span className={`dot ${health.stations}`} /> Stations
          </span>
          <span className="pill">
            <span className={`dot ${health.bookings}`} /> Scheduling
          </span>
          <span className="pill">
            <span className={`dot ${health.notifications}`} /> Notifications
          </span>
          <button type="button" onClick={refreshAll}>Refresh All</button>
        </div>
      </header>

      <section className="card">
        <div className="card-head">
          <h2>Gateway Authentication (JWT)</h2>
          <span className="endpoint-tag">
            {authUser ? `Signed in: ${authUser}` : 'Unauthenticated (401 on protected routes)'}
          </span>
        </div>
        {authUser ? (
          <div className="presets">
            <span className="presets-label">Gateway Bearer JWT active.</span>
            <button type="button" className="small" onClick={handleLogout}>
              Sign Out (Test 401)
            </button>
          </div>
        ) : (
          <form className="form-grid" onSubmit={handleLogin}>
            <label>
              Username
              <input value={loginUsername} onChange={(e) => setLoginUsername(e.target.value)} required />
            </label>
            <label>
              Password
              <input type="password" value={loginPassword} onChange={(e) => setLoginPassword(e.target.value)} required />
            </label>
            <button type="submit" className="primary">Login via Gateway</button>
            <button
              type="button"
              className="small"
              onClick={() => void performLogin('operator', 'operator123')}
            >
              Demo Operator Login
            </button>
          </form>
        )}
      </section>

      {banner && (
        <div className={`alert ${banner.kind === 'ok' ? 'alert-ok' : 'alert-err'}`}>
          {banner.text}
        </div>
      )}

      <div className="grid-2">
        {/* Satellites */}
        <section className="card">
          <div className="card-head">
            <h2>1. Satellites</h2>
            <span className="endpoint-tag">GET / POST /api/satellites</span>
          </div>

          <div className="presets">
            <span className="presets-label">Presets:</span>
            <button
              type="button"
              className="small"
              onClick={() => {
                setSatName('LEO-1');
                setSatType('Earth Observation');
                setSatPriority(5);
                setSatStatus('ACTIVE');
              }}
            >
              LEO-1 (P5)
            </button>
            <button
              type="button"
              className="small"
              onClick={() => {
                setSatName('GEO-2');
                setSatType('Communications');
                setSatPriority(8);
                setSatStatus('ACTIVE');
              }}
            >
              GEO-2 (P8)
            </button>
            <button type="button" className="small" onClick={fetchSatellites}>
              GET List
            </button>
          </div>

          <form className="form-grid" onSubmit={handleCreateSatellite}>
            <label>
              Name
              <input value={satName} onChange={(e) => setSatName(e.target.value)} required />
            </label>
            <label>
              Type
              <input value={satType} onChange={(e) => setSatType(e.target.value)} required />
            </label>
            <label>
              Priority (≥1)
              <input
                type="number"
                min={1}
                value={satPriority}
                onChange={(e) => setSatPriority(Number(e.target.value))}
                required
              />
            </label>
            <label>
              Status
              <select value={satStatus} onChange={(e) => setSatStatus(e.target.value)}>
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
              </select>
            </label>
            <button type="submit" className="primary">POST Satellite</button>
          </form>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Type</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {satellites.length === 0 ? (
                  <tr><td colSpan={6} className="empty">No satellites loaded</td></tr>
                ) : (
                  satellites.map((s) => (
                    <tr key={s.id}>
                      <td>#{s.id}</td>
                      <td>{s.name}</td>
                      <td>{s.type}</td>
                      <td>{s.priority}</td>
                      <td><span className={`badge badge-${s.status}`}>{s.status}</span></td>
                      <td>
                        <button
                          type="button"
                          className="small"
                          onClick={() => inspectById(`${ENDPOINTS.satellites}/${s.id}`)}
                        >
                          GET /{s.id}
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </section>

        {/* Ground Stations */}
        <section className="card">
          <div className="card-head">
            <h2>2. Ground Stations</h2>
            <span className="endpoint-tag">GET / POST /api/stations</span>
          </div>

          <div className="presets">
            <span className="presets-label">Presets:</span>
            <button
              type="button"
              className="small"
              onClick={() => {
                setStName('Bangalore Ground Station');
                setStLocation('Bengaluru');
                setStCapacity(1);
                setStStatus('ACTIVE');
              }}
            >
              Bangalore (Cap 1)
            </button>
            <button
              type="button"
              className="small"
              onClick={() => {
                setStName('Sriharikota Station');
                setStLocation('Andhra Pradesh');
                setStCapacity(2);
                setStStatus('ACTIVE');
              }}
            >
              Sriharikota (Cap 2)
            </button>
            <button type="button" className="small" onClick={fetchStations}>
              GET List
            </button>
          </div>

          <form className="form-grid" onSubmit={handleCreateStation}>
            <label>
              Name
              <input value={stName} onChange={(e) => setStName(e.target.value)} required />
            </label>
            <label>
              Location
              <input value={stLocation} onChange={(e) => setStLocation(e.target.value)} required />
            </label>
            <label>
              Channel Capacity
              <input
                type="number"
                min={1}
                value={stCapacity}
                onChange={(e) => setStCapacity(Number(e.target.value))}
                required
              />
            </label>
            <label>
              Status
              <select value={stStatus} onChange={(e) => setStStatus(e.target.value)}>
                <option value="ACTIVE">ACTIVE</option>
                <option value="MAINTENANCE">MAINTENANCE</option>
              </select>
            </label>
            <button type="submit" className="primary">POST Station</button>
          </form>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Location</th>
                  <th>Capacity</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {stations.length === 0 ? (
                  <tr><td colSpan={6} className="empty">No ground stations loaded</td></tr>
                ) : (
                  stations.map((st) => (
                    <tr key={st.id}>
                      <td>#{st.id}</td>
                      <td>{st.name}</td>
                      <td>{st.location}</td>
                      <td>{st.channelCapacity}</td>
                      <td><span className={`badge badge-${st.status}`}>{st.status}</span></td>
                      <td>
                        <button
                          type="button"
                          className="small"
                          onClick={() => inspectById(`${ENDPOINTS.stations}/${st.id}`)}
                        >
                          GET /{st.id}
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </section>
      </div>

      {/* Scheduling / Bookings */}
      <section className="card">
        <div className="card-head">
          <h2>3. Bookings &amp; Scheduling</h2>
          <span className="endpoint-tag">GET / POST /api/bookings</span>
        </div>

        <div className="presets">
          <span className="presets-label">Demo Slots (Tomorrow):</span>
          <button
            type="button"
            className="small"
            onClick={() => {
              const s = futureSlot(1, 10, 0, 60);
              setBkStart(s.start);
              setBkEnd(s.end);
            }}
          >
            Confirmed Slot (10:00–11:00)
          </button>
          <button
            type="button"
            className="small"
            onClick={() => {
              const s = futureSlot(1, 10, 30, 60);
              setBkStart(s.start);
              setBkEnd(s.end);
            }}
          >
            Overlap Slot (10:30–11:30)
          </button>
          <button
            type="button"
            className="small"
            onClick={() => {
              const s = futureSlot(2, 12, 0, 60);
              setBkStart(s.start);
              setBkEnd(s.end);
            }}
          >
            Day+2 Low-Prio (12:00–13:00)
          </button>
          <button
            type="button"
            className="small"
            onClick={() => {
              const s = futureSlot(2, 12, 15, 30);
              setBkStart(s.start);
              setBkEnd(s.end);
            }}
          >
            Day+2 High-Prio Displace (12:15–12:45)
          </button>
          <button type="button" className="small" onClick={fetchBookings}>
            GET List
          </button>
        </div>

        <form className="form-grid" onSubmit={handleCreateBooking}>
          <label>
            Satellite
            {satellites.length > 0 ? (
              <select value={bkSatId} onChange={(e) => setBkSatId(e.target.value)}>
                {satellites.map((s) => (
                  <option key={s.id} value={s.id}>
                    #{s.id} — {s.name} (P{s.priority})
                  </option>
                ))}
              </select>
            ) : (
              <input
                type="number"
                min={1}
                value={bkSatId}
                onChange={(e) => setBkSatId(e.target.value)}
                required
              />
            )}
          </label>

          <label>
            Ground Station
            {stations.length > 0 ? (
              <select value={bkStationId} onChange={(e) => setBkStationId(e.target.value)}>
                {stations.map((st) => (
                  <option key={st.id} value={st.id}>
                    #{st.id} — {st.name} (Cap {st.channelCapacity})
                  </option>
                ))}
              </select>
            ) : (
              <input
                type="number"
                min={1}
                value={bkStationId}
                onChange={(e) => setBkStationId(e.target.value)}
                required
              />
            )}
          </label>

          <label>
            Start Time (future)
            <input
              type="datetime-local"
              value={bkStart}
              onChange={(e) => setBkStart(e.target.value)}
              required
            />
          </label>

          <label>
            End Time (future)
            <input
              type="datetime-local"
              value={bkEnd}
              onChange={(e) => setBkEnd(e.target.value)}
              required
            />
          </label>

          <button type="submit" className="primary">POST Booking</button>
        </form>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Satellite</th>
                <th>Station</th>
                <th>Start Time</th>
                <th>End Time</th>
                <th>Priority</th>
                <th>Status</th>
                <th>Message</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {bookings.length === 0 ? (
                <tr><td colSpan={9} className="empty">No bookings loaded</td></tr>
              ) : (
                bookings.map((b) => {
                  const sat = satMap.get(b.satelliteId);
                  const st = stationMap.get(b.stationId);
                  return (
                    <tr key={b.id}>
                      <td>#{b.id}</td>
                      <td>{sat ? `#${sat.id} ${sat.name}` : `#${b.satelliteId}`}</td>
                      <td>{st ? `#${st.id} ${st.name}` : `#${b.stationId}`}</td>
                      <td>{b.startTime}</td>
                      <td>{b.endTime}</td>
                      <td>{b.satellitePriority}</td>
                      <td><span className={`badge badge-${b.status}`}>{b.status}</span></td>
                      <td>{b.message}</td>
                      <td>
                        <button
                          type="button"
                          className="small"
                          onClick={() => inspectById(`${ENDPOINTS.bookings}/${b.id}`)}
                        >
                          GET /{b.id}
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </section>

      {/* Operator Notifications (Async RabbitMQ Events) */}
      <section className="card">
        <div className="card-head">
          <h2>4. Operator Notifications (Async RabbitMQ)</h2>
          <span className="endpoint-tag">GET /api/notifications</span>
        </div>
        <div className="presets">
          <button type="button" className="small" onClick={fetchNotifications}>
            Refresh Notifications
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Event</th>
                <th>Severity</th>
                <th>Booking</th>
                <th>Message</th>
                <th>Time</th>
              </tr>
            </thead>
            <tbody>
              {notifications.length === 0 ? (
                <tr><td colSpan={6} className="empty">No async notifications yet</td></tr>
              ) : (
                notifications.map((n) => (
                  <tr key={n.id}>
                    <td>#{n.id}</td>
                    <td>{n.eventType}</td>
                    <td><span className={`badge badge-${n.severity}`}>{n.severity}</span></td>
                    <td>#{n.bookingId}</td>
                    <td>{n.message}</td>
                    <td>{n.createdAt}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      {/* API Request/Response Inspector */}
      <section className="card">
        <div className="card-head">
          <h2>API Inspector (Last Requests)</h2>
          <button type="button" className="small" onClick={() => setLogs([])}>
            Clear Log
          </button>
        </div>

        <div className="inspector-grid">
          <div className="log-list">
            {logs.length === 0 ? (
              <div className="empty">No requests yet</div>
            ) : (
              logs.map((entry) => (
                <button
                  type="button"
                  key={entry.id}
                  className={`log-item ${selectedLog?.id === entry.id ? 'selected' : ''}`}
                  onClick={() => setSelectedLogId(entry.id)}
                >
                  <span>
                    <strong>{entry.method}</strong> {entry.url.replace('http://localhost:', ':')}
                  </span>
                  <span className={`status-code ${entry.ok ? 'status-ok' : 'status-err'}`}>
                    {entry.status ?? 'ERR'}
                  </span>
                </button>
              ))
            )}
          </div>

          {selectedLog && (
            <div>
              <div className="json-label">
                {selectedLog.timestamp} — <strong>{selectedLog.method}</strong> {selectedLog.url} →{' '}
                <span className={selectedLog.ok ? 'status-ok' : 'status-err'}>
                  {selectedLog.status ?? 'NETWORK ERROR'} {selectedLog.statusText}
                </span>{' '}
                ({selectedLog.durationMs} ms)
              </div>
              <div className="json-pair">
                <div>
                  <div className="json-label">Request Body</div>
                  <pre className="json-box">
                    {selectedLog.requestBody !== undefined
                      ? JSON.stringify(selectedLog.requestBody, null, 2)
                      : '(none)'}
                  </pre>
                </div>
                <div>
                  <div className="json-label">Response Body</div>
                  <pre className="json-box">
                    {JSON.stringify(selectedLog.responseBody, null, 2)}
                  </pre>
                </div>
              </div>
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
