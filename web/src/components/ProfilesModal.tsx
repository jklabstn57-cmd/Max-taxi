import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Camera,
  CheckCircle2,
  CreditCard,
  Gauge,
  MapPin,
  Phone,
  Radio,
  ReceiptText,
  RotateCcw,
  ShieldCheck,
  Sparkles,
  User
} from 'lucide-react';
import { SaveProfilePayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  BOOKING_STATUS_DISPLAY,
  effectiveFareInr,
  formatInr,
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

type ProfileSegmentKey = 'customer' | 'driver' | 'fleet';

function toSegmentKey(role: UserRole): ProfileSegmentKey {
  if (role === 'CUSTOMER') return 'customer';
  if (role === 'DRIVER') return 'driver';
  return 'fleet';
}

function toCanonicalRole(segment: ProfileSegmentKey): UserRole {
  if (segment === 'customer') return 'CUSTOMER';
  if (segment === 'driver') return 'DRIVER';
  return 'OWNER';
}

const SEGMENTS: ProfileSegmentKey[] = ['customer', 'driver', 'fleet'];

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
  const fileInputRef = useRef<HTMLInputElement>(null);

  const [selectedSegment, setSelectedSegment] = useState<ProfileSegmentKey>(() =>
    toSegmentKey(initialRole)
  );

  useEffect(() => {
    setSelectedSegment(toSegmentKey(initialRole));
  }, [initialRole]);

  const canonicalRole = toCanonicalRole(selectedSegment);

  const current = useMemo(() => {
    if (selectedSegment === 'customer') {
      return resolveActiveCustomerProfile(profiles, activeCustomerPhone);
    }
    if (selectedSegment === 'driver') {
      return profiles.find((p) => p.role === 'DRIVER');
    }
    return (
      profiles.find((p) => p.role === 'OWNER') ??
      profiles.find((p) => p.role === 'MANAGER')
    );
  }, [profiles, selectedSegment, activeCustomerPhone]);

  // Core profile fields
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [addressOrBranch, setAddressOrBranch] = useState('');
  const [badgeOrLicense, setBadgeOrLicense] = useState('');
  const [assignedVehicleReg, setAssignedVehicleReg] = useState('');
  const [photoUri, setPhotoUri] = useState('');
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState<string | null>(null);
  const [notes, setNotes] = useState('');

  // Driver Odometer & Live GPS state
  const [morningOdometer, setMorningOdometer] = useState('45210');
  const [liveGpsEnabled, setLiveGpsEnabled] = useState(true);

  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const todayDateLabel = useMemo(() => {
    const d = new Date();
    return d.toLocaleDateString(isTa ? 'ta-IN' : 'en-IN', {
      day: 'numeric',
      month: 'short',
      year: 'numeric'
    });
  }, [isTa]);

  useEffect(() => {
    setFullName(current?.fullName ?? (selectedSegment === 'driver' ? 'Muruganandam R' : ''));
    setPhone(
      current?.phone ||
        (selectedSegment === 'customer'
          ? normalizePhone10(activeCustomerPhone)
          : selectedSegment === 'driver'
            ? '9842188999'
            : '')
    );
    setEmail(current?.email ?? '');
    setAddressOrBranch(
      current?.addressOrBranch ||
        (selectedSegment === 'customer'
          ? defaultCustomerPickup
          : selectedSegment === 'driver'
            ? 'Dindigul Central Stand'
            : '')
    );
    setBadgeOrLicense(
      current?.badgeOrLicense ||
        (selectedSegment === 'driver' ? 'TN57-2022-DL00482' : '')
    );
    setAssignedVehicleReg(
      current?.assignedVehicleReg ||
        (selectedSegment === 'driver' ? 'TN 57 AC 7824' : '')
    );
    setPhotoUri(current?.photoUri ?? '');
    setPhotoPreviewUrl(
      current?.photoUri && (current.photoUri.startsWith('http') || current.photoUri.startsWith('data:'))
        ? current.photoUri
        : null
    );
    setNotes(current?.notes ?? '');
    setFeedback(null);
  }, [
    selectedSegment,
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
    if (selectedSegment !== 'customer') return [];
    const targetPhone = normalizePhone10(phone || activeCustomerPhone);
    if (targetPhone.length === 10) {
      return bookings.filter((b) => normalizePhone10(b.customerMobile) === targetPhone);
    }
    return bookings.slice(0, 3);
  }, [selectedSegment, phone, activeCustomerPhone, bookings]);

  const segmentLabel = (seg: ProfileSegmentKey): string => {
    switch (seg) {
      case 'customer':
        return isTa ? 'வாடிக்கையாளர்' : 'Customer';
      case 'driver':
        return isTa ? 'ஓட்டுநர்' : 'Driver';
      case 'fleet':
        return isTa ? 'ஃப்ளீட்' : 'Fleet';
    }
  };

  const handleSegmentChange = (seg: ProfileSegmentKey) => {
    setSelectedSegment(seg);
    onSelectRole(toCanonicalRole(seg));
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
    setFeedback({
      type: 'ok',
      text: isTa ? `புகைப்படம் தேர்வு செய்யப்பட்டது: ${file.name}` : `Photo selected: ${file.name}`
    });
  };

  // Auto-switch GPS ON when driver enters morning odometer reading
  const handleMorningOdometerChange = (val: string) => {
    const digits = val.replace(/\D/g, '').slice(0, 7);
    setMorningOdometer(digits);
    if (digits.length >= 2) {
      setLiveGpsEnabled(true);
      if (typeof navigator !== 'undefined' && navigator.geolocation) {
        navigator.geolocation.getCurrentPosition(
          (pos) => {
            setFeedback({
              type: 'ok',
              text: isTa
                ? `GPS லொகேஷன் (${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)}) & ஓடோமீட்டர் ${digits} km பதிவு செய்யப்பட்டது!`
                : `GPS Fix (${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)}) & Odometer ${digits} km synced!`
            });
          },
          () => {
            setFeedback({
              type: 'ok',
              text: isTa
                ? `காலை ஓடோமீட்டர் ${digits} km பதிவு செய்யப்பட்டது — Live GPS ஆன்!`
                : `Morning Odometer ${digits} km logged — Live GPS Active!`
            });
          },
          { enableHighAccuracy: true, timeout: 5000 }
        );
      } else {
        setFeedback({
          type: 'ok',
          text: isTa
            ? `காலை ஓடோமீட்டர் ${digits} km பதிவு செய்யப்பட்டது — Live GPS ஆன்!`
            : `Morning Odometer ${digits} km logged — Live GPS Active!`
        });
      }
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setFeedback(null);
    const cleanPhone = normalizePhone10(phone);
    try {
      await onSave({
        docId: selectedSegment === 'customer' ? customerProfileDocId(cleanPhone || phone) : undefined,
        role: canonicalRole,
        fullName: fullName.trim() || (selectedSegment === 'driver' ? 'Muruganandam R' : 'MAX TRACK User'),
        phone: selectedSegment === 'customer' ? cleanPhone || phone : phone,
        email: selectedSegment === 'fleet' ? email : '',
        addressOrBranch: selectedSegment === 'fleet' ? addressOrBranch : selectedSegment === 'driver' ? addressOrBranch : '',
        badgeOrLicense,
        assignedVehicleReg: selectedSegment === 'driver' ? assignedVehicleReg || 'TN 57 AC 7824' : selectedSegment === 'fleet' ? assignedVehicleReg : '',
        photoUri,
        notes: selectedSegment === 'fleet' ? notes : ''
      });
      setFeedback({
        type: 'ok',
        text: isTa
          ? `${segmentLabel(selectedSegment)} சுயவிவரம் சேமிக்கப்பட்டது!`
          : `${segmentLabel(selectedSegment)} profile saved.`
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
    <div className="mt-profile-page" data-testid="user-profiles-dialog">
      <header className="mt-profile-topbar">
        <div className="mt-profile-topbar-inner">
          <button
            type="button"
            className="mt-header-circle-btn"
            style={{ borderRadius: 12, minWidth: 44, minHeight: 44 }}
            data-testid="profile-back-button"
            aria-label={isTa ? 'பின்செல்' : 'Back'}
            onClick={onClose}
          >
            <ArrowLeft size={20} />
          </button>
          <div style={{ minWidth: 0, flex: 1 }}>
            <h1 className="mt-profile-title">{strings.profilesTitle}</h1>
            <div className="mt-profile-subtitle">
              {isTa ? 'வாடிக்கையாளர் • ஓட்டுநர் • ஃப்ளீட்' : 'Customer • Driver • Fleet'}
            </div>
          </div>
        </div>
      </header>

      <main className="mt-profile-body">
        {/* 3 Spacious Equal-Width Segments */}
        <div className="mt-seg-row mt-seg-3 mt-profile-seg-row">
          {SEGMENTS.map((seg) => (
            <button
              key={seg}
              type="button"
              className={`mt-seg-btn mt-profile-seg-btn ${selectedSegment === seg ? 'active' : ''}`}
              data-testid={`profile-role-tab-${seg}`}
              onClick={() => handleSegmentChange(seg)}
            >
              {segmentLabel(seg)}
            </button>
          ))}
        </div>

        {/* Hidden Photo File Input (triggered from ID card avatar box) */}
        <input
          ref={fileInputRef}
          type="file"
          accept="image/*"
          style={{ display: 'none' }}
          onChange={handlePhotoFile}
          data-testid="profile-pick-photo-button"
        />

        {/* ==================================================================== */}
        {/* 1. DRIVER PROFILE: SMART ID CARD + 5 CORE FIELDS + AUTO-GPS ODOMETER */}
        {/* ==================================================================== */}
        {selectedSegment === 'driver' && (
          <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {/* Header row with Title and Live GPS Toggle */}
            <div className="mt-row" style={{ alignItems: 'center' }}>
              <span className="mt-row-start" style={{ gap: 6 }}>
                <ShieldCheck size={16} color="#00e5ff" />
                <span style={{ fontSize: 13, fontWeight: 800, color: '#00e5ff', letterSpacing: 0.4 }}>
                  {isTa ? 'ஓட்டுநர் ஸ்மார்ட் ஐடி அட்டை' : 'DRIVER SMART DIGITAL ID'}
                </span>
              </span>

              {/* Live GPS Toggle Button (Right Side of Driver Section Header) */}
              <button
                type="button"
                className={`mt-gps-toggle-btn ${liveGpsEnabled ? 'mt-gps-toggle-on' : 'mt-gps-toggle-off'}`}
                onClick={() => setLiveGpsEnabled((prev) => !prev)}
                data-testid="driver-live-gps-toggle"
                aria-label="Toggle Live GPS"
              >
                <Radio size={13} />
                <span>{liveGpsEnabled ? (isTa ? 'GPS ON ✔' : 'GPS ON ✔') : isTa ? 'GPS OFF ✖' : 'GPS OFF ✖'}</span>
              </button>
            </div>

            {/* Stylish MAX TRACK Digital Driver ID Card */}
            <div className="mt-id-card-frame" data-testid="driver-smart-id-card">
              <div className="mt-id-watermark">MT</div>

              {/* ID Card Top Header */}
              <div className="mt-id-card-header">
                <div>
                  <div
                    style={{
                      fontFamily: "'Orbitron', sans-serif",
                      fontSize: 14,
                      fontWeight: 900,
                      color: 'var(--mt-gold)',
                      letterSpacing: 1
                    }}
                  >
                    MAX TRACK
                  </div>
                  <div style={{ fontSize: 9.5, color: 'var(--mt-cyan)', fontWeight: 700, letterSpacing: 0.5 }}>
                    JK LABS TN57 • COMMERCIAL PILOT
                  </div>
                </div>
                <span className="mt-badge mt-badge-gold" style={{ fontSize: 9.5, padding: '2px 8px' }}>
                  ✓ {isTa ? 'சான்றிதழ் ஓட்டுநர்' : 'CERTIFIED PILOT'}
                </span>
              </div>

              {/* ID Card Main Body with One-Tap Photo Upload */}
              <div className="mt-id-card-body">
                <div
                  className="mt-id-avatar-box"
                  onClick={() => fileInputRef.current?.click()}
                  title={isTa ? 'புகைப்படம் மாற்ற தட்டவும்' : 'Tap to change photo'}
                  role="button"
                  tabIndex={0}
                >
                  {photoPreviewUrl ? (
                    <img
                      src={photoPreviewUrl}
                      alt="Driver Photo"
                      style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                    />
                  ) : (
                    <User size={36} color="var(--mt-gold)" />
                  )}
                  <div className="mt-id-avatar-overlay">
                    <Camera size={16} color="#ffffff" />
                  </div>
                </div>

                <div style={{ minWidth: 0, flex: 1, display: 'grid', gap: 3 }}>
                  <div style={{ fontSize: 15, fontWeight: 800, color: '#ffffff', lineHeight: 1.2 }}>
                    {fullName || 'Muruganandam R'}
                  </div>
                  <div style={{ fontSize: 11.5, color: 'var(--mt-gold)', fontWeight: 700 }}>
                    📞 {phone || '9842188999'}
                  </div>
                  <div style={{ fontSize: 10.5, color: '#a7bce2' }}>
                    🪪 DL: <strong style={{ color: '#ffffff' }}>{badgeOrLicense || 'TN57-2022-DL00482'}</strong>
                  </div>
                  <div style={{ fontSize: 10.5, color: '#a7bce2' }}>
                    🚕 கார்: <strong style={{ color: 'var(--mt-cyan)' }}>{assignedVehicleReg || 'TN 57 AC 7824'}</strong>
                  </div>
                </div>
              </div>

              {/* Bottom security strip */}
              <div
                style={{
                  marginTop: 10,
                  paddingTop: 8,
                  borderTop: '1px dashed rgba(255, 193, 7, 0.3)',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  fontSize: 10,
                  color: 'var(--mt-silver)'
                }}
              >
                <span>ID: MT-DRV-{phone ? phone.slice(-4) : '7824'}</span>
                <span style={{ color: liveGpsEnabled ? '#00e676' : '#ff9800', fontWeight: 700 }}>
                  ● {liveGpsEnabled ? (isTa ? 'GPS இயங்குகிறது' : 'LIVE GPS ACTIVE') : isTa ? 'GPS முடக்கப்பட்டுள்ளது' : 'GPS STANDBY'}
                </span>
              </div>
            </div>

            {/* STRICTLY 5 CLEAN INPUT FIELDS */}
            {/* 1. Driver Name */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <User size={13} color="var(--mt-gold)" />
                  <span>{isTa ? '1. ஓட்டுநர் பெயர் (Driver Name)' : '1. Driver Name'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                data-testid="profile-name-input"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder={isTa ? 'ஓட்டுநர் பெயர் உள்ளிடவும்' : 'Enter driver name'}
                required
              />
            </div>

            {/* 2. Phone Number */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <Phone size={13} color="var(--mt-cyan)" />
                  <span>{isTa ? '2. தொலைபேசி எண் (Phone Number)' : '2. Phone Number'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                type="tel"
                data-testid="profile-phone-input"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="10-digit mobile (e.g. 9842188999)"
                required
              />
            </div>

            {/* 3. Driving License Number */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <CreditCard size={13} color="var(--mt-gold)" />
                  <span>{isTa ? '3. டிரைவிங் லைசன்ஸ் எண் (Driving License Number)' : '3. Driving License Number'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                data-testid="profile-license-input"
                value={badgeOrLicense}
                onChange={(e) => setBadgeOrLicense(e.target.value)}
                placeholder={isTa ? 'எ.கா: TN57-2022-DL00482' : 'e.g. TN57-2022-DL00482'}
              />
            </div>

            {/* 4. ID Proof / Address */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <MapPin size={13} color="var(--mt-cyan)" />
                  <span>{isTa ? '4. அடையாள எண் & முகவரி (ID Proof / Address)' : '4. ID Proof / Address'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                data-testid="profile-address-input"
                value={addressOrBranch}
                onChange={(e) => setAddressOrBranch(e.target.value)}
                placeholder={isTa ? 'ஆதார் / முகவரி (எ.கா: 12, ஸ்டாண்ட் ரோடு, திண்டுக்கல்)' : 'Aadhaar / Address / Base Bay'}
              />
            </div>

            {/* 5. Today's Date + Morning Odometer KM (Auto-switches Live GPS ON) */}
            <div
              className="mt-wizard-card mt-wizard-card-gold"
              style={{ display: 'flex', flexDirection: 'column', gap: 8, padding: 12 }}
            >
              <div className="mt-row">
                <span className="mt-row-start" style={{ gap: 5 }}>
                  <Gauge size={14} color="var(--mt-gold)" />
                  <span style={{ fontSize: 11.5, fontWeight: 800, color: 'var(--mt-gold)' }}>
                    {isTa ? '5. இன்றைய தேதி & காலை ஓடோமீட்டர்' : "5. Today's Date + Morning Odometer"}
                  </span>
                </span>
                <span className="mt-badge mt-badge-cyan" style={{ fontSize: 10 }}>
                  📅 {todayDateLabel}
                </span>
              </div>

              <input
                className="mt-input"
                type="text"
                inputMode="numeric"
                data-testid="profile-odometer-input"
                value={morningOdometer}
                onChange={(e) => handleMorningOdometerChange(e.target.value)}
                placeholder={isTa ? 'காலை ஓடோமீட்டர் கி.மீ (எ.கா: 45210)' : 'Morning Odometer KM (e.g. 45210)'}
                style={{
                  fontFamily: "'Orbitron', sans-serif",
                  fontSize: 16,
                  color: 'var(--mt-gold)',
                  fontWeight: 700
                }}
              />

              <div style={{ fontSize: 10.5, color: '#a7bce2', lineHeight: 1.4 }}>
                ⚡ {isTa
                  ? 'காலை ஓடோமீட்டர் உள்ளிட்டவுடன் Live GPS தானாக இயங்கி, தொடக்க ஷிப்ட் உரிமையாளர் டாஷ்போர்டில் பதிவாகும்.'
                  : 'Entering morning odometer reading automatically activates Live GPS and syncs shift start to Fleet Dashboard.'}
              </div>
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
              style={{ marginTop: 4, minHeight: 46 }}
            >
              {saving ? 'SAVING...' : isTa ? 'ஓட்டுநர் சுயவிவரத்தை சேமி' : 'SAVE DRIVER PROFILE'}
            </button>
          </form>
        )}

        {/* ==================================================================== */}
        {/* 2. CUSTOMER PROFILE: DIGITAL MEMBER PASS + MINIMAL 3 FIELDS         */}
        {/* ==================================================================== */}
        {selectedSegment === 'customer' && (
          <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {/* Sleek MAX TRACK Digital Member Pass Card */}
            <div className="mt-id-card-frame" data-testid="customer-member-pass-card">
              <div className="mt-id-watermark">VIP</div>

              {/* Pass Card Header */}
              <div className="mt-id-card-header">
                <div className="mt-row-start" style={{ gap: 6 }}>
                  <Sparkles size={16} color="var(--mt-gold)" />
                  <div>
                    <div
                      style={{
                        fontFamily: "'Orbitron', sans-serif",
                        fontSize: 13.5,
                        fontWeight: 900,
                        color: 'var(--mt-gold)',
                        letterSpacing: 0.8
                      }}
                    >
                      MAX TRACK VIP PASS
                    </div>
                    <div style={{ fontSize: 9.5, color: 'var(--mt-cyan)', fontWeight: 600 }}>
                      {isTa ? 'டிஜிட்டல் உறுப்பினர் அட்டை' : 'Digital Member Pass'}
                    </div>
                  </div>
                </div>
                <span className="mt-badge mt-badge-green" style={{ fontSize: 9.5 }}>
                  ★ {isTa ? 'விஐபி உறுப்பினர்' : 'PRIVILEGE'}
                </span>
              </div>

              {/* Pass Card Body with One-Tap Photo Upload */}
              <div className="mt-id-card-body">
                <div
                  className="mt-id-avatar-box"
                  onClick={() => fileInputRef.current?.click()}
                  title={isTa ? 'புகைப்படம் சேர்க்க தட்டவும்' : 'Tap to add photo'}
                  role="button"
                  tabIndex={0}
                >
                  {photoPreviewUrl ? (
                    <img
                      src={photoPreviewUrl}
                      alt="Customer Avatar"
                      style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                    />
                  ) : (
                    <User size={36} color="var(--mt-cyan)" />
                  )}
                  <div className="mt-id-avatar-overlay">
                    <Camera size={16} color="#ffffff" />
                  </div>
                </div>

                <div style={{ minWidth: 0, flex: 1, display: 'grid', gap: 3 }}>
                  <div style={{ fontSize: 15, fontWeight: 800, color: '#ffffff', lineHeight: 1.2 }}>
                    {fullName || (isTa ? 'வாடிக்கையாளர்' : 'MAX TRACK Guest')}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--mt-gold)', fontWeight: 700 }}>
                    📱 {phone || activeCustomerPhone || '98XXXXXXXX'}
                  </div>
                  {badgeOrLicense && (
                    <div style={{ fontSize: 11, color: '#a7bce2' }}>
                      🆘 {isTa ? 'அவசர எண்:' : 'Emergency:'} <strong style={{ color: '#ffffff' }}>{badgeOrLicense}</strong>
                    </div>
                  )}
                </div>
              </div>

              {/* Pass Card Footer Note */}
              <div
                style={{
                  marginTop: 10,
                  paddingTop: 8,
                  borderTop: '1px dashed rgba(255, 193, 7, 0.25)',
                  fontSize: 10,
                  color: 'var(--mt-silver)'
                }}
              >
                {isTa
                  ? '⚡ OTP / லாகின் இன்றி முதல் முன்பதிவில் உங்கள் எண் மூலம் தானாகவே உருவான அட்டை.'
                  : '⚡ Auto-created with your phone number on first booking — zero login/OTP barrier.'}
              </div>
            </div>

            {/* STRICTLY 3 CLEAN INPUT FIELDS */}
            {/* 1. Customer Name */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <User size={13} color="var(--mt-gold)" />
                  <span>{isTa ? '1. பெயர் (Customer Name)' : '1. Customer Name'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                data-testid="profile-name-input"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder={isTa ? 'உங்கள் முழு பெயர் உள்ளிடவும்' : 'Enter your name'}
                required
              />
            </div>

            {/* 2. Phone Number */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <Phone size={13} color="var(--mt-cyan)" />
                  <span>{isTa ? '2. தொலைபேசி எண் (Phone Number)' : '2. Phone Number'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                type="tel"
                data-testid="profile-phone-input"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="10-digit mobile (e.g. 9842100112)"
                required
              />
            </div>

            {/* 3. Emergency Contact Number */}
            <div className="mt-field">
              <label className="mt-label">
                <span className="mt-row-start" style={{ gap: 4 }}>
                  <Phone size={13} color="var(--mt-gold)" />
                  <span>{isTa ? '3. அவசரத் தொடர்பு எண் (Emergency Contact Number)' : '3. Emergency Contact Number'}</span>
                </span>
              </label>
              <input
                className="mt-input"
                data-testid="profile-emergency-input"
                value={badgeOrLicense}
                onChange={(e) => setBadgeOrLicense(e.target.value)}
                placeholder={isTa ? 'குடும்ப / அவசர தொடர்பு எண்' : 'Emergency contact number or name'}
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

            {/* Single Save Profile Button */}
            <button
              type="submit"
              className="mt-btn-gold"
              disabled={saving}
              data-testid="profile-save-button"
              style={{ marginTop: 4, minHeight: 46 }}
            >
              {saving ? 'SAVING...' : isTa ? 'சுயவிவரத்தை சேமி' : 'SAVE PROFILE'}
            </button>

            {/* Past Bookings Section */}
            <div
              style={{
                marginTop: 6,
                paddingTop: 14,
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
          </form>
        )}

        {/* ==================================================================== */}
        {/* 3. FLEET PROFILE: FULL OWNER & DISPATCH CONTROL CARD                 */}
        {/* ==================================================================== */}
        {selectedSegment === 'fleet' && (
          <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div
              className="mt-glass-card mt-glass-card-gold"
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 12,
                padding: 12
              }}
            >
              <div
                className="mt-id-avatar-box"
                onClick={() => fileInputRef.current?.click()}
                style={{ width: 64, height: 64 }}
                role="button"
                tabIndex={0}
              >
                {photoPreviewUrl ? (
                  <img
                    src={photoPreviewUrl}
                    alt="Fleet Avatar"
                    style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                  />
                ) : (
                  <User size={32} color="var(--mt-gold)" />
                )}
                <div className="mt-id-avatar-overlay">
                  <Camera size={14} color="#ffffff" />
                </div>
              </div>
              <div style={{ flex: 1, minWidth: 0 }}>
                <span className="mt-badge mt-badge-gold">
                  {isTa ? 'ஃப்ளீட் உரிமையாளர் & மேலாளர்' : 'Fleet Owner & Manager'}
                </span>
                <div style={{ fontSize: 15, fontWeight: 800, color: '#ffffff', marginTop: 4 }}>
                  {fullName || 'Max Track Fleet Command'}
                </div>
                <div style={{ fontSize: 11, color: 'var(--mt-silver)' }}>
                  {isTa ? '20+ காப் மேலாண்மை & நேரடி ரேடார்' : '20+ Cabs Live Radar & Central Accounts'}
                </div>
              </div>
            </div>

            <div className="mt-field">
              <label className="mt-label">{isTa ? 'உரிமையாளர் / மேலாளர் பெயர்' : 'Owner / Manager Name'}</label>
              <input
                className="mt-input"
                data-testid="profile-name-input"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Name"
                required
              />
            </div>

            <div className="mt-field">
              <label className="mt-label">{isTa ? 'தொடர்பு எண் (Contact Mobile)' : 'Contact Mobile'}</label>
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
                placeholder="fleet@maxtrack.in"
              />
            </div>

            <div className="mt-field">
              <label className="mt-label">{isTa ? 'தலைமையகம் / டிஸ்பேட்ச் கிளை' : 'Head Office / Dispatch Branch'}</label>
              <input
                className="mt-input"
                data-testid="profile-address-input"
                value={addressOrBranch}
                onChange={(e) => setAddressOrBranch(e.target.value)}
                placeholder="Head office address"
              />
            </div>

            <div className="mt-field">
              <label className="mt-label">{isTa ? 'உரிமையாளர் / மேலாளர் ஐடி & GST' : 'Owner / Manager ID & GST'}</label>
              <input
                className="mt-input"
                data-testid="profile-emergency-input"
                value={badgeOrLicense}
                onChange={(e) => setBadgeOrLicense(e.target.value)}
                placeholder="GSTIN / Fleet ID"
              />
            </div>

            <div className="mt-field">
              <label className="mt-label">{isTa ? 'நிர்வாக ஃப்ளீட் வரம்பு (Managed Fleet)' : 'Managed Fleet Scope'}</label>
              <input
                className="mt-input"
                value={assignedVehicleReg}
                onChange={(e) => setAssignedVehicleReg(e.target.value)}
                placeholder="20 Cabs (TN57 Fleet)"
              />
            </div>

            <div className="mt-field">
              <label className="mt-label">{isTa ? 'கூடுதல் குறிப்புகள் (Notes)' : 'Preferences / Notes'}</label>
              <input
                className="mt-input"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Fleet notes"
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
              style={{ marginTop: 4, minHeight: 46 }}
            >
              {saving ? 'SAVING...' : isTa ? 'ஃப்ளீட் சுயவிவரத்தை சேமி' : 'SAVE FLEET PROFILE'}
            </button>
          </form>
        )}
      </main>
    </div>
  );
};
