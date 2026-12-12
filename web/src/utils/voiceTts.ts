/**
 * Browser Text-to-Speech helper for MAX TRACK Live Travel & Fleet Consultant.
 * Strictly mirrors detected language:
 *   - Tamil / Tanglish -> 'ta-IN'
 *   - English          -> 'en-IN'
 */

export type ConsultantTtsLocale = 'ta-IN' | 'en-IN';

export function isWebTtsSupported(): boolean {
  return (
    typeof window !== 'undefined' &&
    typeof window.speechSynthesis !== 'undefined' &&
    typeof window.SpeechSynthesisUtterance !== 'undefined'
  );
}

export function stopConsultantSpeech(): void {
  if (!isWebTtsSupported()) return;
  try {
    window.speechSynthesis.cancel();
  } catch {
    // ignore speech cancellation errors in headless/restricted browsers
  }
}

export function speakConsultantText(
  text: string,
  locale: ConsultantTtsLocale,
  callbacks?: { onStart?: () => void; onEnd?: () => void }
): boolean {
  const clean = text.trim();
  if (!clean || !isWebTtsSupported()) {
    callbacks?.onEnd?.();
    return false;
  }

  try {
    window.speechSynthesis.cancel();
    const utterance = new window.SpeechSynthesisUtterance(clean);
    utterance.lang = locale;
    utterance.rate = locale === 'ta-IN' ? 0.94 : 0.98;
    utterance.pitch = 1.0;

    const voices = window.speechSynthesis.getVoices?.() ?? [];
    const exactVoice =
      voices.find((v) => v.lang.toLowerCase() === locale.toLowerCase()) ??
      voices.find((v) => v.lang.toLowerCase().startsWith(locale.slice(0, 2).toLowerCase()));
    if (exactVoice) {
      utterance.voice = exactVoice;
    }

    utterance.onstart = () => callbacks?.onStart?.();
    utterance.onend = () => callbacks?.onEnd?.();
    utterance.onerror = () => callbacks?.onEnd?.();

    window.speechSynthesis.speak(utterance);
    return true;
  } catch {
    callbacks?.onEnd?.();
    return false;
  }
}
