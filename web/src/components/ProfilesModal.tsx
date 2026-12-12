import React, { useEffect, useMemo, useState } from 'react';
import { Camera, CheckCircle2, ReceiptText, RotateCcw, User, X } from 'lucide-react';
import { SaveProfilePayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  BOOKING_STATUS_DISPLAY,
  effectiveFareInr,
  formatInr,
  USER_ROLE_DISPLAY,
  UserProfileRecord,
  UserRole
} from '../types/maxtrack';
import {
  customerProfileDocId,
  normalizePhone10,
  resolveActiveCustomerProfile
} from '../utils/customerProfileStore';

interface ProfilesModalProps {
  profiles: UserProfileRecord[];
  initialRole: UserRole;
  strings: AppStrings;
  bookings?: Booking[];
  activeCustomerPhone?: string;
  defaultCustomerPickup?: string;
  onSelectRole: (role: UserRole) => void;
  onSave: (payload: SaveProfilePayload) => Promise<void>;
  onOpenInvoice?: (booking: Booking) => void;
  onRebook?: (booking: Booking) => void;
  onClose: () => void;
}

const ROLES: UserRole[] = ['CUSTOMER', 'DRIVER', 'MANAGER', 'OWNER'];

export const ProfilesModal: React.FC<ProfilesModalProps> = ({
  profiles,
  initialRole,
  strings,
  bookings = [],
  activeCustomerPhone = '',
  defaultCustomerPickup = '',
  onSelectRole,
  onSave,
  onOpenInvoice,
  onRebook,
  onClose
}) => {
  const isTa = strings.language === 'ta';
  const [selectedRole, setSelectedRole] = useState<UserRole>(initialRole);

  useEffect(() => {
    setSelectedRole(initialRole);
  }, [initialRole]);

  const current = useMemo(() => {
    if (selectedRole === 'CUSTOMER') {
      return resolveActiveCustomerProfile(profiles, activeCustomerPhone);
    }
    return profiles.find((p) => p.role === selectedRole);
  }, [profiles, selectedRole, activeCustomerPhone]);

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
    setPhone(
      current?.phone ||
        (selectedRole === 'CUSTOMER' ? normalizePhone10(activeCustomerPhone) : '')
    );
    setEmail(current?.email ?? '');
    setAddressOrBranch(
      current?.addressOrBranch ||
        (selectedRole === 'CUSTOMER' ? defaultCustomerPickup : '')
    );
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
    activeCustomerPhone,
    defaultCustomerPickup,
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

  const matchedCustomerBookings = useMemo(() => {
    if (selectedRole !== 'CUSTOMER') return [];
    const targetPhone = normalizePhone10(phone || activeCustomerPhone);
    if (targetPhone.length === 10) {
      return bookings.filter((b) => normalizePhone10(b.customerMobile) === targetPhone);
    }
    return bookings.slice(0, 3);
  }, [selectedRole, phone, activeCustomerPhone, bookings]);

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
      ? isTa
        ? 'தொலைபேசி எண் (Phone Number)'
        : 'Phone Number (10-digit mobile)'
      : isTa
        ? 'தொடர்பு எண் (Contact Mobile)'
        : 'Contact Mobile';

  const addressLabel =
    selectedRole === 'CUSTOMER'
      ? isTa
        ? 'சேமிக்கப்பட்ட பிக்-அப் முகவரி (வீடு / அலுவலகம்)'
        : 'Saved Pickup Address (Home / Work)'
      : selectedRole === 'DRIVER'
        ? 'Primary Stand / Bay'
        : selectedRole === 'MANAGER'
          ? 'Dispatch Branch'
          : 'Head Office Address';

  const badgeLabel =
    selectedRole === 'CUSTOMER'
      ? isTa
        ? 'அவசர தொடர்பு எண் (Emergency Contact)'
        : 'Emergency Contact (Name / Mobile)'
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
    const cleanPhone = normalizePhone10(phone);
    try {
      await onSave({
        docId: selectedRole === 'CUSTOMER' ? customerProfileDocId(cleanPhone || phone) : undefined,
        role: selectedRole,
        fullName,
        phone: selectedRole === 'CUSTOMER' ? (cleanPhone || phone) : phone,
        email,
        addressOrBranch,
        badgeOrLicense,
        assignedVehicleReg: selectedRole === 'CUSTOMER' ? '' : assignedVehicleReg,
        photoUri,
        notes
      });
      setFeedback({
        type: 'ok',
        text: isTa
          ? `${roleLabel(selectedRole)} சுயவிவரம் சேமிக்கப்பட்டது!`
          : `${roleLabel(selectedRole)} profile saved to Firestore.`
      });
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
              {isTa
                ? 'வாடிக்கையாளர் • ஓட்டுநர் • மேலாளர் • உரிமையாளர்'
                : 'Customer • Driver • Manager • Owner'}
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
                {isTa
                  ? 'OTP / லாகின் இன்றி முதல் முன்பதிவில் உங்கள் எண் மூலம் தானாகவே சுயவிவரம் உருவாகும்.'
                  : 'Auto-created from your first booking by phone number — no OTP or login required.'}
              </div>
            )}
          </div>

          <div className="mt-field">
            <label className="mt-label">{isTa ? 'பெயர் (Name)' : 'Name'}</label>
            <input
              className="mt-input"
              data-testid="profile-name-input"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder={isTa ? 'முழு பெயர் உள்ளிடவும்' : 'Enter full name'}
              required
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">{phoneLabel}</label>
            <input
              className="mt-input"
              type="tel"
              data-testid="profile-phone-input"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="10-digit mobile"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">{isTa ? 'மின்னஞ்சல் (Email)' : 'Email'}</label>
            <input
              className="mt-input"
              type="email"
              data-testid="profile-email-input"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@maxtrack.in"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">{addressLabel}</label>
            <input
              className="mt-input"
              data-testid="profile-address-input"
              value={addressOrBranch}
              onChange={(e) => setAddressOrBranch(e.target.value)}
              placeholder={isTa ? 'எ.கா: வீடு - ஆர்.எம். காலனி, திண்டுக்கல்' : 'Home / Work pickup address'}
            />
          </div>

          <div className="mt-field">
            <label className="mt-label">{badgeLabel}</label>
            <input
              className="mt-input"
              data-testid="profile-emergency-input"
              value={badgeOrLicense}
              onChange={(e) => setBadgeOrLicense(e.target.value)}
              placeholder={
                selectedRole === 'CUSTOMER'
                  ? isTa
                    ? 'குடும்ப / அவசர தொடர்பு எண்'
                    : 'Emergency contact number or name'
                  : 'TN57 Badge / Role ID'
              }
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
            <label className="mt-label">
              {isTa ? 'கூடுதல் குறிப்புகள் (Notes)' : 'Preferences / Notes'}
            </label>
            <input
              className="mt-input"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder={isTa ? 'பயண விருப்பங்கள் அல்லது குறிப்புகள்' : 'Ride preferences or notes'}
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

        {selectedRole === 'CUSTOMER' && (
          <div
            style={{
              marginTop: 16,
              paddingTop: 12,
              borderTop: '1px solid rgba(0, 229, 255, 0.25)'
            }}
            data-testid="profile-past-bookings"
          >
            <div className="mt-row" style={{ marginBottom: 8 }}>
              <span className="mt-section-label" style={{ marginBottom: 0, fontSize: 11 }}>
                {isTa ? 'கடந்த பயணங்கள் (Past Bookings)' : 'PAST BOOKINGS'}
              </span>
              <span className="mt-badge mt-badge-cyan">{matchedCustomerBookings.length}</span>
            </div>

            {matchedCustomerBookings.length === 0 ? (
              <div className="mt-muted" style={{ fontSize: 11.5 }}>
                {isTa
                  ? 'இந்த எண்ணில் இன்னும் முன்பதிவுகள் இல்லை.'
                  : 'No past bookings linked to this phone number yet.'}
              </div>
            ) : (
              <div style={{ display: 'grid', gap: 7 }}>
                {matchedCustomerBookings.slice(0, 6).map((b) => (
                  <div
                    key={b.id}
                    style={{
                      padding: '8px 10px',
                      borderRadius: 10,
                      background: 'rgba(3, 11, 38, 0.78)',
                      border: '1px solid rgba(0, 229, 255, 0.25)',
                      display: 'grid',
                      gap: 4
                    }}
                    data-testid={`profile-booking-${b.bookingRef}`}
                  >
                    <div className="mt-row">
                      <strong style={{ color: 'var(--mt-gold)', fontSize: 12 }}>{b.bookingRef}</strong>
                      <span style={{ fontSize: 10, color: 'var(--mt-cyan)', fontWeight: 700 }}>
                        {BOOKING_STATUS_DISPLAY[b.status]}
                      </span>
                    </div>
                    <div style={{ fontSize: 11.5, color: '#ffffff', fontWeight: 600 }}>
                      {b.pickupLocation} → {b.dropLocation}
                    </div>
                    <div className="mt-row" style={{ fontSize: 11, color: '#a7bce2' }}>
                      <span>
                        {b.journeyDate} • {formatInr(effectiveFareInr(b))}
                      </span>
                      <div className="mt-row-start" style={{ gap: 6 }}>
                        {onOpenInvoice && (
                          <button
                            type="button"
                            className="mt-pill-btn mt-pill-cyan"
                            style={{ minHeight: 28, padding: '2px 8px', fontSize: 10 }}
                            onClick={() => onOpenInvoice(b)}
                          >
                            <ReceiptText size={11} />
                            <span>{isTa ? 'ரசீது' : 'Invoice'}</span>
                          </button>
                        )}
                        {onRebook && (
                          <button
                            type="button"
                            className="mt-pill-btn mt-pill-gold"
                            style={{ minHeight: 28, padding: '2px 8px', fontSize: 10 }}
                            onClick={() => onRebook(b)}
                          >
                            <RotateCcw size={11} />
                            <span>{isTa ? 'மீண்டும் புக்' : 'Rebook'}</span>
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
};

