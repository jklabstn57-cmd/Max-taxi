import React, { useEffect, useRef, useState } from 'react';
import {
  Car,
  CheckCircle2,
  Clock,
  Compass,
  Mic,
  MicOff,
  Send,
  Sparkles,
  Volume2,
  VolumeX,
  X
} from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import {
  ConsultantHistoryTurn,
  consultTravelAndFleet,
  FleetContextForAi,
  TravelConsultantReply
} from '../services/maxTrackAiService';
import { formatInr, isValidIndianMobile, normalizePhoneDigits } from '../types/maxtrack';
import { speakConsultantText, stopConsultantSpeech } from '../utils/voiceTts';

interface SpeechRecognitionAlternativeLike {
  transcript: string;
}
interface SpeechRecognitionResultLike {
  0: SpeechRecognitionAlternativeLike;
}
interface SpeechRecognitionEventLike {
  results: ArrayLike<SpeechRecognitionResultLike>;
}
interface SpeechRecognitionLike {
  lang: string;
  interimResults: boolean;
  maxAlternatives: number;
  onresult: ((ev: SpeechRecognitionEventLike) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start(): void;
  stop(): void;
}
interface SpeechWindow extends Window {
  SpeechRecognition?: new () => SpeechRecognitionLike;
  webkitSpeechRecognition?: new () => SpeechRecognitionLike;
}

interface TravelConsultantModalProps {
  strings: AppStrings;
  fleetContext: FleetContextForAi;
  initialReply?: TravelConsultantReply | null;
  voiceModeEnabled: boolean;
  onToggleVoiceMode: (enabled: boolean) => void;
  onAutoFillWizard: (reply: TravelConsultantReply, goToStep2?: boolean) => void;
  onConfirmAndDispatch: (
    reply: TravelConsultantReply,
    contact: { customerName: string; customerMobile: string }
  ) => Promise<string | null>;
  onClose: () => void;
}

const CONSULTANT_SAMPLE_PROMPTS: Array<{ label: string; query: string; testId: string }> = [
  {
    label: 'Sabarimala 2 Days • 7 Pax AC',
    query: 'Sabarimala 2 days for 7 people in AC',
    testId: 'consultant-sample-sabarimala-en'
  },
  {
    label: 'சபரிமலை 2 நாள் • 7 பேர் ஏசி',
    query: 'சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?',
    testId: 'consultant-sample-sabarimala-ta'
  },
  {
    label: 'Kodaikanal Family Trip (2 Days)',
    query: 'Kodaikanal family trip for 6 people 2 days in AC',
    testId: 'consultant-sample-kodai-en'
  },
  {
    label: 'பழனி 5 பேர் போய் வர',
    query: 'நாங்க 5 பேர் மாலை 5 மணிக்கு பழனி கோயிலுக்கு போய் வரணும், என்ன கார் இருக்கு?',
    testId: 'consultant-sample-palani-ta'
  }
];

export const TravelConsultantModal: React.FC<TravelConsultantModalProps> = ({
  strings,
  fleetContext,
  initialReply,
  voiceModeEnabled,
  onToggleVoiceMode,
  onAutoFillWizard,
  onConfirmAndDispatch,
  onClose
}) => {
  const isTaUi = strings.language === 'ta';
  const [replies, setReplies] = useState<TravelConsultantReply[]>(() =>
    initialReply ? [initialReply] : []
  );
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [listening, setListening] = useState(false);
  const [speakingReplyId, setSpeakingReplyId] = useState<string | null>(null);
  const [quickName, setQuickName] = useState('');
  const [quickMobile, setQuickMobile] = useState('');
  const [dispatchingId, setDispatchingId] = useState<string | null>(null);
  const [dispatchedRefByReply, setDispatchedRefByReply] = useState<Record<string, string>>({});
  const [dispatchError, setDispatchError] = useState<string | null>(null);
  const recognitionRef = useRef<SpeechRecognitionLike | null>(null);
  const scrollRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [replies, loading]);

