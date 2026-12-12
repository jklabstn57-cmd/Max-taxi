import React, { useEffect, useState } from 'react';
import { Camera, CheckCircle2, User, X } from 'lucide-react';
import { SaveProfilePayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import { UserProfileRecord, UserRole } from '../types/maxtrack';

interface ProfilesModalProps {
  profiles: UserProfileRecord[];
  strings: AppStrings;
  onSave: (payload: SaveProfilePayload) => Promise<void>;
  onClose: () => void;
}

const ROLES: UserRole[] = ['CUSTOMER', 'DRIVER', 'MANAGER', 'OWNER'];

export const ProfilesModal: React.FC<ProfilesModalProps> = ({
  profiles,
  strings,
  onSave,
  onClose
}) => {
  const [selectedRole, setSelectedRole] = useState<UserRole>('CUSTOMER');
  const current = profiles.find((p) => p.role === selectedRole);

  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [addressOrBranch, setAddressOrBranch] = useState('');
  const [badgeOrLicense, setBadgeOrLicense] = useState('');
  const [assignedVehicleReg, setAssignedVehicleReg] = useState('');
  const [photoUri, setPhotoUri] = useState('');
  const [notes, setNotes] = useState('');
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  useEffect(() => {
    setFullName(current?.fullName ?? '');
    setPhone(current?.phone ?? '');
    setEmail(current?.email ?? '');
    setAddressOrBranch(current?.addressOrBranch ?? '');
    setBadgeOrLicense(current?.badgeOrLicense ?? '');
    setAssignedVehicleReg(current?.assignedVehicleReg ?? '');
    setPhotoUri(current?.photoUri ?? '');
    setNotes(current?.notes ?? '');
    setFeedback(null);
  }, [selectedRole, current?.id, current?.fullName, current?.phone, current?.email, current?.addressOrBranch, current?.badgeOrLicense, current?.assignedVehicleReg, current?.photoUri, current?.notes]);

  const roleLabel = (role: UserRole): string => {
    switch (role) {
      case 'CUSTOMER':
        return strings.roleCustomer;
      case 'DRIVER':
        return strings.roleDriver;
      case 'MANAGER':
        return strings.roleManager;
      case 'OWNER':
        return strings.roleOwner;
    }
  };

  const handlePhotoFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    // Keep photoUri within Firestore rule 500-char limit by storing clean reference or compressed URL
    const objectLabel = `local-avatar://${file.name.slice(0, 80)}`;
    setPhotoUri(objectLabel);
    setFeedback({ type: 'ok', text: `Photo selected: ${file.name}` });
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setFeedback(null);
    try {
      await onSave({
        role: selectedRole,
        fullName,
        phone,
        email,
        addressOrBranch,
        badgeOrLicense,
        assignedVehicleReg,
        photoUri,
        notes
      });
      setFeedback({ type: 'ok', text: `${roleLabel(selectedRole)} profile saved to Firestore.` });
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err instanceof Error ? err.message : 'Unable to save profile.'
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="user-profiles-dialog">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div>
            <div className="mt-section-label">PHASE 1 OPERATIONAL ROLES</div>
            <h2 className="mt-heading" style={{ margin: 0, fontSize: 18 }}>
              {strings.profilesTitle}
            </h2>
          </div>
          <button type="button" className="mt-icon-btn" aria-label="Close profiles" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <div className="mt-seg-row mt-seg-4" style={{ marginBottom: 14 }}>
          {ROLES.map((r) => (
            <button
              key={r}
              type="button"
              className={`mt-seg-btn ${selectedRole === r ? 'active' : ''}`}
              data-testid={`profile-role-tab-${r.toLowerCase()}`}
              onClick={() => setSelectedRole(r)}
            >
              {roleLabel(r)}
            </button>
          ))}
        </div>

        <form onSubmit={handleSubmit}>
          <div className="mt-row-start" style={{ marginBottom: 14 }}>
            <div
              style={{
                width: 58,
                height: 58,
                borderRadius: '50%',
                border: '2px solid var(--mt-gold)',
                background: 'rgba(0, 229, 255, 0.14)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0
              }}
            >
              <User size={28} color="#FFC107" />
            </div>
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 700, fontSize: 14 }}>{fullName || roleLabel(selectedRole)}</div>
              <div className="mt-muted" style={{ fontSize: 11.5 }}>
                {selectedRole === 'CUSTOMER'
                  ? 'No login or OTP required in Phase 1. Phone is requested at booking.'
                  : `${roleLabel(selectedRole)} profile synced to shared Firestore trial workspace.`}
              </div>
              <label
                className="mt-pill-btn mt-pill-gold"
                style={{ marginTop: 6, cursor: 'pointer', display: 'inline-flex' }}
                data-testid="profile-pick-photo-button"
              >
                <Camera size={13} />
                <span>{strings.selectPhotoCta}</span>
                <input
                  type="file"
                  accept="image/*"
                  style={{ display: 'none' }}
                  onChange={handlePhotoFile}
                />
              </label>
            </div>
          </div>

          <div className="mt-field">
            <label className="mt-label">Full Name</label>
            <input
              className="mt-input"
              data-testid="profile-name-input"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder="Enter full name"
              required
            />
          </div>

          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label">Phone</label>
              <input
                className="mt-input"
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="10-digit mobile"
              />
            </div>
            <div className="mt-field">
              <label className="mt-label">Email</label>
              <input
                className="mt-input"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@maxtrack.in"
              />
            </div>
          </div>

          <div className="mt-field">
            <label className="mt-label">Branch / Location</label>
            <input
              className="mt-input"
              value={addressOrBranch}
              onChange={(e) => setAddressOrBranch(e.target.value)}
              placeholder="Dindigul, Tamil Nadu"
            />
          </div>

          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label">Badge / License ID</label>
              <input
                className="mt-input"
                value={badgeOrLicense}
                onChange={(e) => setBadgeOrLicense(e.target.value)}
                placeholder="TN57 Badge / Role ID"
              />
            </div>
            <div className="mt-field">
              <label className="mt-label">Assigned Vehicle / Scope</label>
              <input
                className="mt-input"
                value={assignedVehicleReg}
                onChange={(e) => setAssignedVehicleReg(e.target.value)}
                placeholder="TN 57 AC 7824"
              />
            </div>
          </div>

          <div className="mt-field">
            <label className="mt-label">Notes</label>
            <input
              className="mt-input"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Role responsibilities or notes"
            />
          </div>

          {feedback && (
            <div className={`mt-banner ${feedback.type === 'ok' ? 'mt-banner-cyan' : 'mt-banner-red'}`}>
              <span className="mt-row-start">
                {feedback.type === 'ok' && <CheckCircle2 size={15} color="#00E676" />}
                <span>{feedback.text}</span>
              </span>
            </div>
          )}

          <button
            type="submit"
            className="mt-btn-gold"
            disabled={saving}
            data-testid="profile-save-button"
          >
            {saving ? 'SAVING...' : strings.saveProfileCta}
          </button>
        </form>
      </div>
    </div>
  );
};
