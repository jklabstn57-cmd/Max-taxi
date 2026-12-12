import { X } from 'lucide-react';
import { FleetVehicle } from '../types/maxtrack';

interface DriverDutyModalProps {
  open: boolean;
  vehicles: FleetVehicle[];
  selectedVehicleId: string;
  onSelectVehicle: (vehicleId: string) => void;
  onToggleDuty: (vehicle: FleetVehicle) => Promise<void>;
  onClose: () => void;
}

export function DriverDutyModal({
  open,
  vehicles,
  selectedVehicleId,
  onSelectVehicle,
  onToggleDuty,
  onClose
}: DriverDutyModalProps) {
  if (!open) return null;

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="driver-duty-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 4 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              DRIVER DUTY MANAGER
            </div>
            <div className="mt-muted" style={{ fontSize: 12 }}>
              Toggle driver ON/OFF duty in real time
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            onClick={onClose}
            aria-label="Close driver duty manager"
          >
            <X size={18} />
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginTop: 12 }}>
          {vehicles.map((v) => {
            const isSelected = v.id === selectedVehicleId;
            return (
              <div
                key={v.id}
                onClick={() => onSelectVehicle(v.id)}
                style={{
                  borderRadius: 14,
                  border: `1px solid ${isSelected ? 'var(--mt-gold)' : 'rgba(0, 229, 255, 0.25)'}`,
                  background: isSelected ? 'rgba(255, 193, 7, 0.14)' : 'rgba(3, 11, 38, 0.72)',
                  padding: '10px 12px',
                  cursor: 'pointer'
                }}
                data-testid={`duty-row-${v.id}`}
              >
                <div className="mt-row">
                  <div style={{ minWidth: 0 }}>
                    <div style={{ fontWeight: 800, fontSize: 13.5, color: '#ffffff' }}>
                      {v.regNumber}
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--mt-silver)' }}>
                      {v.driverName} • {v.currentLocationName}
                    </div>
                  </div>
                  <label
                    className="mt-switch"
                    onClick={(e) => e.stopPropagation()}
                    aria-label={`Toggle duty for ${v.regNumber}`}
                  >
                    <input
                      type="checkbox"
                      checked={v.onDuty}
                      onChange={() => onToggleDuty(v)}
                      data-testid={`duty-toggle-${v.id}`}
                    />
                    <span className="mt-switch-slider" />
                  </label>
                </div>
              </div>
            );
          })}
        </div>

        <button
          type="button"
          className="mt-btn-gold"
          style={{ marginTop: 14 }}
          onClick={onClose}
          data-testid="driver-duty-close-button"
        >
          CLOSE
        </button>
      </div>
    </div>
  );
}
