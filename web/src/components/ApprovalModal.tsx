import React from 'react';
import { ApprovalRequest } from '../types/nando';

interface ApprovalModalProps {
  request: ApprovalRequest;
  onApprove: () => void;
  onDeny: () => void;
}

export const ApprovalModal: React.FC<ApprovalModalProps> = ({
  request,
  onApprove,
  onDeny,
}) => {
  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="approval-title">
      <div className="hud-panel modal-card">
        <div className="panel-header">
          <span className="panel-title" id="approval-title">
            USER APPROVAL REQUIRED — {request.title}
          </span>
          <span className="hud-badge">STRICT GATE</span>
        </div>
        <div className="approval-grid">
          <div>
            <strong>WHAT:</strong> {request.whatToDo}
          </div>
          <div>
            <strong>WHY:</strong> {request.whyToDo}
          </div>
          <div>
            <strong>PERMISSIONS:</strong> {request.requiredPermissions}
          </div>
          <div>
            <strong>CHANGES:</strong> {request.potentialChanges}
          </div>
        </div>
        <div className="approval-question">May I proceed?</div>
        <div className="modal-actions">
          <button type="button" className="btn-deny" onClick={onDeny}>
            Deny / Cancel
          </button>
          <button type="button" className="btn-approve" onClick={onApprove}>
            Approve &amp; Proceed
          </button>
        </div>
      </div>
    </div>
  );
};
