import { useState, useEffect, useRef } from 'react';
import {
  Lock,
  Moon,
  Settings as SettingsIcon,
  LayoutGrid,
  Flame,
  ShieldCheck,
  Camera,
  Video,
  Play,
  Hash,
  MessageCircle,
  Sparkles,
  Mail,
  FileText,
  Globe,
  MessageSquare,
} from 'lucide-react';

const APP_ICONS = { Camera, Video, Play, Hash, MessageCircle, Sparkles, Mail, FileText, Globe, MessageSquare };

const DEFAULT_APPS = [
  {
    id: 'ig', name: 'Instagram', icon: 'Camera', color: '#A8677A',
    mode: 'restricted', supportsRestricted: true,
    restrictedLabel: 'Only Direct Messages stays reachable — Home, Reels & Explore stay blocked. Same restriction on Mac needs a companion browser extension.',
  },
  {
    id: 'yt', name: 'YouTube', icon: 'Play', color: '#A85C3F',
    mode: 'restricted', supportsRestricted: true,
    restrictedLabel: 'Only your Subscriptions feed stays reachable — Home & Shorts stay blocked. Same restriction on Mac needs a companion browser extension.',
  },
  { id: 'tt', name: 'TikTok', icon: 'Video', color: '#4E8C8C', mode: 'block', supportsRestricted: false },
  { id: 'x', name: 'X', icon: 'Hash', color: '#6B7280', mode: 'block', supportsRestricted: false },
  { id: 'rd', name: 'Reddit', icon: 'MessageCircle', color: '#B8763F', mode: 'off', supportsRestricted: false },
  { id: 'sc', name: 'Snapchat', icon: 'Sparkles', color: '#B8A23F', mode: 'off', supportsRestricted: false },
];

const DELAY_SECONDS = 8; // a real build would use 60-90s; shortened here so you can test the flow quickly
const MIN_REASON_LENGTH = 20;

// Illustrative apps outside the flagged list — stands in for "every app on your phone"
// until this is wired to your real installed-app list. Anything not marked as work
// gets long-use check-ins, same as flagged apps you haven't fully blocked.
const DEFAULT_OTHER_APPS = [
  { id: 'gmail', name: 'Gmail', icon: 'Mail', color: '#8992A1', isWork: true },
  { id: 'slack', name: 'Slack', icon: 'MessageCircle', color: '#8992A1', isWork: true },
  { id: 'docs', name: 'Docs', icon: 'FileText', color: '#8992A1', isWork: true },
  { id: 'chrome', name: 'Chrome', icon: 'Globe', color: '#8992A1', isWork: false },
  { id: 'msgs', name: 'Messages', icon: 'MessageSquare', color: '#8992A1', isWork: false },
  { id: 'wa', name: 'WhatsApp', icon: 'MessageCircle', color: '#8992A1', isWork: false },
];

const NUDGE_LINES = [
  "Twenty focused minutes now beats another hour of scrolling later.",
  "You already know what you'd rather be doing right now.",
  "This is the moment most people give up. You don't have to.",
  "Nothing here is going anywhere. Your focus might.",
];

const ELAPSED_OPTIONS = ['18 minutes', '22 minutes', '31 minutes', '45 minutes'];

// Placeholder until you upload your real weekly timetable — same day-index convention
// as JS Date.getDay() (Sun=0). This gets replaced once the real file comes in.
const EXAMPLE_CLASS_SCHEDULE = [
  { day: 'Mon', start: '09:00', end: '10:30', name: 'Data Structures' },
  { day: 'Wed', start: '09:00', end: '10:30', name: 'Data Structures' },
  { day: 'Fri', start: '09:00', end: '10:30', name: 'Data Structures' },
  { day: 'Tue', start: '11:00', end: '12:30', name: 'Linear Algebra' },
  { day: 'Thu', start: '11:00', end: '12:30', name: 'Linear Algebra' },
];

