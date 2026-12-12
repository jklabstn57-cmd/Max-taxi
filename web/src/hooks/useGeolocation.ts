import { useCallback, useEffect, useRef, useState } from 'react';
import { computeBearingDegrees, haversineDistanceKm } from '../utils/gpsTelemetryEngine';

export interface BrowserGpsFix {
  latitude: number;
  longitude: number;
  speedKmh: number;
  headingDegrees: number | null;
  accuracyMeters: number;
  timestampMillis: number;
}

export interface BrowserGeolocationState {
  supported: boolean;
  watching: boolean;
  fix: BrowserGpsFix | null;
  error: string | null;
  startTracking: (onFix: (fix: BrowserGpsFix) => void) => void;
  stopTracking: () => void;
}

export function useBrowserGeolocation(): BrowserGeolocationState {
  const supported = typeof navigator !== 'undefined' && 'geolocation' in navigator;
  const [watching, setWatching] = useState(false);
  const [fix, setFix] = useState<BrowserGpsFix | null>(null);
  const [error, setError] = useState<string | null>(null);
  const watchIdRef = useRef<number | null>(null);
  const prevFixRef = useRef<{ latitude: number; longitude: number; timestampMillis: number } | null>(
    null
  );

  const stopTracking = useCallback(() => {
    if (watchIdRef.current !== null && supported) {
      navigator.geolocation.clearWatch(watchIdRef.current);
      watchIdRef.current = null;
    }
    setWatching(false);
  }, [supported]);

  const startTracking = useCallback(
    (onFix: (nextFix: BrowserGpsFix) => void) => {
      if (!supported) {
        setError('Geolocation is not supported by this browser.');
        return;
      }
      setError(null);
      if (watchIdRef.current !== null) {
        navigator.geolocation.clearWatch(watchIdRef.current);
      }
      setWatching(true);
      watchIdRef.current = navigator.geolocation.watchPosition(
        (pos) => {
          const lat = pos.coords.latitude;
          const lng = pos.coords.longitude;
          const ts = pos.timestamp || Date.now();
          const prev = prevFixRef.current;

          const rawSpeed = pos.coords.speed;
          let speedKmh =
            typeof rawSpeed === 'number' && Number.isFinite(rawSpeed) && rawSpeed > 0
              ? Math.round(rawSpeed * 3.6)
              : 0;

          let headingDegrees: number | null =
            typeof pos.coords.heading === 'number' &&
            Number.isFinite(pos.coords.heading) &&
            pos.coords.heading >= 0
              ? Math.round(pos.coords.heading)
              : null;

          if (prev) {
            const distKm = haversineDistanceKm(prev.latitude, prev.longitude, lat, lng);
            const dtHours = (ts - prev.timestampMillis) / 3600000;
            if (speedKmh === 0 && dtHours > 0 && distKm >= 0.015) {
              const implied = Math.round(distKm / dtHours);
              if (implied <= 180) speedKmh = implied;
            }
            if (headingDegrees == null && distKm >= 0.005) {
              headingDegrees = computeBearingDegrees(prev.latitude, prev.longitude, lat, lng);
            }
          }

          prevFixRef.current = { latitude: lat, longitude: lng, timestampMillis: ts };

          const nextFix: BrowserGpsFix = {
            latitude: lat,
            longitude: lng,
            speedKmh,
            headingDegrees,
            accuracyMeters: Math.round(pos.coords.accuracy || 0),
            timestampMillis: ts
          };
          setFix(nextFix);
          setError(null);
          onFix(nextFix);
        },
        (geoErr) => {
          const msg =
            geoErr.code === 1
              ? 'Location permission denied. Allow location access in Chrome site settings.'
              : geoErr.code === 2
                ? 'GPS position unavailable. Move outdoors or enable Android Location Services.'
                : 'GPS fix timed out. Please retry.';
          setError(msg);
          setWatching(false);
        },
        {
          enableHighAccuracy: true,
          maximumAge: 3000,
          timeout: 15000
        }
      );
    },
    [supported]
  );

  useEffect(() => () => stopTracking(), [stopTracking]);

  return { supported, watching, fix, error, startTracking, stopTracking };
}