  useEffect(() => {
    return () => {
      stopConsultantSpeech();
      try {
        recognitionRef.current?.stop();
      } catch {
        // ignore cleanup
      }
    };
  }, []);

  const triggerSpeak = (reply: TravelConsultantReply) => {
    if (speakingReplyId === reply.id) {
      stopConsultantSpeech();
      setSpeakingReplyId(null);
      return;
    }
    setSpeakingReplyId(reply.id);
    speakConsultantText(reply.spokenScript, reply.ttsLocale, {
      onStart: () => setSpeakingReplyId(reply.id),
      onEnd: () => setSpeakingReplyId((cur) => (cur === reply.id ? null : cur))
    });
  };

  const handleSend = async (overrideQuery?: string, fromVoice = false) => {
    const query = (overrideQuery ?? input).trim();
    if (!query || loading) return;
    setLoading(true);
    setDispatchError(null);
    if (!overrideQuery) setInput('');
    try {
      const history: ConsultantHistoryTurn[] = replies.flatMap((r) => [
        { role: 'user' as const, text: r.userQuery },
        { role: 'assistant' as const, text: `${r.conversationalGreeting} ${r.consultantAdvice}` }
      ]);
      const reply = await consultTravelAndFleet(query, strings.language, fleetContext, history);
      setReplies((prev) => [...prev, reply]);
      onAutoFillWizard(reply, false);
      if (voiceModeEnabled || fromVoice) {
        setSpeakingReplyId(reply.id);
        speakConsultantText(reply.spokenScript, reply.ttsLocale, {
          onStart: () => setSpeakingReplyId(reply.id),
          onEnd: () => setSpeakingReplyId((cur) => (cur === reply.id ? null : cur))
        });
      }
    } finally {
      setLoading(false);
    }
  };

  const handleToggleMic = () => {
    if (listening) {
      recognitionRef.current?.stop();
      setListening(false);
      return;
    }
    const w = window as SpeechWindow;
    const SpeechCtor = w.SpeechRecognition ?? w.webkitSpeechRecognition;
    if (!SpeechCtor) {
      const sample = isTaUi
        ? 'சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?'
        : 'Sabarimala 2 days for 7 people in AC';
      setInput(sample);
      void handleSend(sample, true);
      return;
    }
    try {
      const rec = new SpeechCtor();
      rec.lang = isTaUi ? 'ta-IN' : 'en-IN';
      rec.interimResults = false;
      rec.maxAlternatives = 1;
      rec.onresult = (ev) => {
        const transcript = ev.results[0]?.[0]?.transcript?.trim() ?? '';
        if (transcript) {
          setInput(transcript);
          void handleSend(transcript, true);
        }
      };
      rec.onerror = () => setListening(false);
      rec.onend = () => setListening(false);
      recognitionRef.current = rec;
      setListening(true);
      rec.start();
    } catch {
      setListening(false);
    }
  };

  const handleConfirmClick = async (reply: TravelConsultantReply) => {
    setDispatchError(null);
    const cleanedMobile = normalizePhoneDigits(quickMobile);
    if (quickMobile.trim().length > 0 && !isValidIndianMobile(cleanedMobile)) {
      setDispatchError(
        reply.detectedLanguage === 'ta'
          ? 'சரியான 10 இலக்க மொபைல் எண்ணை உள்ளிடவும்.'
          : 'Please enter a valid 10-digit Indian mobile number (or leave blank for instant desk dispatch).'
      );
      return;
    }
    setDispatchingId(reply.id);
    try {
      onAutoFillWizard(reply, false);
      const ref = await onConfirmAndDispatch(reply, {
        customerName:
          quickName.trim() ||
          (reply.detectedLanguage === 'ta' ? 'AI ஆலோசனை வாடிக்கையாளர்' : 'AI Consultant Customer'),
        customerMobile: isValidIndianMobile(cleanedMobile) ? cleanedMobile : '9842100000'
      });
      if (ref) {
        setDispatchedRefByReply((prev) => ({ ...prev, [reply.id]: ref }));
      }
    } finally {
      setDispatchingId(null);
    }
  };

