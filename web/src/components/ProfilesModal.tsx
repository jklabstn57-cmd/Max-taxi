import React, { useEffect, useState } from 'react';
import { Camera, CheckCircle2, User, X } from 'lucide-react';
import { SaveProfilePayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import { USER_ROLE_DISPLAY, UserProfileRecord, UserRole } from '../types/maxtrack';

interface ProfilesModalProps {
  profiles: UserProfileRecord[];
  initialRole: UserRole;
  strings: AppStrings;
  onSelectRole: (role: UserRole) => void;
  onSave: (payload: SaveProfilePayload) => Promise<void>;
  onClose: () => void;
}

const ROLES: UserRole[] = ['CUSTOMER', 'DRIVER', 'MANAGER', 'OWNER'];

export const ProfilesModal: React.FC<ProfilesModalProps> = ({
  profiles,
  initialRole,
  strings,
  onSelectRole,
  onSave,
  onClose
}) => {
  const [selectedRole, setSelectedRole] = useState<UserRole>(initialRole);
  const current = profiles.find((p) => p.role === selectedRole);

  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [addressOrBranch, setAddressOrBranch] = useState('');
  const [badgeOrLicense, setBadgeOrLicense] = useState('');
  const [assignedVehicleReg, setAssignedVehicleReg] = useState('');
  const [photoUri, setPhotoUri] = useState('');
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState<string | null>(null);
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
    setPhotoPreviewUrl(
      current?.photoUri && (current.photoUri.startsWith('http') || current.photoUri.startsWith('data:'))
        ? current.photoUri
        : null
    );
    setNotes(current?.notes ?? '');
    setFeedback(null);
  }, [
    selectedRole,
    current?.id,
    current?.fullName,
    current?.phone,
    current?.email,
    current?.addressOrBranch,
    current?.badgeOrLicense,
    current?.assignedVehicleReg,
    current?.photoUri,
    current?.notes
  ]);

  useEffect(() => {
    return () => {
      if (photoPreviewUrl && photoPreviewUrl.startsWith('blob:')) {
        URL.revokeObjectURL(photoPreviewUrl);
      }
    };
  }, [photoPreviewUrl]);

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

  const phoneLabel =
    selectedRole === 'CUSTOMER'
      ? 'Mobile (Optional here — collected during booking)'
      : 'Contact Mobile';

  const addressLabel =
    selectedRole === 'CUSTOMER'
      ? 'Home / Pickup Area'
      : selectedRole === 'DRIVER'
        ? 'Primary Stand / Bay'
        : selectedRole === 'MANAGER'
          ? 'Dispatch Branch'
          : 'Head Office Address';

  const badgeLabel =
    selectedRole === 'CUSTOMER'
      ? 'Rider Preference / Tier'
      : selectedRole === 'DRIVER'
        ? 'TN57 Driving License / Badge No.'
        : selectedRole === 'MANAGER'
          ? 'Manager Employee ID'
          : 'Proprietor / GST / Reg ID';

  const vehicleScopeLabel =
    selectedRole === 'DRIVER' ? 'Assigned Vehicle Reg (TN57)' : 'Managed Fleet Scope';

  const handleRoleChange = (role: UserRole) => {
    setSelectedRole(role);
    onSelectRole(role);
  };

  const handlePhotoFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (photoPreviewUrl && photoPreviewUrl.startsWith('blob:')) {
      URL.revokeObjectURL(photoPreviewUrl);
    }
    if (typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function') {
      setPhotoPreviewUrl(URL.createObjectURL(file));
    }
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
        assignedVehicleReg: selectedRole === 'CUSTOMER' ? '' : assignedVehicleReg,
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
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              {strings.profilesTitle}
            </div>
            <div className="mt-muted" style={{ fontSize: 12 }}>
              Customer • Driver • Manager • Owner
            </div>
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
              onClick={() => handleRoleChange(r)}
            >
              {roleLabel(r)}
            </button>
          ))}
        </div>

        <form onSubmit={handleSubmit}>
          <div
            style={{
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              textAlign: 'center',
              gap: 8,
              marginBottom: 14
            }}
          >
            <div
              style={{
                width: 78,
                height: 78,
                borderRadius: '50%',
                border: '2px solid var(--mt-gold)',
                background: 'rgba(0, 229, 255, 0.14)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                overflow: 'hidden'
              }}
            >
              {photoPreviewUrl ? (
                <img
                  src={photoPreviewUrl}
                  alt="Profile photo"
                  style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                />
              ) : (
                <User size={34} color="#FFC107" />
              )}
            </div>

            <div className="mt-row-start" style={{ justifyContent: 'center', flexWrap: 'wrap' }}>
              <span className="mt-badge mt-badge-green">{USER_ROLE_DISPLAY[selectedRole]}</span>
              <label
                className="mt-pill-btn mt-pill-gold"
                style={{ cursor: 'pointer', display: 'inline-flex', minHeight: 32 }}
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
            {selectedRole === 'CUSTOMER' && (
              <div className="mt-muted" style={{ fontSize: 11 }}>
                No login or OTP required in Phase 1. Mobile is collected during cab booking.
              </div>
            )}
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

          <div className="mt-field">
            <label className="mt-label">{phoneLabel}</label>
            <input
              className="mt-input"
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="10-digit mobile"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">Email Address</label>
            <input
              className="mt-input"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@maxtrack.in"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">{addressLabel}</label>
            <input
              className="mt-input"
              value={addressOrBranch}
              onChange={(e) => setAddressOrBranch(e.target.value)}
              placeholder="Dindigul, Tamil Nadu"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">{badgeLabel}</label>
            <input
              className="mt-input"
              value={badgeOrLicense}
              onChange={(e) => setBadgeOrLicense(e.target.value)}
              placeholder="TN57 Badge / Role ID"
            />
          </div>

          {selectedRole !== 'CUSTOMER' && (
            <div className="mt-field">
              <label className="mt-label">{vehicleScopeLabel}</label>
              <input
                className="mt-input"
                value={assignedVehicleReg}
                onChange={(e) => setAssignedVehicleReg(e.target.value)}
                placeholder="TN 57 AC 7824"
              />
            </div>
          )}

          <div className="mt-field">
            <label className="mt-label">Operational Notes</label>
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