export default function AttentionGuardPrototype() {
  const [screen, setScreen] = useState('dashboard');
  const [apps, setApps] = useState(DEFAULT_APPS);
  const [intercept, setIntercept] = useState(null);
  const [overrideStep, setOverrideStep] = useState('blocked'); // blocked | delay | reason | unlocked
  const [delayLeft, setDelayLeft] = useState(DELAY_SECONDS);
  const [reason, setReason] = useState('');
  const [streak, setStreak] = useState(6);
  const [history, setHistory] = useState([
    { time: 'Tue 9:14 PM', app: 'Instagram', reason: 'Needed to send a work file over DM.' },
  ]);
  const [bedtime, setBedtime] = useState('23:00');
  const [protectUninstall, setProtectUninstall] = useState(true);
  const [checking, setChecking] = useState(false);
  const [rejectionMsg, setRejectionMsg] = useState('');
  const [otherApps, setOtherApps] = useState(DEFAULT_OTHER_APPS);
  const [classLockEnabled, setClassLockEnabled] = useState(true);
  const [classSilenceEnabled, setClassSilenceEnabled] = useState(true);
  const [nudge, setNudge] = useState(null);
  const sessionId = useRef(0);

  useEffect(() => {
    if (overrideStep !== 'delay') return;
    if (delayLeft <= 0) {
      setOverrideStep('reason');
      return;
    }
    const t = setTimeout(() => setDelayLeft((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [overrideStep, delayLeft]);

  function openIntercept(app) {
    sessionId.current += 1;
    setIntercept(app);
    setOverrideStep('blocked');
    setDelayLeft(DELAY_SECONDS);
    setReason('');
    setChecking(false);
    setRejectionMsg('');
  }

  function closeIntercept() {
    sessionId.current += 1;
    setIntercept(null);
    setOverrideStep('blocked');
    setChecking(false);
    setRejectionMsg('');
  }

  function startOverride() {
    setOverrideStep('delay');
    setDelayLeft(DELAY_SECONDS);
    setRejectionMsg('');
  }

  function updateReason(val) {
    setReason(val);
    if (rejectionMsg) setRejectionMsg('');
  }

  function setOtherAppWork(id, isWork) {
    setOtherApps((list) => list.map((a) => (a.id === id ? { ...a, isWork } : a)));
  }

  function simulateNudge(appName) {
    const elapsed = ELAPSED_OPTIONS[Math.floor(Math.random() * ELAPSED_OPTIONS.length)];
    const message = NUDGE_LINES[Math.floor(Math.random() * NUDGE_LINES.length)];
    setNudge({ appName, elapsed, message });
  }

  function closeNudge() {
    setNudge(null);
  }

  async function confirmOverride() {
    const myId = sessionId.current;
    const appName = intercept.name;
    setChecking(true);
    setRejectionMsg('');
    const verdict = await checkReason(reason, appName);
    if (sessionId.current !== myId) return; // user backed out or moved on while we were checking
    setChecking(false);
    if (!verdict.valid) {
      setRejectionMsg(verdict.feedback);
      return;
    }
    setHistory((h) => [{ time: 'Just now', app: appName, reason }, ...h]);
    setStreak(0);
    setOverrideStep('unlocked');
  }

  function setAppMode(id, mode) {
    setApps((list) => list.map((a) => (a.id === id ? { ...a, mode } : a)));
  }

  const bedtimeCountdown = getCountdownToBedtime(bedtime);

  return (
    <div className="fg-root">
      <style>{`
        @import url('https://fonts.googleapis.com/css2?family=Space+Grotesk:wght@400;500;600;700&family=IBM+Plex+Sans:wght@400;500;600&display=swap');

        .fg-root {
          --bg: #12161c;
          --surface: #1b212a;
          --surface-2: #232b36;
          --border: #2b333f;
          --text: #ede8de;
          --text-dim: #8992a1;
          --brass: #c08a3e;
          --rust: #b24b33;
          --sage: #7e9678;
          font-family: 'IBM Plex Sans', sans-serif;
          background: #ddd6c9;
          min-height: 100%;
          display: flex;
          justify-content: center;
          padding: 32px 16px;
          box-sizing: border-box;
        }
        .fg-root * { box-sizing: border-box; }
        .fg-caption {
          max-width: 340px;
          margin: 0 auto 14px auto;
          text-align: center;
          color: #6b6355;
          font-size: 12.5px;
          line-height: 1.5;
        }
        .fg-wrap { display: flex; flex-direction: column; align-items: center; }
        .fg-phone {
          width: 360px;
          background: #0a0c0f;
          border-radius: 38px;
          padding: 14px;
          box-shadow: 0 20px 50px rgba(0,0,0,0.25);
        }
        .fg-screen-outer {
          background: var(--bg);
          border-radius: 26px;
          overflow: hidden;
          height: 680px;
          display: flex;
          flex-direction: column;
          position: relative;
          color: var(--text);
        }
        .fg-statusbar {
          height: 34px;
          display: flex;
          align-items: center;
          justify-content: space-between;
          padding: 0 20px;
          font-size: 13px;
          color: var(--text-dim);
          font-family: 'Space Grotesk', sans-serif;
          flex-shrink: 0;
        }
        .fg-content { flex: 1; overflow-y: auto; padding: 4px 20px 20px 20px; }
        .fg-h1 { font-family: 'Space Grotesk', sans-serif; font-weight: 600; font-size: 22px; margin: 10px 0 2px 0; }
        .fg-sub { color: var(--text-dim); font-size: 13px; margin: 0 0 18px 0; }
        .fg-status-pill {
          display: inline-flex; align-items: center; gap: 6px;
          background: rgba(192,138,62,0.14);
          border: 1px solid rgba(192,138,62,0.4);
          color: var(--brass);
          padding: 5px 10px; border-radius: 5px;
          font-size: 12px; font-weight: 500; margin-bottom: 16px;
        }
        .stat-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 22px; }
        .stat-card { background: var(--surface); border: 1px solid var(--border); border-radius: 8px; padding: 14px; }
        .stat-label { font-size: 11.5px; color: var(--text-dim); margin-bottom: 6px; }
        .stat-num { font-family: 'Space Grotesk', sans-serif; font-size: 24px; font-weight: 600; }
        .section-label { font-size: 12px; color: var(--text-dim); margin: 0 0 10px 0; }
        .app-chip-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 22px; }
        .app-chip {
          display: flex; align-items: center; gap: 8px;
          background: var(--surface); border: 1px solid var(--border);
          border-radius: 999px; padding: 7px 12px 7px 7px;
          cursor: pointer; color: var(--text); font-size: 13px;
          transition: border-color 0.15s ease;
        }
        .app-chip:hover { border-color: var(--brass); }
        .app-chip:focus-visible { outline: 2px solid var(--brass); outline-offset: 2px; }
        .app-chip-icon {
          width: 22px; height: 22px; border-radius: 50%;
          display: flex; align-items: center; justify-content: center; flex-shrink: 0;
        }
        .fg-card { background: var(--surface); border: 1px solid var(--border); border-radius: 8px; padding: 16px; margin-bottom: 14px; }
        .fg-card-btn {
          display: block; width: 100%; text-align: left; cursor: pointer;
          font-family: 'IBM Plex Sans', sans-serif; transition: border-color 0.15s ease;
        }
        .fg-card-btn:hover { border-color: var(--brass); }
        .fg-card-btn:focus-visible { outline: 2px solid var(--brass); outline-offset: 2px; }
        .fg-row { display: flex; align-items: center; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid var(--border); }
        .fg-row:last-child { border-bottom: none; }
        .fg-row-left { display: flex; align-items: center; gap: 10px; font-size: 14px; }
        .toggle {
          width: 38px; height: 22px; border-radius: 999px;
          background: var(--border); position: relative; cursor: pointer;
          transition: background 0.15s ease; border: none; flex-shrink: 0;
        }
        .toggle.on { background: var(--brass); }
        .toggle-knob { position: absolute; top: 2px; left: 2px; width: 18px; height: 18px; border-radius: 50%; background: #fff; transition: transform 0.15s ease; }
        .toggle.on .toggle-knob { transform: translateX(16px); }
        .fg-input {
          background: var(--surface-2); border: 1px solid var(--border); color: var(--text);
          border-radius: 6px; padding: 8px 10px; font-family: 'Space Grotesk', sans-serif;
          font-size: 14px; width: 90px; text-align: center;
        }
        .fg-input:focus-visible { outline: 2px solid var(--brass); }
        .mode-seg { display: flex; gap: 3px; background: var(--surface-2); padding: 3px; border-radius: 999px; }
        .mode-btn {
          border: none; background: none; color: var(--text-dim);
          font-size: 11px; padding: 5px 9px; border-radius: 999px; cursor: pointer;
          font-family: 'IBM Plex Sans', sans-serif;
        }
        .mode-btn.active { background: var(--brass); color: #14181d; font-weight: 600; }
        .mode-btn:focus-visible { outline: 2px solid var(--brass); outline-offset: 1px; }
        .fg-tabbar { display: flex; border-top: 1px solid var(--border); background: var(--surface); flex-shrink: 0; }
        .fg-tab {
          flex: 1; display: flex; flex-direction: column; align-items: center; gap: 3px;
          padding: 10px 0 12px 0; background: none; border: none; cursor: pointer;
          color: var(--text-dim); font-family: 'IBM Plex Sans', sans-serif; font-size: 11px;
        }
        .fg-tab.active { color: var(--brass); }
        .fg-tab:focus-visible { outline: 2px solid var(--brass); outline-offset: -2px; }
        .intercept {
          position: absolute; inset: 0; background: rgba(10,12,15,0.97);
          display: flex; flex-direction: column; padding: 28px 24px;
          animation: fg-fade-in 0.25s ease;
        }
        @keyframes fg-fade-in { from { opacity: 0; } to { opacity: 1; } }
        .intercept-icon { width: 52px; height: 52px; border-radius: 14px; display: flex; align-items: center; justify-content: center; margin-bottom: 18px; }
        .intercept-title { font-family: 'Space Grotesk', sans-serif; font-size: 20px; font-weight: 600; margin: 0 0 6px 0; }
        .intercept-body { color: var(--text-dim); font-size: 14px; line-height: 1.55; margin-bottom: 28px; }
        .btn-primary {
          background: var(--text); color: #14181d; border: none; border-radius: 7px;
          padding: 13px 18px; font-size: 14.5px; font-weight: 600; cursor: pointer;
          font-family: 'IBM Plex Sans', sans-serif; width: 100%; margin-bottom: 10px;
        }
        .btn-ghost {
          background: none; color: var(--text-dim); border: 1px solid var(--border); border-radius: 7px;
          padding: 11px 18px; font-size: 13px; cursor: pointer; width: 100%;
          font-family: 'IBM Plex Sans', sans-serif;
        }
        .btn-ghost:hover { color: var(--rust); border-color: var(--rust); }
        .override-steps { display: flex; gap: 8px; margin-bottom: 22px; }
        .override-step { flex: 1; height: 3px; border-radius: 2px; background: var(--border); }
        .override-step.done { background: var(--rust); }
        .delay-num { font-family: 'Space Grotesk', sans-serif; font-size: 52px; font-weight: 700; color: var(--rust); text-align: center; margin: 6px 0 4px 0; }
        .delay-caption { text-align: center; color: var(--text-dim); font-size: 12.5px; margin-bottom: 30px; }
        .reason-box {
          background: var(--surface-2); border: 1px solid var(--border); border-radius: 8px;
          padding: 12px; color: var(--text); font-family: 'IBM Plex Sans', sans-serif;
          font-size: 14px; width: 100%; min-height: 88px; resize: none; margin-bottom: 8px;
        }
        .reason-box:focus-visible { outline: 2px solid var(--rust); }
        .reason-count { font-size: 11.5px; color: var(--text-dim); margin-bottom: 4px; text-align: right; }
        .reason-rejection { font-size: 12.5px; color: var(--rust); margin: 0 0 16px 0; line-height: 1.5; }
        .history-item { padding: 10px 0; border-bottom: 1px solid var(--border); }
        .history-top { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 3px; }
        .history-reason { font-size: 12.5px; color: var(--text-dim); }
        @media (prefers-reduced-motion: reduce) {
          .intercept, .toggle-knob, .app-chip { animation: none !important; transition: none !important; }
        }
      `}</style>

      <div className="fg-wrap">
        <p className="fg-caption">
          Clickable prototype — tap a blocked app for the override flow, or a restricted/watched app for the
          long-use check-in. Delays are shortened here so you can test them quickly.
        </p>
        <div className="fg-phone">
          <div className="fg-screen-outer">
            <div className="fg-statusbar">
              <span>9:41</span>
              <span>●●●</span>
            </div>

            <div className="fg-content">
              {screen === 'dashboard' && (
                <DashboardScreen
                  apps={apps}
                  otherApps={otherApps}
                  streak={streak}
                  onOpenApp={openIntercept}
                  onSimulateNudge={simulateNudge}
                />
              )}
              {screen === 'sleep' && (
                <ScheduleScreen
                  bedtime={bedtime}
                  setBedtime={setBedtime}
                  countdown={bedtimeCountdown}
                  classSchedule={EXAMPLE_CLASS_SCHEDULE}
                  classLockEnabled={classLockEnabled}
                  setClassLockEnabled={setClassLockEnabled}
                  classSilenceEnabled={classSilenceEnabled}
                  setClassSilenceEnabled={setClassSilenceEnabled}
                  apps={apps}
                  onOpenApp={openIntercept}
                />
              )}
              {screen === 'settings' && (
                <SettingsScreen
                  apps={apps}
                  onSetMode={setAppMode}
                  otherApps={otherApps}
                  onSetOtherAppWork={setOtherAppWork}
                  protectUninstall={protectUninstall}
                  setProtectUninstall={setProtectUninstall}
                  history={history}
                />
              )}
            </div>

            {intercept && (
              <InterceptOverlay
                app={intercept}
                step={overrideStep}
                delayLeft={delayLeft}
                reason={reason}
                setReason={updateReason}
                checking={checking}
                rejectionMsg={rejectionMsg}
                onClose={closeIntercept}
                onStartOverride={startOverride}
                onConfirm={confirmOverride}
              />
            )}

            {nudge && (
              <NudgeOverlay
                appName={nudge.appName}
                elapsed={nudge.elapsed}
                message={nudge.message}
                onTakeBreak={closeNudge}
                onKeepGoing={closeNudge}
              />
            )}

            <div className="fg-tabbar">
              <TabButton icon={<LayoutGrid size={18} />} label="Dashboard" active={screen === 'dashboard'} onClick={() => setScreen('dashboard')} />
              <TabButton icon={<Moon size={18} />} label="Schedule" active={screen === 'sleep'} onClick={() => setScreen('sleep')} />
              <TabButton icon={<SettingsIcon size={18} />} label="Settings" active={screen === 'settings'} onClick={() => setScreen('settings')} />
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function TabButton({ icon, label, active, onClick }) {
  return (
    <button className={`fg-tab ${active ? 'active' : ''}`} onClick={onClick}>
      {icon}
      <span>{label}</span>
    </button>
  );
}

function AppIcon({ app, size = 13 }) {
  const Icon = APP_ICONS[app.icon];
  return (
    <div className="app-chip-icon" style={{ background: app.color + '33' }}>
      <Icon size={size} color={app.color} />
    </div>
  );
}

function DashboardScreen({ apps, otherApps, streak, onOpenApp, onSimulateNudge }) {
  const blockedApps = apps.filter((a) => a.mode === 'block');
  const restrictedApps = apps.filter((a) => a.mode === 'restricted');
  const watchedFlagged = apps.filter((a) => a.mode === 'off');
  const watchedOther = otherApps.filter((a) => !a.isWork);
  const exemptCount = otherApps.filter((a) => a.isWork).length;

  return (
    <>
      <div className="fg-status-pill">
        <Lock size={13} /> System active — {blockedApps.length} blocked, {restrictedApps.length} restricted
      </div>
      <h1 className="fg-h1">Today</h1>
      <p className="fg-sub">Everything below is logged automatically. No manual tracking needed.</p>

      <div className="stat-grid">
        <div className="stat-card">
          <div className="stat-label">Screen time (blocked apps)</div>
          <div className="stat-num">38m</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Unlocks today</div>
          <div className="stat-num">22</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Blocked attempts</div>
          <div className="stat-num">5</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Streak</div>
          <div className="stat-num" style={{ color: streak > 0 ? '#7e9678' : '#b24b33', display: 'flex', alignItems: 'center', gap: 6 }}>
            <Flame size={18} /> {streak}d
          </div>
        </div>
      </div>

      {blockedApps.length > 0 && (
        <>
          <p className="section-label">Tap a blocked app to preview what happens when you try to open it</p>
          <div className="app-chip-row">
            {blockedApps.map((app) => (
              <button key={app.id} className="app-chip" onClick={() => onOpenApp(app)}>
                <AppIcon app={app} />
                {app.name}
              </button>
            ))}
          </div>
        </>
      )}

      {restrictedApps.length > 0 && (
        <>
          <p className="section-label">Running in restricted mode — tap to preview a long-use check-in</p>
          {restrictedApps.map((app) => (
            <button
              key={app.id}
              className="fg-card fg-card-btn"
              onClick={() => onSimulateNudge(app.name)}
            >
              <div className="fg-row-left" style={{ marginBottom: 6 }}>
                <AppIcon app={app} />
                <span style={{ fontWeight: 600 }}>{app.name}</span>
              </div>
              <p style={{ fontSize: 12.5, color: 'var(--text-dim)', margin: 0, lineHeight: 1.5, textAlign: 'left' }}>
                {app.restrictedLabel}
              </p>
            </button>
          ))}
        </>
      )}

      {(watchedFlagged.length > 0 || watchedOther.length > 0) && (
        <>
          <p className="section-label">
            Watched for long use ({exemptCount} work app{exemptCount === 1 ? '' : 's'} exempt) — tap to preview
          </p>
          <div className="app-chip-row">
            {watchedFlagged.map((app) => (
              <button key={app.id} className="app-chip" onClick={() => onSimulateNudge(app.name)}>
                <AppIcon app={app} />
                {app.name}
              </button>
            ))}
            {watchedOther.map((app) => (
              <button key={app.id} className="app-chip" onClick={() => onSimulateNudge(app.name)}>
                <AppIcon app={app} />
                {app.name}
              </button>
            ))}
          </div>
        </>
      )}
    </>
  );
}

function ScheduleScreen({ bedtime, setBedtime, countdown, classSchedule, classLockEnabled, setClassLockEnabled, classSilenceEnabled, setClassSilenceEnabled, apps, onOpenApp }) {
  const nextClass = getNextClass(classSchedule);
  const demoApp = apps.find((a) => a.id === 'ig') || apps[0];
  return (
    <>
      <h1 className="fg-h1">Schedule</h1>
      <p className="fg-sub">Locks apply automatically during these windows — nothing to remember to turn on.</p>

      <p className="section-label">Sleep lock</p>
      <div className="fg-card">
        <div className="stat-label">Locks in</div>
        <div className="stat-num" style={{ fontSize: 30, margin: '4px 0 14px 0' }}>{countdown}</div>
        <div className="fg-row" style={{ paddingTop: 0 }}>
          <span style={{ color: 'var(--text-dim)', fontSize: 13 }}>Bedtime cutoff</span>
          <input
            type="time"
            className="fg-input"
            value={bedtime}
            onChange={(e) => setBedtime(e.target.value)}
            aria-label="Bedtime cutoff"
          />
        </div>
        <p style={{ fontSize: 12, color: 'var(--text-dim)', margin: '10px 0 10px 0', lineHeight: 1.5 }}>
          At the cutoff, every flagged app — including ones normally in Restricted mode — drops to fully
          blocked until morning. Calls and real messaging are never affected, at any time.
        </p>
        <button
          className="btn-ghost"
          style={{ marginBottom: 0 }}
          onClick={() => onOpenApp(demoApp)}
        >
          Preview: try to open {demoApp.name} after bedtime
        </button>
      </div>

      <p className="section-label">Last night</p>
      <div className="fg-card">
        <div className="fg-row">
          <span className="fg-row-left">Last unlock</span>
          <span>12:41 AM</span>
        </div>
        <div className="fg-row">
          <span className="fg-row-left">First unlock</span>
          <span>7:02 AM</span>
        </div>
        <div className="fg-row">
          <span className="fg-row-left">Time on phone in bed</span>
          <span>14m</span>
        </div>
      </div>

      <p className="section-label">Class lock</p>
      <div className="fg-card">
        <div className="fg-row" style={{ borderBottom: 'none' }}>
          <div className="fg-row-left">Lock blocked apps during class</div>
          <button
            className={`toggle ${classLockEnabled ? 'on' : ''}`}
            onClick={() => setClassLockEnabled((v) => !v)}
            aria-label="Toggle class lock"
          >
            <div className="toggle-knob" />
          </button>
        </div>
        {classLockEnabled && (
          <div style={{ paddingTop: 10, borderTop: '1px solid var(--border)', marginTop: 10 }}>
            {nextClass ? (
              <>
                <div className="stat-label">Next class in</div>
                <div className="stat-num" style={{ fontSize: 26, margin: '4px 0 4px 0' }}>{nextClass.countdown}</div>
                <p style={{ fontSize: 13, color: 'var(--text-dim)', margin: '0 0 14px 0' }}>{nextClass.name} · {nextClass.time}</p>
              </>
            ) : (
              <p style={{ fontSize: 13, color: 'var(--text-dim)', margin: '0 0 14px 0' }}>No upcoming classes this week.</p>
            )}
            <div className="fg-row" style={{ borderTop: '1px solid var(--border)', paddingTop: 10 }}>
              <div className="fg-row-left">Silence everything except repeat callers</div>
              <button
                className={`toggle ${classSilenceEnabled ? 'on' : ''}`}
                onClick={() => setClassSilenceEnabled((v) => !v)}
                aria-label="Toggle silence except repeat callers"
              >
                <div className="toggle-knob" />
              </button>
            </div>
            {classSilenceEnabled && (
              <p style={{ fontSize: 12, color: 'var(--text-dim)', margin: '8px 0 0 0', lineHeight: 1.5 }}>
                Uses Android's built-in repeat-caller bypass — if the same number calls twice within 15
                minutes, the second call rings through. Everything else stays silent.
              </p>
            )}
          </div>
        )}
      </div>
      <p style={{ fontSize: 12, color: 'var(--text-dim)', margin: '-6px 0 14px 0', lineHeight: 1.5 }}>
        Using an example timetable for now — upload your real weekly schedule and I'll swap this in. During a
        class window, your Block-mode apps behave exactly like the preview on the Dashboard.
      </p>
      <div className="fg-card">
        {classSchedule.map((c, i) => (
          <div className="fg-row" key={i}>
            <span className="fg-row-left">{c.day} · {c.start}–{c.end}</span>
            <span>{c.name}</span>
          </div>
        ))}
      </div>
    </>
  );
}

function SettingsScreen({ apps, onSetMode, otherApps, onSetOtherAppWork, protectUninstall, setProtectUninstall, history }) {
  return (
    <>
      <h1 className="fg-h1">Settings</h1>
      <p className="fg-sub">What's blocked, what's restricted, and how hard it is to get around.</p>

      <p className="section-label">Apps</p>
      <div className="fg-card">
        {apps.map((app) => (
          <div key={app.id} style={{ padding: '10px 0', borderBottom: '1px solid var(--border)' }}>
            <div className="fg-row" style={{ border: 'none', padding: 0 }}>
              <div className="fg-row-left">
                <AppIcon app={app} />
                {app.name}
              </div>
              <div className="mode-seg">
                <button className={`mode-btn ${app.mode === 'off' ? 'active' : ''}`} onClick={() => onSetMode(app.id, 'off')}>
                  Off
                </button>
                {app.supportsRestricted && (
                  <button className={`mode-btn ${app.mode === 'restricted' ? 'active' : ''}`} onClick={() => onSetMode(app.id, 'restricted')}>
                    Restricted
                  </button>
                )}
                <button className={`mode-btn ${app.mode === 'block' ? 'active' : ''}`} onClick={() => onSetMode(app.id, 'block')}>
                  Block
                </button>
              </div>
            </div>
            {app.mode === 'restricted' && (
              <p style={{ fontSize: 12, color: 'var(--text-dim)', margin: '8px 0 0 32px', lineHeight: 1.5 }}>
                {app.restrictedLabel}{' '}
                <span style={{ color: 'var(--rust)' }}>Best-effort — app updates can occasionally break this.</span>
              </p>
            )}
          </div>
        ))}
      </div>

      <p className="section-label">Long-use check-ins</p>
      <p style={{ fontSize: 12, color: 'var(--text-dim)', margin: '-6px 0 10px 0', lineHeight: 1.5 }}>
        Any app you can actually spend time in gets a check-in after a while of continuous use —
        except the ones you mark Work below. Restricted and Off apps above are watched too.
      </p>
      <div className="fg-card">
        {otherApps.map((app) => (
          <div className="fg-row" key={app.id}>
            <div className="fg-row-left">
              <AppIcon app={app} />
              {app.name}
            </div>
            <div className="mode-seg">
              <button className={`mode-btn ${!app.isWork ? 'active' : ''}`} onClick={() => onSetOtherAppWork(app.id, false)}>
                Watched
              </button>
              <button className={`mode-btn ${app.isWork ? 'active' : ''}`} onClick={() => onSetOtherAppWork(app.id, true)}>
                Work
              </button>
            </div>
          </div>
        ))}
      </div>

      <p className="section-label">Privacy & sync</p>
      <div className="fg-card">
        <div className="fg-row-left" style={{ marginBottom: 8 }}>
          <ShieldCheck size={16} color="#7e9678" />
          <span style={{ fontWeight: 600 }}>Everything stays on your devices</span>
        </div>
        <p style={{ fontSize: 12.5, color: 'var(--text-dim)', margin: 0, lineHeight: 1.6 }}>
          Screen time, unlocks, override history, streaks — none of it is ever readable by a server, including
          ours. No analytics or crash-reporting SDKs are bundled in either — that's exactly the kind of thing
          that quietly leaks usage patterns. Syncing between your phone and Mac is end-to-end encrypted: the
          sync storage only ever sees scrambled data it can't open. The one deliberate exception is the
          override-reason check, which sends just that one line of text off-device to be judged — nothing
          else about your usage ever leaves.
        </p>
      </div>

      <p className="section-label">Protection</p>
      <div className="fg-card">
        <div className="fg-row">
          <div className="fg-row-left">
            <ShieldCheck size={16} color={protectUninstall ? '#c08a3e' : '#8992a1'} />
            Hard to uninstall
          </div>
          <button
            className={`toggle ${protectUninstall ? 'on' : ''}`}
            onClick={() => setProtectUninstall((v) => !v)}
            aria-label="Toggle uninstall protection"
          >
            <div className="toggle-knob" />
          </button>
        </div>
        {protectUninstall && (
          <p style={{ fontSize: 12.5, color: 'var(--text-dim)', margin: '10px 0 0 0', lineHeight: 1.5 }}>
            Removing the app will require a 3-day cooldown request — no single-tap uninstall.
          </p>
        )}
      </div>

      <p className="section-label">Override history</p>
      <div className="fg-card">
        {history.length === 0 && <p style={{ fontSize: 13, color: 'var(--text-dim)' }}>No overrides yet.</p>}
        {history.map((h, i) => (
          <div className="history-item" key={i}>
            <div className="history-top">
              <span>{h.app}</span>
              <span style={{ color: 'var(--text-dim)' }}>{h.time}</span>
            </div>
            <div className="history-reason">{h.reason}</div>
          </div>
        ))}
      </div>
    </>
  );
}

function NudgeOverlay({ appName, elapsed, message, onTakeBreak, onKeepGoing }) {
  return (
    <div className="intercept">
      <div className="intercept-icon" style={{ background: 'rgba(126,150,120,0.18)' }}>
        <Flame size={26} color="#7e9678" />
      </div>
      <h2 className="intercept-title">Still on {appName}?</h2>
      <p className="intercept-body">
        You've been here for about {elapsed}. {message}
      </p>
      <button className="btn-primary" onClick={onTakeBreak}>Take a break</button>
      <button className="btn-ghost" onClick={onKeepGoing}>Keep going</button>
    </div>
  );
}

function InterceptOverlay({ app, step, delayLeft, reason, setReason, checking, rejectionMsg, onClose, onStartOverride, onConfirm }) {
  const Icon = APP_ICONS[app.icon];
  const reasonOk = reason.trim().length >= MIN_REASON_LENGTH;

  return (
    <div className="intercept">
      <div className="intercept-icon" style={{ background: app.color + '33' }}>
        <Icon size={26} color={app.color} />
      </div>

      {step === 'blocked' && (
        <>
          <h2 className="intercept-title">{app.name} is blocked</h2>
          <p className="intercept-body">This app is off-limits right now. That's the system working as designed.</p>
          <button className="btn-primary" onClick={onClose}>Close</button>
          <button className="btn-ghost" onClick={onStartOverride}>Request override</button>
        </>
      )}

      {step === 'delay' && (
        <>
          <div className="override-steps">
            <div className="override-step done" />
            <div className="override-step" />
            <div className="override-step" />
          </div>
          <h2 className="intercept-title">Step 1 — Wait it out</h2>
          <p className="intercept-body">If the urge is still there once this reaches zero, you can continue.</p>
          <div className="delay-num">{delayLeft}s</div>
          <p className="delay-caption">Most urges pass before this hits zero.</p>
          <button className="btn-primary" onClick={onClose}>Never mind, stay blocked</button>
        </>
      )}

      {step === 'reason' && (
        <>
          <div className="override-steps">
            <div className="override-step done" />
            <div className="override-step done" />
            <div className="override-step" />
          </div>
          <h2 className="intercept-title">Step 2 — Explain why</h2>
          <p className="intercept-body">Write the actual reason. Vague or lazy answers get bounced back.</p>
          <textarea
            className="reason-box"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Why do you need this right now?"
            aria-label="Reason for override"
            disabled={checking}
          />
          <div className="reason-count">{reason.trim().length}/{MIN_REASON_LENGTH} characters</div>
          {rejectionMsg && <p className="reason-rejection">{rejectionMsg}</p>}
          <button className="btn-primary" onClick={onClose}>Never mind, stay blocked</button>
          <button
            className="btn-ghost"
            onClick={onConfirm}
            disabled={!reasonOk || checking}
            style={{ opacity: reasonOk && !checking ? 1 : 0.4, cursor: reasonOk && !checking ? 'pointer' : 'not-allowed' }}
          >
            {checking ? 'Checking your reason…' : 'Unlock for 5 minutes'}
          </button>
        </>
      )}

      {step === 'unlocked' && (
        <>
          <h2 className="intercept-title">Unlocked for 5 minutes</h2>
          <p className="intercept-body">Logged to your override history. Your streak just reset to 0.</p>
          <button className="btn-primary" onClick={onClose}>Return to dashboard</button>
        </>
      )}
    </div>
  );
}

async function checkReason(reason, appName) {
  const trimmed = reason.trim();
  if (trimmed.length < MIN_REASON_LENGTH) {
    return { valid: false, feedback: `Needs at least ${MIN_REASON_LENGTH} characters.` };
  }
  try {
    const response = await fetch('https://api.anthropic.com/v1/messages', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        model: 'claude-sonnet-4-6',
        max_tokens: 200,
        messages: [
          {
            role: 'user',
            content:
              `You are a strict but fair gatekeeper inside a personal focus app. The user is trying to ` +
              `override a block on "${appName}" and must give a real, specific reason. Reject anything ` +
              `vague, generic, a joke, keyboard-mashed, or just padded to hit a character count (e.g. ` +
              `"I really need to check this right now because it's important" is vague and should be ` +
              `rejected). Accept anything that reads like a genuine, concrete reason a real person would ` +
              `type in a hurry, even if brief.\n\n` +
              `Reason submitted: "${trimmed}"\n\n` +
              `Respond with ONLY raw JSON, no markdown fences, no preamble, in exactly this shape:\n` +
              `{"valid": true or false, "feedback": "one short sentence, said directly to the user, max 15 words"}`,
          },
        ],
      }),
    });
    const data = await response.json();
    const textBlock = (data.content || []).find((b) => b.type === 'text');
    const raw = textBlock ? textBlock.text : '';
    const cleaned = raw.replace(/```json|```/g, '').trim();
    const parsed = JSON.parse(cleaned);
    return { valid: !!parsed.valid, feedback: parsed.feedback || '' };
  } catch (err) {
    return heuristicCheck(trimmed);
  }
}

function heuristicCheck(text) {
  const lower = text.toLowerCase();
  const words = lower.split(/\s+/).filter(Boolean);
  const uniqueWords = new Set(words);
  const lazyPhrases = ['idk', 'no reason', 'just because', 'test test', 'asdf', 'lol', 'nothing really', 'dont know'];
  if (uniqueWords.size < 4) {
    return { valid: false, feedback: "That's too repetitive to count as a real reason." };
  }
  if (lazyPhrases.some((p) => lower.includes(p))) {
    return { valid: false, feedback: 'That reads like a placeholder, not a real reason.' };
  }
  return { valid: true, feedback: '' };
}

function getCountdownToBedtime(bedtime) {
  const [h, m] = bedtime.split(':').map(Number);
  const now = new Date();
  const target = new Date(now);
  target.setHours(h, m, 0, 0);
  if (target < now) target.setDate(target.getDate() + 1);
  const diffMs = target - now;
  const hours = Math.floor(diffMs / (1000 * 60 * 60));
  const mins = Math.floor((diffMs / (1000 * 60)) % 60);
  return `${hours}h ${mins}m`;
}

const DAY_INDEX = { Sun: 0, Mon: 1, Tue: 2, Wed: 3, Thu: 4, Fri: 5, Sat: 6 };

function getNextClass(schedule) {
  const now = new Date();
  let best = null;
  for (const c of schedule) {
    for (let offset = 0; offset < 8; offset++) {
      const d = new Date(now);
      d.setDate(d.getDate() + offset);
      if (d.getDay() !== DAY_INDEX[c.day]) continue;
      const [h, m] = c.start.split(':').map(Number);
      d.setHours(h, m, 0, 0);
      if (d <= now) continue;
      if (!best || d < best.date) {
        best = { date: d, name: c.name, time: `${c.start}\u2013${c.end}` };
      }
      break;
    }
  }
  if (!best) return null;
  const diffMs = best.date - now;
  const hours = Math.floor(diffMs / (1000 * 60 * 60));
  const mins = Math.floor((diffMs / (1000 * 60)) % 60);
  return { name: best.name, time: best.time, countdown: `${hours}h ${mins}m` };
}