  return (
    <div
      className="mt-modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="MAX TRACK Live Gemini Travel & Fleet Consultant"
      data-testid="travel-consultant-modal"
    >
      <div
        className="mt-modal-sheet"
        style={{
          maxWidth: 560,
          maxHeight: '90dvh',
          display: 'flex',
          flexDirection: 'column',
          gap: 10
        }}
      >
        {/* Modal Header */}
        <div className="mt-row" style={{ flexShrink: 0 }}>
          <div>
            <div className="mt-row-start" style={{ gap: 6 }}>
              <Sparkles size={16} color="#ffc107" />
              <span style={{ fontWeight: 900, fontSize: 15, color: '#ffc107' }}>
                {isTaUi ? 'MAX TRACK நேரடி பயண ஆலோசகர்' : 'MAX TRACK LIVE TRAVEL CONSULTANT'}
              </span>
            </div>
            <div className="mt-muted" style={{ fontSize: 11, marginTop: 2 }}>
              {isTaUi
                ? 'தமிழ் ⇄ தமிழ் (ta-IN) • English ⇄ English (en-IN) • நேரடி கட்டண கணிப்பு'
                : 'Auto Language Mirroring (தமிழ் ⇄ ta-IN | English ⇄ en-IN) • Live Owner Tariff'}
            </div>
          </div>

          <div className="mt-row-start" style={{ gap: 6 }}>
            <button
              type="button"
              className={`mt-pill-btn ${voiceModeEnabled ? 'mt-pill-gold' : ''}`}
              style={{ minHeight: 34, padding: '4px 9px', fontSize: 11 }}
              onClick={() => {
                const next = !voiceModeEnabled;
                if (!next) {
                  stopConsultantSpeech();
                  setSpeakingReplyId(null);
                }
                onToggleVoiceMode(next);
              }}
              data-testid="consultant-voice-mode-toggle"
              aria-label="Toggle automatic voice readout"
            >
              {voiceModeEnabled ? <Volume2 size={14} /> : <VolumeX size={14} />}
              <span>{voiceModeEnabled ? 'TTS ON' : 'TTS OFF'}</span>
            </button>
            <button
              type="button"
              className="mt-icon-btn"
              onClick={() => {
                stopConsultantSpeech();
                onClose();
              }}
              aria-label="Close AI Consultant"
              data-testid="consultant-close-btn"
            >
              <X size={17} />
            </button>
          </div>
        </div>

        {/* Sample Consultant Prompts */}
        <div className="mt-hscroll" style={{ flexShrink: 0 }}>
          {CONSULTANT_SAMPLE_PROMPTS.map((sample) => (
            <button
              key={sample.testId}
              type="button"
              className="mt-chip"
              style={{ fontSize: 11, padding: '5px 10px', whiteSpace: 'nowrap' }}
              data-testid={sample.testId}
              onClick={() => void handleSend(sample.query)}
              disabled={loading}
            >
              ✨ {sample.label}
            </button>
          ))}
        </div>

        {/* Optional Quick Contact Row for One-Tap Dispatch */}
        <div className="mt-grid-2" style={{ gap: 6, flexShrink: 0 }}>
          <input
            type="text"
            className="mt-wizard-input-sm"
            value={quickName}
            onChange={(e) => setQuickName(e.target.value)}
            placeholder={isTaUi ? 'உங்கள் பெயர் (விருப்பம்)' : 'Your Name (optional for instant dispatch)'}
            data-testid="consultant-customer-name"
          />
          <input
            type="tel"
            className="mt-wizard-input-sm"
            value={quickMobile}
            onChange={(e) => setQuickMobile(e.target.value)}
            placeholder={isTaUi ? '10 இலக்க மொபைல் (விருப்பம்)' : '10-digit Mobile (optional)'}
            data-testid="consultant-customer-mobile"
          />
        </div>

        {dispatchError && (
          <div className="mt-banner mt-banner-red" style={{ padding: '6px 10px', fontSize: 11.5, marginBottom: 0 }}>
            {dispatchError}
          </div>
        )}

        {/* Conversational Stream */}
        <div
          ref={scrollRef}
          style={{
            flex: 1,
            minHeight: 220,
            overflowY: 'auto',
            display: 'flex',
            flexDirection: 'column',
            gap: 10,
            paddingRight: 2
          }}
          data-testid="consultant-messages-list"
        >
          {replies.length === 0 && !loading && (
            <div
              className="mt-card"
              style={{
                marginBottom: 0,
                background: 'rgba(13, 30, 82, 0.72)',
                borderColor: 'rgba(0, 229, 255, 0.35)',
                textAlign: 'center',
                padding: '18px 14px'
              }}
            >
              <Sparkles size={24} color="#ffc107" style={{ marginBottom: 6 }} />
              <div style={{ fontWeight: 800, fontSize: 13.5, color: '#ffc107' }}>
                {isTaUi
                  ? 'தமிழ் அல்லது ஆங்கிலத்தில் பயண திட்டம் கேளுங்கள்!'
                  : 'Ask Like Talking to a Live MAX TRACK Travel Manager'}
              </div>
              <div className="mt-muted" style={{ fontSize: 12, marginTop: 5, lineHeight: 1.45 }}>
                {isTaUi
                  ? 'எ.கா: "சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?" — தமிழில் கேட்டால் 100% தமிழிலும், ஆங்கிலத்தில் கேட்டால் 100% ஆங்கிலத்திலும் நேரடி கட்டண விவரத்துடன் பதில் கிடைக்கும்.'
                  : 'Example: "Sabarimala 2 days for 7 people in AC" or ask in Tamil/Tanglish — replies strictly mirror your language with live fleet tariff breakdown and one-tap dispatch.'}
              </div>
            </div>
          )}

          {replies.map((reply) => {
            const isReplyTa = reply.detectedLanguage === 'ta';
            const bd = reply.fareBreakdown;
            const dispatchedRef = dispatchedRefByReply[reply.id];
            const isSpeaking = speakingReplyId === reply.id;

            return (
              <div key={reply.id} style={{ display: 'flex', flexDirection: 'column', gap: 7 }}>
                {/* Customer bubble */}
                <div
                  style={{
                    alignSelf: 'flex-end',
                    maxWidth: '86%',
                    padding: '8px 11px',
                    borderRadius: '14px 14px 4px 14px',
                    background: 'linear-gradient(135deg, rgba(255,193,7,0.22), rgba(255,160,0,0.14))',
                    border: '1px solid rgba(255,193,7,0.45)',
                    fontSize: 12.5,
                    fontWeight: 600,
                    color: '#fff8e1'
                  }}
                >
                  {reply.userQuery}
                </div>

                {/* Live Travel Manager Consultant Card */}
                <div
                  className="mt-card mt-card-gold"
                  style={{ marginBottom: 0, padding: 12 }}
                  data-testid="consultant-reply-card"
                  data-detected-lang={reply.detectedLanguage}
                  data-tts-locale={reply.ttsLocale}
                >
                  <div className="mt-row" style={{ marginBottom: 6 }}>
                    <div className="mt-row-start" style={{ gap: 5, flexWrap: 'wrap' }}>
                      <span
                        className="mt-badge mt-badge-cyan"
                        style={{ fontSize: 10 }}
                        data-testid="consultant-lang-badge"
                      >
                        {isReplyTa ? 'தமிழ் • ta-IN' : 'English • en-IN'}
                      </span>
                      <span className="mt-badge mt-badge-amber" style={{ fontSize: 10 }}>
                        {reply.engineLabel}
                      </span>
                    </div>

                    <button
                      type="button"
                      className="mt-pill-btn"
                      style={{ minHeight: 30, padding: '3px 9px', fontSize: 10.5 }}
                      onClick={() => triggerSpeak(reply)}
                      data-testid="consultant-speak-btn"
                    >
                      {isSpeaking ? <VolumeX size={13} color="#ff5252" /> : <Volume2 size={13} color="#00e5ff" />}
                      <span>
                        {isSpeaking
                          ? isReplyTa
                            ? 'நிறுத்து'
                            : 'Stop'
                          : isReplyTa
                            ? 'கேளுங்கள்'
                            : 'Speak'}
                      </span>
                    </button>
                  </div>

                  {/* Conversational Greeting + Advice */}
                  <div
                    style={{ fontSize: 12.5, fontWeight: 700, color: '#ffc107', marginBottom: 4 }}
                    data-testid="consultant-greeting"
                  >
                    {reply.conversationalGreeting}
                  </div>
                  <div
                    style={{ fontSize: 12, color: '#eef4ff', lineHeight: 1.48, marginBottom: 9 }}
                    data-testid="consultant-advice-text"
                  >
                    {reply.consultantAdvice}
                  </div>

                  {/* Recommended Cab + Distance & Time Plan */}
                  <div
                    style={{
                      display: 'grid',
                      gap: 7,
                      padding: 9,
                      borderRadius: 11,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(0, 229, 255, 0.25)',
                      marginBottom: 9
                    }}
                  >
                    <div className="mt-row-start" style={{ alignItems: 'flex-start', gap: 7 }}>
                      <Car size={15} color="#00e5ff" style={{ marginTop: 2, flexShrink: 0 }} />
                      <div>
                        <div style={{ fontSize: 10.5, color: '#9bb3db', fontWeight: 700 }}>
                          {isReplyTa ? 'பரிந்துரைக்கப்படும் கார்' : 'RECOMMENDED CAB TYPE'}
                        </div>
                        <div
                          style={{ fontSize: 12.5, fontWeight: 800, color: '#fff' }}
                          data-testid="consultant-recommended-cab"
                        >
                          {reply.recommendedCabTitle}
                        </div>
                      </div>
                    </div>

                    <div className="mt-row-start" style={{ alignItems: 'flex-start', gap: 7 }}>
                      <Clock size={15} color="#ffc107" style={{ marginTop: 2, flexShrink: 0 }} />
                      <div>
                        <div style={{ fontSize: 10.5, color: '#9bb3db', fontWeight: 700 }}>
                          {isReplyTa
                            ? `தூரம் & நேரத் திட்டம் (${bd.roundTripDistanceKm} கி.மீ • ${bd.tripDays} நாள்)`
                            : `ESTIMATED DISTANCE & TIME PLAN (${bd.roundTripDistanceKm} km • ${bd.tripDays} Day${bd.tripDays > 1 ? 's' : ''})`}
                        </div>
                        <div
                          style={{ fontSize: 11.5, color: '#dbe7ff', lineHeight: 1.4 }}
                          data-testid="consultant-time-plan"
                        >
                          {reply.timePlanSummary}
                        </div>
                      </div>
                    </div>
                  </div>

                  {/* Transparent Live Tariff Fare Breakdown */}
                  <div
                    style={{
                      padding: 9,
                      borderRadius: 11,
                      background: 'rgba(6, 20, 62, 0.85)',
                      border: '1px solid rgba(255, 193, 7, 0.35)',
                      marginBottom: 10
                    }}
                    data-testid="consultant-fare-breakdown"
                  >
                    <div
                      style={{
                        fontSize: 10.5,
                        fontWeight: 800,
                        color: '#ffc107',
                        letterSpacing: 0.4,
                        marginBottom: 6
                      }}
                    >
                      {isReplyTa
                        ? 'வெளிப்படையான நேரடி கட்டணப் பிரிவு (உரிமையாளர் கட்டணம்)'
                        : 'TRANSPARENT FARE BREAKDOWN (LIVE OWNER TARIFF)'}
                    </div>
                    <div style={{ display: 'grid', gap: 4, fontSize: 11.5 }}>
                      <div className="mt-row">
                        <span className="mt-muted">
                          {isReplyTa
                            ? `தூரக் கட்டணம் (${bd.billedKm} கி.மீ × ₹${bd.appliedPerKmRateInr}/கி.மீ)`
                            : `Distance Fare (${bd.billedKm} km × ₹${bd.appliedPerKmRateInr}/km)`}
                        </span>
                        <strong>{formatInr(bd.distanceFareInr)}</strong>
                      </div>
                      {bd.driverBattaTotalInr > 0 && (
                        <div className="mt-row">
                          <span className="mt-muted">
                            {isReplyTa
                              ? `ஓட்டுநர் பேட்டா (${bd.tripDays} நாள் × ₹${bd.driverBattaPerDayInr})`
                              : `Driver Batta (${bd.tripDays} day${bd.tripDays > 1 ? 's' : ''} × ₹${bd.driverBattaPerDayInr})`}
                          </span>
                          <strong>{formatInr(bd.driverBattaTotalInr)}</strong>
                        </div>
                      )}
                      {bd.ownerHillChargeInr > 0 && (
                        <div className="mt-row">
                          <span className="mt-muted">
                            {isReplyTa ? 'மலைப்பாதை கட்டணம் (Hill Charge)' : 'Owner Hill Charge'}
                          </span>
                          <strong>{formatInr(bd.ownerHillChargeInr)}</strong>
                        </div>
                      )}
                      {bd.tollAnalysis && bd.tollAnalysis.plazaCount > 0 && (
                        <div className="mt-row" data-testid="consultant-toll-line">
                          <span className="mt-muted" style={{ maxWidth: '72%' }}>
                            {isReplyTa ? bd.tollAnalysis.lineItemLabelTa : bd.tollAnalysis.lineItemLabelEn}
                          </span>
                          <strong style={{ color: '#ffc107' }}>
                            {formatInr(bd.tollAnalysis.totalTollWithBufferInr)}
                          </strong>
                        </div>
                      )}
                      {bd.permitAndTollEstimateInr > (bd.tollAnalysis?.totalTollWithBufferInr ?? 0) && (
                        <div className="mt-row">
                          <span className="mt-muted">
                            {isReplyTa ? 'மாநில அனுமதி / பார்க்கிங் உத்தேசம்' : 'Est. State Permit / Parking'}
                          </span>
                          <strong>
                            {formatInr(
                              bd.permitAndTollEstimateInr - (bd.tollAnalysis?.totalTollWithBufferInr ?? 0)
                            )}
                          </strong>
                        </div>
                      )}
                      <div
                        className="mt-row"
                        style={{
                          marginTop: 4,
                          paddingTop: 6,
                          borderTop: '1px dashed rgba(255,193,7,0.4)',
                          fontSize: 13.5
                        }}
                      >
                        <strong style={{ color: '#ffc107' }}>
                          {isReplyTa ? 'மொத்த உத்தேச கட்டணம்' : 'Total Transparent Estimate'}
                        </strong>
                        <strong
                          style={{ color: '#00e676', fontSize: 15 }}
                          data-testid="consultant-total-fare"
                        >
                          {formatInr(bd.totalEstimatedFareInr)}
                        </strong>
                      </div>
                    </div>
                  </div>

                  {/* One-Tap Confirm & Auto-Fill Booking + Fleet Dispatch */}
                  {dispatchedRef ? (
                    <div
                      className="mt-banner mt-banner-cyan"
                      style={{ marginBottom: 0, padding: '8px 10px', fontSize: 12 }}
                      data-testid="consultant-dispatched-badge"
                    >
                      <span className="mt-row-start">
                        <CheckCircle2 size={16} color="#00e676" />
                        <span>
                          {isReplyTa
                            ? `முன்பதிவு ${dispatchedRef} உரிமையாளர் ஃப்ளீட் வரிசைக்கு அனுப்பப்பட்டது & என் பயணம் பக்கத்தில் நிரப்பப்பட்டது!`
                            : `Booking ${dispatchedRef} auto-filled in My Trip & dispatched to Owner's Fleet queue!`}
                        </span>
                      </span>
                    </div>
                  ) : (
                    <div style={{ display: 'grid', gap: 6 }}>
                      <button
                        type="button"
                        className="mt-btn-gold"
                        style={{ minHeight: 44, fontSize: 12.5 }}
                        disabled={dispatchingId === reply.id}
                        onClick={() => void handleConfirmClick(reply)}
                        data-testid="consultant-confirm-autofill-btn"
                      >
                        <CheckCircle2 size={15} />
                        <span>
                          {dispatchingId === reply.id
                            ? isReplyTa
                              ? 'அனுப்பப்படுகிறது...'
                              : 'DISPATCHING...'
                            : isReplyTa
                              ? 'உறுதி செய்து முன்பதிவை தானாக நிரப்புக'
                              : 'CONFIRM & AUTO-FILL BOOKING'}
                        </span>
                      </button>
                      <button
                        type="button"
                        className="mt-btn-outline"
                        style={{ minHeight: 38, fontSize: 11.5 }}
                        onClick={() => {
                          onAutoFillWizard(reply, true);
                          stopConsultantSpeech();
                          onClose();
                        }}
                        data-testid="consultant-open-cars-btn"
                      >
                        <Compass size={14} />
                        <span>
                          {isReplyTa
                            ? 'கார் பட்டியலில் AC / Non-AC ஒப்பிடவும்'
                            : 'Compare Live AC / Non-AC Cars in Wizard'}
                        </span>
                      </button>
                    </div>
                  )}
                </div>
              </div>
            );
          })}

          {loading && (
            <div className="mt-banner mt-banner-cyan" style={{ marginBottom: 0 }}>
              <Sparkles size={14} color="#ffc107" />
              <span>
                {isTaUi
                  ? 'நேரடி பயண ஆலோசகர் உங்கள் கட்டணப் பிரிவை கணக்கிடுகிறது...'
                  : 'MAX TRACK Live Consultant is preparing your trip plan & live tariff breakdown...'}
              </span>
            </div>
          )}
        </div>

        {/* Bottom Input + Mic + Send */}
        <form
          onSubmit={(e) => {
            e.preventDefault();
            void handleSend();
          }}
          style={{ display: 'flex', gap: 6, alignItems: 'center', flexShrink: 0 }}
        >
          <input
            type="text"
            className="mt-input"
            style={{ flex: 1, minHeight: 44, fontSize: 13 }}
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder={
              isTaUi
                ? 'தமிழ் அல்லது ஆங்கிலத்தில் கேளுங்கள்...'
                : 'Ask in Tamil, Tanglish, or English...'
            }
            data-testid="consultant-chat-input"
          />
          <button
            type="button"
            className="mt-icon-btn"
            style={{
              minWidth: 44,
              minHeight: 44,
              borderColor: listening ? '#ff5252' : 'rgba(0,229,255,0.45)'
            }}
            onClick={handleToggleMic}
            aria-label="Voice input for AI Consultant"
            data-testid="consultant-mic-btn"
          >
            {listening ? <MicOff size={17} color="#ff5252" /> : <Mic size={17} color="#00e5ff" />}
          </button>
          <button
            type="submit"
            className="mt-pill-btn mt-pill-gold"
            style={{ minHeight: 44, padding: '0 14px' }}
            disabled={loading || !input.trim()}
            data-testid="consultant-send-btn"
            aria-label="Send message to AI Consultant"
          >
            <Send size={15} />
          </button>
        </form>
      </div>
    </div>
  );
};
