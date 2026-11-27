import React from 'react';

interface NandoCoreProps {
  online: boolean;
  activeBrainLabel: string;
  animationsEnabled: boolean;
}

export const NandoCore: React.FC<NandoCoreProps> = ({
  online,
  activeBrainLabel,
  animationsEnabled,
}) => {
  return (
    <div className="core-column">
      <div className={`reactor-shell ${animationsEnabled ? 'animated' : ''}`}>
        <div className="reactor-ring outer" />
        <div className="reactor-ring middle" />
        <div className="reactor-ring inner" />
        <div className="reactor-center">
          <div className="reactor-brand">NANDO</div>
          <div className={`reactor-status ${online ? 'online' : 'offline'}`}>
            <span className="status-dot" />
            {online ? 'ONLINE' : 'OFFLINE'}
          </div>
          <div className="reactor-brain">{activeBrainLabel} • Phase 1</div>
        </div>
      </div>

      <div className="hud-panel globe-card">
        <img
          src="/assets/img_holo_globe.jpg"
          alt="Holographic telemetry globe"
          className="globe-img"
        />
        <div>
          <div className="panel-title">GLOBAL TELEMETRY LINK</div>
          <p className="muted-copy">
            Strict User Control enforced. Browser sandbox never claims OS-restricted device access.
          </p>
        </div>
      </div>
    </div>
  );
};
