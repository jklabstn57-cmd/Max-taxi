import { useCallback, useEffect, useRef, useState } from 'react';

export interface BrowserGpsFix {
  latitude: number;
  longitude: number;
  speedKmh: number;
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
          const rawSpeed = pos.coords.speed;
          const speedKmh =
            typeof rawSpeed === 'number' && Number.isFinite(rawSpeed) && rawSpeed > 0
              ? Math.round(rawSpeed * 3.6)
              : 0;
          const nextFix: BrowserGpsFix = {
            latitude: pos.coords.latitude,
            longitude: pos.coords.longitude,
            speedKmh,
            accuracyMeters: Math.round(pos.coords.accuracy || 0),
            timestampMillis: pos.timestamp || Date.now()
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
          maximumAge: 4000,
          timeout: 15000
        }
      );
    },
    [supported]
  );

  useEffect(() => () => stopTracking(), [stopTracking]);

  return { supported, watching, fix, error, startTracking, stopTracking };
}
