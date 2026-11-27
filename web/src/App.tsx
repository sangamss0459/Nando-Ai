import React, { useEffect, useState } from 'react';
import { ApprovalModal } from './components/ApprovalModal';
import { NandoCore } from './components/NandoCore';
import {
  AiProviderId,
  ApprovalRequest,
  AssistantLanguage,
  AssistantPersonality,
  BrainDescriptor,
  BrowserTelemetry,
  NandoWebSettings,
} from './types/nando';

const BRAINS: BrainDescriptor[] = [
  {
    id: 'gemini',
    brainLabel: 'Gemini Brain',
    providerName: 'Google Gemini',
    statusLabel: 'Disconnected (Phase 2)',
    description: 'Multimodal reasoning & long-context coding adapter slot.',
  },
  {
    id: 'openai_gpt',
    brainLabel: 'GPT Brain',
    providerName: 'OpenAI GPT',
    statusLabel: 'Disconnected (Phase 2)',
    description: 'Structured reasoning & tool orchestration adapter slot.',
  },
  {
    id: 'anthropic_claude',
    brainLabel: 'Claude Brain',
    providerName: 'Anthropic Claude',
    statusLabel: 'Disconnected (Phase 2)',
    description: 'Architecture synthesis & deep code review adapter slot.',
  },
  {
    id: 'deepseek',
    brainLabel: 'DeepSeek Brain',
    providerName: 'DeepSeek',
    statusLabel: 'Disconnected (Phase 2)',
    description: 'Algorithmic coding & technical verification adapter slot.',
  },
  {
    id: 'xai_grok',
    brainLabel: 'Grok Brain',
    providerName: 'xAI Grok',
    statusLabel: 'Disconnected (Phase 2)',
    description: 'Independent cross-check & critique adapter slot.',
  },
  {
    id: 'multi_brain',
    brainLabel: 'Multi-Brain Mode',
    providerName: 'Coordinator',
    statusLabel: 'Architecture Ready',
    description: 'Propose, review, and verify across user-approved providers.',
  },
];

const DEFAULT_SETTINGS: NandoWebSettings = {
  activeBrain: 'gemini',
  language: 'en',
  personality: 'calm_professional',
  animationsEnabled: true,
  memoryPaused: false,
};

type ViewTab = 'hud' | 'brains' | 'settings';

