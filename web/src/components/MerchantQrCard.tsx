import React, { useMemo, useState } from 'react';
import { Check, Copy, ExternalLink, QrCode, Smartphone } from 'lucide-react';
import { formatInr } from '../types/maxtrack';
import {
  buildDeterministicQrMatrix,
  buildUpiPaymentUri,
  OwnerPaymentMasterConfig
} from '../utils/ownerPaymentMaster';

interface MerchantQrCardProps {
  config: OwnerPaymentMasterConfig;
  amountInr: number;
  bookingRef?: string;
  isTa: boolean;
  compact?: boolean;
  showPayButton?: boolean;
}

export const MerchantQrCard: React.FC<MerchantQrCardProps> = ({
  config,
  amountInr,
  bookingRef,
  isTa,
  compact = false,
  showPayButton = true
}) => {
  const [copied, setCopied] = useState(false);

  const upiUri = useMemo(
    () =>
      buildUpiPaymentUri({
        upiId: config.upiId,
        merchantName: config.merchantName,
        amountInr,
        bookingRef
      }),
    [config.upiId, config.merchantName, amountInr, bookingRef]
  );

  const qrMatrix = useMemo(() => buildDeterministicQrMatrix(upiUri), [upiUri]);
  const qrSize = compact ? 108 : 138;

  const handleCopyUpi = async () => {
    try {
      if (typeof navigator !== 'undefined' && navigator.clipboard) {
        await navigator.clipboard.writeText(config.upiId);
      }
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    }
  };

  return (
    <div
      style={{
        display: 'grid',
        gap: 9,
        padding: compact ? 10 : 12,
        borderRadius: 12,
        background: 'rgba(3, 11, 38, 0.85)',
        border: '1px solid rgba(255, 193, 7, 0.45)'
      }}
      data-testid="merchant-qr-card"
    >
      <div
        style={{
          display: 'flex',
          gap: 12,
          alignItems: 'center',
          flexWrap: 'wrap'
        }}
      >
        {/* Crisp White QR Frame (Uploaded Company Image OR Deterministic UPI QR Matrix) */}
        <div
          style={{
            width: qrSize + 14,
            height: qrSize + 14,
            padding: 7,
            borderRadius: 12,
            background: '#ffffff',
            border: '2px solid #ffc107',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            flexShrink: 0,
            boxShadow: '0 6px 18px rgba(0, 0, 0, 0.42)'
          }}
        >
          {config.qrImageDataUrl ? (
            <img
              src={config.qrImageDataUrl}
              alt={`${config.merchantName} Merchant QR Code`}
              style={{
                width: qrSize,
                height: qrSize,
                objectFit: 'contain',
                borderRadius: 6
              }}
              data-testid="company-uploaded-qr-image"
            />
          ) : (
            <svg
              width={qrSize}
              height={qrSize}
              viewBox="0 0 21 21"
              shapeRendering="crispEdges"
              role="img"
              aria-label={`UPI QR for ${config.upiId}`}
              data-testid="generated-upi-qr-svg"
            >
              <rect width="21" height="21" fill="#ffffff" />
              {qrMatrix.map((row, r) =>
                row.map((cell, c) =>
                  cell ? (
                    <rect
                      key={`${r}-${c}`}
                      x={c}
                      y={r}
                      width={1}
                      height={1}
                      fill="#030b26"
                    />
                  ) : null
                )
              )}
            </svg>
          )}
        </div>

        {/* Merchant Details + UPI ID Copy + Amount */}
        <div style={{ flex: 1, minWidth: 160, display: 'grid', gap: 4 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 5 }}>
            <QrCode size={13} color="#ffc107" />
            <span style={{ fontSize: 10.5, fontWeight: 800, color: '#ffc107', letterSpacing: 0.4 }}>
              {config.qrImageDataUrl
                ? isTa
                  ? 'நிறுவன QR குறியீடு'
                  : 'COMPANY MERCHANT QR'
                : isTa
                  ? 'உடனடி UPI QR குறியீடு'
                  : 'OFFICIAL UPI QR'}
            </span>
          </div>

          <div style={{ fontSize: 13, fontWeight: 800, color: '#ffffff' }}>
            {config.merchantName}
          </div>

          <div
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: 6,
              padding: '4px 8px',
              borderRadius: 8,
              background: 'rgba(0, 229, 255, 0.08)',
              border: '1px solid rgba(0, 229, 255, 0.3)',
              fontSize: 11,
              color: '#00e5ff',
              fontWeight: 700,
              maxWidth: '100%',
              overflow: 'hidden'
            }}
          >
            <span
              style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}
              data-testid="merchant-upi-id-text"
            >
              {config.upiId}
            </span>
            <button
              type="button"
              onClick={() => void handleCopyUpi()}
              aria-label={isTa ? 'UPI ID நகலெடு' : 'Copy UPI ID'}
              style={{
                background: 'none',
                border: 'none',
                color: copied ? '#00e676' : '#ffc107',
                cursor: 'pointer',
                display: 'inline-flex',
                alignItems: 'center',
                padding: 2,
                flexShrink: 0
              }}
            >
              {copied ? <Check size={13} /> : <Copy size={13} />}
            </button>
          </div>

          <div style={{ fontSize: 11, color: '#a7bce2', marginTop: 2 }}>
            {isTa ? 'செலுத்த வேண்டிய முன்பணம்: ' : 'Advance Payable: '}
            <strong style={{ color: '#ffc107', fontSize: 13.5 }}>
              {formatInr(amountInr)}
            </strong>
          </div>
        </div>
      </div>

      {showPayButton && (
        <a
          href={upiUri}
          className="mt-btn-outline"
          style={{
            width: '100%',
            minHeight: 42,
            borderColor: '#00e5ff',
            color: '#00e5ff',
            background: 'rgba(0, 229, 255, 0.1)',
            textDecoration: 'none',
            fontWeight: 800,
            fontSize: 12
          }}
          data-testid="pay-via-upi-link"
        >
          <Smartphone size={14} />
          <span>
            {isTa
              ? `UPI ஆப் மூலம் செலுத்தவும் (${formatInr(amountInr)})`
              : `Pay ${formatInr(amountInr)} via UPI App`}
          </span>
          <ExternalLink size={13} />
        </a>
      )}
    </div>
  );
};
