import { useEffect, useState } from 'react';
import { Ticket, Clock, LogOut, CheckCircle2, ShieldCheck, AlertCircle } from 'lucide-react';
import { eventApi, lockApi, bookingApi } from './api';
import AuthModal from './components/AuthModal';

export default function App() {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('seatlock_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [showAuth, setShowAuth] = useState(false);

  const [events, setEvents] = useState([]);
  const [selectedEvent, setSelectedEvent] = useState(null);
  const [seats, setSeats] = useState([]);

  const [lockedSeats, setLockedSeats] = useState({});
  const [secondsLeft, setSecondsLeft] = useState(null);

  const [statusMsg, setStatusMsg] = useState(null);
  const [bookingResult, setBookingResult] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    loadEvents();
  }, []);

  useEffect(() => {
    if (secondsLeft === null || secondsLeft <= 0) return;
    const timer = setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          setLockedSeats({});
          setStatusMsg({ type: 'error', text: 'Your Redis seat lock expired. Please re-select seats.' });
          return null;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(timer);
  }, [secondsLeft]);

  const loadEvents = async () => {
    try {
      const res = await eventApi.getAll();
      setEvents(res.data);
      if (res.data.length > 0 && !selectedEvent) {
        selectEvent(res.data[0]);
      }
    } catch {
      setStatusMsg({ type: 'error', text: 'Could not load events. Make sure backend is running on port 8081.' });
    }
  };

  const selectEvent = async (ev) => {
    setSelectedEvent(ev);
    setLockedSeats({});
    setSecondsLeft(null);
    setBookingResult(null);
    setStatusMsg(null);
    await refreshSeats(ev.id);
  };

  const refreshSeats = async (eventId) => {
    const res = await eventApi.getSeats(eventId);
    setSeats(res.data);
  };

  const handleSeatClick = async (seat) => {
    if (seat.status === 'BOOKED') return;
    if (!user) {
      setShowAuth(true);
      return;
    }

    setStatusMsg(null);
    setBookingResult(null);
    const isAlreadyLockedByMe = Boolean(lockedSeats[seat.id]);

    try {
      if (isAlreadyLockedByMe) {
        await lockApi.unlockSeat(selectedEvent.id, seat.id, user.userId);
        const updated = { ...lockedSeats };
        delete updated[seat.id];
        setLockedSeats(updated);
        if (Object.keys(updated).length === 0) setSecondsLeft(null);
        setStatusMsg({ type: 'info', text: `Released lock on seat ${seat.seatNumber}.` });
      } else {
        const res = await lockApi.lockSeat(selectedEvent.id, seat.id, user.userId);
        setLockedSeats((prev) => ({ ...prev, [seat.id]: seat }));
        setSecondsLeft(res.data.expiresInSeconds || 300);
        setStatusMsg({ type: 'success', text: `Seat ${seat.seatNumber} locked in Redis for 5 minutes.` });
      }
    } catch (err) {
      setStatusMsg({
        type: 'error',
        text: err.response?.data?.error || err.response?.data?.message || 'Seat is already locked by another user.',
      });
    }
  };

  const handleConfirmBooking = async () => {
    const seatList = Object.values(lockedSeats);
    if (seatList.length === 0) return;

    setBusy(true);
    setStatusMsg(null);
    const idempotencyKey = crypto.randomUUID();

    try {
      const res = await bookingApi.createBooking(
        user.userId,
        selectedEvent.id,
        seatList.map((s) => s.seatNumber),
        idempotencyKey
      );
      setBookingResult(res.data);
      setLockedSeats({});
      setSecondsLeft(null);
      await refreshSeats(selectedEvent.id);
      setStatusMsg({ type: 'success', text: `Booking #${res.data.bookingId} confirmed!` });
    } catch (err) {
      setStatusMsg({
        type: 'error',
        text: err.response?.data?.message || 'Booking failed. Please try again.',
      });
    } finally {
      setBusy(false);
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('seatlock_token');
    localStorage.removeItem('seatlock_user');
    setUser(null);
    setLockedSeats({});
    setSecondsLeft(null);
  };

  const formatTimer = (sec) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${s.toString().padStart(2, '0')}`;
  };

  const selectedList = Object.values(lockedSeats);
  const totalAmount = selectedList.reduce((sum, s) => sum + Number(s.price), 0);

  return (
    <div className="min-h-screen bg-[#050814] text-slate-100">
      <header className="border-b border-blue-500/20 bg-[#080d1e]/90 backdrop-blur-md sticky top-0 z-40">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-600/20 border border-blue-500/40">
              <Ticket className="h-5 w-5 text-blue-400" />
            </div>
            <div>
              <h1 className="text-lg font-bold tracking-tight text-white">SeatLock</h1>
              <p className="text-xs text-slate-400">Redis-Backed Concurrency Engine</p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            {secondsLeft !== null && (
              <div className="flex items-center gap-1.5 rounded-full border border-blue-500/40 bg-blue-500/10 px-3 py-1 text-xs font-medium text-blue-300">
                <Clock className="h-3.5 w-3.5" />
                Lock TTL: {formatTimer(secondsLeft)}
              </div>
            )}

            {user ? (
              <div className="flex items-center gap-3">
                <span className="hidden sm:inline text-sm text-slate-300">{user.email}</span>
                <button
                  onClick={handleLogout}
                  className="flex items-center gap-1.5 rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-medium text-slate-300 hover:border-red-500/50 hover:text-red-300"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Logout
                </button>
              </div>
            ) : (
              <button
                onClick={() => setShowAuth(true)}
                className="rounded-lg bg-blue-600 px-4 py-1.5 text-sm font-medium text-white hover:bg-blue-500"
              >
                Sign In / Register
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-6 py-8 grid grid-cols-1 lg:grid-cols-3 gap-8">
        <div className="lg:col-span-2 space-y-6">
          <div className="flex flex-wrap gap-3">
            {events.map((ev) => (
              <button
                key={ev.id}
                onClick={() => selectEvent(ev)}
                className={`rounded-xl border px-4 py-2.5 text-left transition ${
                  selectedEvent?.id === ev.id
                    ? 'border-blue-500 bg-blue-600/15 text-white'
                    : 'border-slate-800 bg-[#0b1121] text-slate-300 hover:border-blue-500/40'
                }`}
              >
                <div className="font-semibold text-sm">{ev.title}</div>
                <div className="text-xs text-slate-400">Event #{ev.id}</div>
              </button>
            ))}
          </div>

          {statusMsg && (
            <div
              className={`flex items-center gap-2 rounded-xl border px-4 py-3 text-sm ${
                statusMsg.type === 'error'
                  ? 'border-red-500/40 bg-red-500/10 text-red-300'
                  : statusMsg.type === 'success'
                  ? 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
                  : 'border-blue-500/40 bg-blue-500/10 text-blue-300'
              }`}
            >
              {statusMsg.type === 'error' ? (
                <AlertCircle className="h-4 w-4 shrink-0" />
              ) : (
                <CheckCircle2 className="h-4 w-4 shrink-0" />
              )}
              <span>{statusMsg.text}</span>
            </div>
          )}

          <div className="rounded-2xl border border-slate-800 bg-[#0b1121] p-6">
            <div className="mb-6 flex flex-col items-center">
              <div className="h-1.5 w-2/3 rounded-full bg-gradient-to-r from-transparent via-blue-500 to-transparent opacity-70" />
              <span className="mt-2 text-xs uppercase tracking-widest text-slate-500">Stage / Screen</span>
            </div>

            <div className="grid grid-cols-5 gap-3 max-w-md mx-auto">
              {seats.map((seat) => {
                const isLockedByMe = Boolean(lockedSeats[seat.id]);
                const isBooked = seat.status === 'BOOKED';

                let cls = 'border-slate-700 bg-slate-900 text-slate-200 hover:border-blue-400';
                if (isBooked) cls = 'border-slate-800 bg-slate-900/40 text-slate-600 cursor-not-allowed line-through';
                else if (isLockedByMe) cls = 'border-blue-400 bg-blue-600 text-white shadow-lg shadow-blue-600/30';
                else if (seat.seatType === 'VIP') cls = 'border-amber-500/40 bg-amber-500/10 text-amber-300 hover:border-amber-400';

                return (
                  <button
                    key={seat.id}
                    disabled={isBooked}
                    onClick={() => handleSeatClick(seat)}
                    className={`rounded-lg border py-3 text-center text-xs font-semibold transition ${cls}`}
                  >
                    <div>{seat.seatNumber}</div>
                    <div className="text-[10px] opacity-75">₹{seat.price}</div>
                  </button>
                );
              })}
            </div>

            <div className="mt-8 flex flex-wrap justify-center gap-5 text-xs text-slate-400">
              <span className="flex items-center gap-1.5">
                <span className="h-3 w-3 rounded border border-slate-700 bg-slate-900" /> Available
              </span>
              <span className="flex items-center gap-1.5">
                <span className="h-3 w-3 rounded border border-amber-500/40 bg-amber-500/10" /> VIP
              </span>
              <span className="flex items-center gap-1.5">
                <span className="h-3 w-3 rounded bg-blue-600" /> Locked by You
              </span>
              <span className="flex items-center gap-1.5">
                <span className="h-3 w-3 rounded border border-slate-800 bg-slate-900/40" /> Booked
              </span>
            </div>
          </div>
        </div>

        <div className="space-y-4">
          <div className="rounded-2xl border border-blue-500/20 bg-[#0b1121] p-6">
            <h2 className="text-base font-semibold text-white mb-4 flex items-center gap-2">
              <ShieldCheck className="h-4 w-4 text-blue-400" />
              Checkout Summary
            </h2>

            {selectedList.length === 0 ? (
              <p className="text-sm text-slate-400">
                Select one or more seats to acquire an atomic Redis lock and proceed to checkout.
              </p>
            ) : (
              <div className="space-y-4">
                <div className="space-y-2 border-b border-slate-800 pb-4">
                  {selectedList.map((s) => (
                    <div key={s.id} className="flex justify-between text-sm">
                      <span className="text-slate-300">
                        Seat {s.seatNumber} <span className="text-xs text-slate-500">({s.seatType})</span>
                      </span>
                      <span className="font-medium text-white">₹{s.price}</span>
                    </div>
                  ))}
                </div>

                <div className="flex justify-between text-base font-bold">
                  <span>Total</span>
                  <span className="text-blue-400">₹{totalAmount.toFixed(2)}</span>
                </div>

                <button
                  onClick={handleConfirmBooking}
                  disabled={busy}
                  className="w-full rounded-xl bg-blue-600 py-3 text-sm font-semibold text-white transition hover:bg-blue-500 disabled:opacity-50"
                >
                  {busy ? 'Confirming...' : 'Confirm Booking (Idempotent)'}
                </button>
              </div>
            )}
          </div>

          {bookingResult && (
            <div className="rounded-2xl border border-emerald-500/30 bg-emerald-500/10 p-5 text-sm">
              <div className="font-semibold text-emerald-300 mb-2 flex items-center gap-1.5">
                <CheckCircle2 className="h-4 w-4" />
                Booking Confirmed
              </div>
              <div className="space-y-1 text-slate-300 text-xs">
                <p><strong>Booking ID:</strong> #{bookingResult.bookingId}</p>
                <p><strong>Seats:</strong> {bookingResult.seatNumbers.join(', ')}</p>
                <p><strong>Status:</strong> {bookingResult.status}</p>
                <p className="truncate"><strong>Idempotency Key:</strong> {bookingResult.idempotencyKey}</p>
              </div>
            </div>
          )}
        </div>
      </main>

      {showAuth && (
        <AuthModal
          onClose={() => setShowAuth(false)}
          onAuthSuccess={(u) => setUser(u)}
        />
      )}
    </div>
  );
}