export function App() {
  const [view, setView] = useState<ViewTab>('hud');
  const [now, setNow] = useState(() => new Date());
  const [notice, setNotice] = useState<string | null>(null);
  const [pendingApproval, setPendingApproval] = useState<ApprovalRequest | null>(null);
  const [settings, setSettings] = useState<NandoWebSettings>(() => {
    try {
      const saved = localStorage.getItem('nando_web_settings');
      return saved ? { ...DEFAULT_SETTINGS, ...JSON.parse(saved) } : DEFAULT_SETTINGS;
    } catch {
      return DEFAULT_SETTINGS;
    }
  });
  const [telemetry, setTelemetry] = useState<BrowserTelemetry>({
    online: navigator.onLine,
    batteryLabel: 'Browser Restricted',
    cpuThreadsLabel: navigator.hardwareConcurrency
      ? `${navigator.hardwareConcurrency} Threads (Usage Restricted)`
      : 'Unavailable in Browser',
    ramLabel:
      'deviceMemory' in navigator
        ? `~${(navigator as Navigator & { deviceMemory?: number }).deviceMemory} GB Device Hint`
        : 'Unavailable in Browser',
    storageLabel: 'Checking...',
  });

  useEffect(() => {
    localStorage.setItem('nando_web_settings', JSON.stringify(settings));
  }, [settings]);

  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  useEffect(() => {
    const syncOnline = () =>
      setTelemetry((prev) => ({ ...prev, online: navigator.onLine }));
    window.addEventListener('online', syncOnline);
    window.addEventListener('offline', syncOnline);

    if (navigator.storage?.estimate) {
      navigator.storage.estimate().then((est) => {
        if (est.quota) {
          const usedMb = ((est.usage ?? 0) / (1024 * 1024)).toFixed(1);
          const quotaGb = (est.quota / (1024 * 1024 * 1024)).toFixed(1);
          setTelemetry((prev) => ({
            ...prev,
            storageLabel: `${usedMb} MB / ${quotaGb} GB Quota`,
          }));
        }
      });
    } else {
      setTelemetry((prev) => ({ ...prev, storageLabel: 'Unavailable in Browser' }));
    }

    const navWithBattery = navigator as Navigator & {
      getBattery?: () => Promise<{ level: number; charging: boolean }>;
    };
    if (navWithBattery.getBattery) {
      navWithBattery
        .getBattery()
        .then((b) => {
          setTelemetry((prev) => ({
            ...prev,
            batteryLabel: `${Math.round(b.level * 100)}%${b.charging ? ' (Charging)' : ''}`,
          }));
        })
        .catch(() => {});
    }

    return () => {
      window.removeEventListener('online', syncOnline);
      window.removeEventListener('offline', syncOnline);
    };
  }, []);

  const activeBrain = BRAINS.find((b) => b.id === settings.activeBrain) ?? BRAINS[0];

  const greetingText = (() => {
    if (settings.language === 'hi') {
      return 'नमस्ते, मैं नंदो हूँ। फेज़ 1 वेब HUD सक्रिय है। मैं कोई भी कार्य करने से पहले आपसे अनुमति लूँगी।';
    }
    if (settings.language === 'hinglish') {
      return 'Namaste, main Nando hoon. Phase 1 Web HUD ready hai. Koi bhi action lene se pehle main aapse permission poochungi.';
    }
    return 'Hello, I am Nando. Phase 1 Web HUD is active. I will always explain my plan and ask before acting.';
  })();

  const requestExternalOpen = (label: string, url: string) => {
    setPendingApproval({
      title: `Open ${label}`,
      whatToDo: `Open ${url} in a new browser tab.`,
      whyToDo: `You selected ${label} from the NANDO Web HUD Quick Actions.`,
      requiredPermissions: 'Standard browser window.open navigation.',
      potentialChanges: 'Opens an external website in a new tab.',
      onApproved: () => {
        window.open(url, '_blank', 'noopener,noreferrer');
        setNotice(`Opened ${label} after your approval.`);
      },
    });
  };

  return (
    <div className="hud-shell">
      <header className="hud-header">
        <div className="clock-block">
          <div className="clock-time">{now.toLocaleTimeString()}</div>
          <div className="clock-date">{now.toDateString().toUpperCase()}</div>
        </div>

        <div className="brand-block">
          <div className="brand-title">NANDO AI</div>
          <div className="header-telemetry">
            <span className={telemetry.online ? 'ok-text' : 'warn-text'}>
              {telemetry.online ? '● ONLINE' : '● OFFLINE'}
            </span>
            <span>BAT: {telemetry.batteryLabel}</span>
          </div>
        </div>

        <div className="window-controls">
          <button type="button" className="hud-btn" onClick={() => setView('hud')}>
            HUD
          </button>
          <button type="button" className="hud-btn" onClick={() => setView('brains')}>
            Brains
          </button>
          <button type="button" className="hud-btn" onClick={() => setView('settings')}>
            Settings
          </button>
        </div>
      </header>

      {notice && (
        <div className="notice-bar">
          <span>{notice}</span>
          <button type="button" onClick={() => setNotice(null)}>
            Dismiss
          </button>
        </div>
      )}

      {view === 'hud' && (
        <main className="hud-grid">
          <section className="hud-col">
            <div className="hud-panel">
              <div className="panel-header">
                <span className="panel-title">NANDO ASSISTANT</span>
                <span className="hud-badge">PHASE 1</span>
              </div>
              <div className="avatar-row">
                <img
                  src="/assets/img_nando_avatar.jpg"
                  alt="NANDO AI female assistant portrait"
                  className="avatar-img"
                />
                <div className="speech-bubble">{greetingText}</div>
              </div>
            </div>

            <div className="hud-panel">
              <div className="panel-header">
                <span className="panel-title">SYSTEM STATUS</span>
                <span className="hud-badge">BROWSER API</span>
              </div>
              <div className="telemetry-list">
                <div><span>CPU</span><strong>{telemetry.cpuThreadsLabel}</strong></div>
                <div><span>RAM</span><strong>{telemetry.ramLabel}</strong></div>
                <div><span>STORAGE</span><strong>{telemetry.storageLabel}</strong></div>
                <div><span>NETWORK</span><strong>{telemetry.online ? 'ONLINE' : 'OFFLINE'}</strong></div>
              </div>
              <button
                type="button"
                className="brain-chip"
                onClick={() => setView('brains')}
              >
                Active AI: {activeBrain.brainLabel} (Switch)
              </button>
            </div>
          </section>

          <NandoCore
            online={telemetry.online}
            activeBrainLabel={activeBrain.brainLabel}
            animationsEnabled={settings.animationsEnabled}
          />

          <section className="hud-col">
            <div className="hud-panel">
              <div className="panel-header">
                <span className="panel-title">QUICK ACTIONS</span>
                <span className="hud-badge">APPROVAL GATE</span>
              </div>
              <div className="actions-grid">
                <button
                  type="button"
                  className="action-tile"
                  onClick={() =>
                    setNotice('Web browser cannot enumerate installed native OS apps (browser sandbox).')
                  }
                >
                  Open Apps
                </button>
                <button
                  type="button"
                  className="action-tile"
                  onClick={() => requestExternalOpen('YouTube', 'https://www.youtube.com')}
                >
                  YouTube
                </button>
                <button
                  type="button"
                  className="action-tile"
                  onClick={() => requestExternalOpen('WhatsApp Web', 'https://web.whatsapp.com')}
                >
                  WhatsApp
                </button>
                <button
                  type="button"
                  className="action-tile"
                  onClick={() => requestExternalOpen('Web Search', 'https://www.google.com')}
                >
                  Browse Web
                </button>
                <button
                  type="button"
                  className="action-tile"
                  onClick={() => setNotice('Coding Studio launches in Phase 5.')}
                >
                  Coding
                </button>
                <button
                  type="button"
                  className="action-tile"
                  onClick={() => setView('brains')}
                >
                  More Tools
                </button>
              </div>
            </div>

            <div className="hud-panel">
              <div className="panel-header">
                <span className="panel-title">FEATURES ROADMAP</span>
                <span className="hud-badge">PHASES 2–8</span>
              </div>
              <ul className="feature-list">
                <li><span>Voice-to-Voice Chat</span><em>Phase 3</em></li>
                <li><span>Text Chat Studio</span><em>Phase 2</em></li>
                <li><span>Memory Center</span><em>Phase 4</em></li>
                <li><span>Coding Studio</span><em>Phase 5</em></li>
                <li><span>Ethical Hacking Lab</span><em>Phase 6</em></li>
                <li><span>Plugin &amp; Multi-Agent Center</span><em>Phase 8</em></li>
              </ul>
            </div>
          </section>
        </main>
      )}

      {view === 'brains' && (
        <main className="subview-container">
          <div className="hud-panel">
            <div className="panel-header">
              <span className="panel-title">AI BRAIN CONTROL CENTER</span>
              <span className="hud-badge">PHASE 2 ADAPTERS PENDING</span>
            </div>
            <div className="brain-grid">
              {BRAINS.map((brain) => (
                <button
                  key={brain.id}
                  type="button"
                  className={`brain-card ${settings.activeBrain === brain.id ? 'selected' : ''}`}
                  onClick={() => {
                    setSettings((s) => ({ ...s, activeBrain: brain.id as AiProviderId }));
                    setNotice(`Selected ${brain.brainLabel}. Live API connections activate in Phase 2.`);
                  }}
                >
                  <div className="brain-card-top">
                    <strong>{brain.brainLabel}</strong>
                    <span className="hud-badge">{brain.statusLabel}</span>
                  </div>
                  <p>{brain.description}</p>
                </button>
              ))}
            </div>
          </div>
        </main>
      )}

      {view === 'settings' && (
        <main className="subview-container">
          <div className="hud-panel">
            <div className="panel-header">
              <span className="panel-title">SETTINGS &amp; USER CONTROL</span>
              <span className="hud-badge">LOCALSTORAGE</span>
            </div>
            <div className="settings-form">
              <label>
                Assistant Language
                <select
                  value={settings.language}
                  onChange={(e) =>
                    setSettings((s) => ({ ...s, language: e.target.value as AssistantLanguage }))
                  }
                >
                  <option value="en">English</option>
                  <option value="hi">Hindi</option>
                  <option value="hinglish">Hinglish</option>
                </select>
              </label>

              <label>
                Personality Mode
                <select
                  value={settings.personality}
                  onChange={(e) =>
                    setSettings((s) => ({
                      ...s,
                      personality: e.target.value as AssistantPersonality,
                    }))
                  }
                >
                  <option value="calm_professional">Calm &amp; Intelligent</option>
                  <option value="expressive_friendly">Friendly &amp; Expressive</option>
                  <option value="concise_tactical">Concise HUD Mode</option>
                </select>
              </label>

              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={settings.animationsEnabled}
                  onChange={(e) =>
                    setSettings((s) => ({ ...s, animationsEnabled: e.target.checked }))
                  }
                />
                Animated Circular HUD Core
              </label>

              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={settings.memoryPaused}
                  onChange={(e) =>
                    setSettings((s) => ({ ...s, memoryPaused: e.target.checked }))
                  }
                />
                Pause Persistent Memory (Phase 4 Ready)
              </label>
            </div>
          </div>
        </main>
      )}

      <footer className="hud-dock">
        <button type="button" onClick={() => setView('hud')}>Home</button>
        <button type="button" onClick={() => setNotice('File Manager launches in Phase 7.')}>Files</button>
        <button type="button" onClick={() => setNotice('Media Gallery picker is available in Android or Phase 7 Web.')}>Gallery</button>
        <button type="button" className="mic-pill" onClick={() => setNotice('Voice-to-Voice (Phase 3). Microphone is OFF.')}>
          MIC • IDLE
        </button>
        <button type="button" onClick={() => setNotice('Speech output stopped / idle.')}>Stop</button>
        <button type="button" onClick={() => setView('settings')}>Settings</button>
      </footer>

      {pendingApproval && (
        <ApprovalModal
          request={pendingApproval}
          onApprove={() => {
            const action = pendingApproval.onApproved;
            setPendingApproval(null);
            action();
          }}
          onDeny={() => {
            setPendingApproval(null);
            setNotice('Action cancelled. NANDO took no action.');
          }}
        />
      )}
    </div>
  );
}
export default App;
