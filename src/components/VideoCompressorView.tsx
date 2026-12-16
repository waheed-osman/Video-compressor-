import React, { useRef, useState } from 'react';
import { Download, Film, Play, Square, Upload } from 'lucide-react';
import { Language } from '../types/organizer';
import { formatBytes } from '../engine/classifier';

interface VideoCompressorViewProps {
  lang: Language;
}

interface PresetOption {
  id: '720p' | '480p' | '360p';
  maxHeight: number;
  bitrate: number;
  labelEn: string;
  labelAr: string;
}

const PRESETS: PresetOption[] = [
  { id: '720p', maxHeight: 720, bitrate: 1_500_000, labelEn: 'Balanced · 720p (1.5 Mbps)', labelAr: 'متوازن · 720p (1.5 ميجابت)' },
  { id: '480p', maxHeight: 480, bitrate: 800_000, labelEn: 'Compact · 480p (800 Kbps)', labelAr: 'مضغوط · 480p (800 كيلوبت)' },
  { id: '360p', maxHeight: 360, bitrate: 420_000, labelEn: 'Maximum Save · 360p (420 Kbps)', labelAr: 'أقصى توفير · 360p (420 كيلوبت)' },
];

export const VideoCompressorView: React.FC<VideoCompressorViewProps> = ({ lang }) => {
  const isAr = lang === 'ar';
  const fileInputRef = useRef<HTMLInputElement>(null);
  const recorderRef = useRef<MediaRecorder | null>(null);
  const videoElRef = useRef<HTMLVideoElement | null>(null);

  const [sourceFile, setSourceFile] = useState<File | null>(null);
  const [sourceUrl, setSourceUrl] = useState<string | null>(null);
  const [preset, setPreset] = useState<PresetOption>(PRESETS[0]);
  const [muteAudio, setMuteAudio] = useState(false);
  const [compressing, setCompressing] = useState(false);
  const [progressPct, setProgressPct] = useState(0);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [outputResult, setOutputResult] = useState<{
    url: string;
    size: number;
    name: string;
    savedPct: number;
  } | null>(null);

  const handleSelectFile = (file: File) => {
    if (sourceUrl) URL.revokeObjectURL(sourceUrl);
    if (outputResult?.url) URL.revokeObjectURL(outputResult.url);
    setSourceFile(file);
    setSourceUrl(URL.createObjectURL(file));
    setOutputResult(null);
    setErrorMsg(null);
    setProgressPct(0);
  };

  const handleCancel = () => {
    if (recorderRef.current && recorderRef.current.state !== 'inactive') {
      recorderRef.current.stop();
    }
    if (videoElRef.current) {
      videoElRef.current.pause();
    }
    setCompressing(false);
  };

  const handleStartCompress = async () => {
    if (!sourceFile || !sourceUrl) return;
    setErrorMsg(null);
    setOutputResult(null);
    setCompressing(true);
    setProgressPct(0);

    try {
      const video = document.createElement('video');
      videoElRef.current = video;
      video.src = sourceUrl;
      video.muted = muteAudio;
      video.playsInline = true;

      await new Promise<void>((resolve, reject) => {
        video.onloadedmetadata = () => resolve();
        video.onerror = () => reject(new Error(isAr ? 'تعذر قراءة ملف الفيديو' : 'Could not decode video file'));
      });

      const origW = video.videoWidth || 1280;
      const origH = video.videoHeight || 720;
      const scale = origH > preset.maxHeight ? preset.maxHeight / origH : 1;
      const outW = Math.max(2, Math.round((origW * scale) / 2) * 2);
      const outH = Math.max(2, Math.round((origH * scale) / 2) * 2);

      const canvas = document.createElement('canvas');
      canvas.width = outW;
      canvas.height = outH;
      const ctx = canvas.getContext('2d');
      if (!ctx) throw new Error('Canvas 2D unavailable');

      const canvasStream = canvas.captureStream(30);

      // Include audio track if unmuted and browser supports captureStream on video element
      if (!muteAudio) {
        const videoAny = video as HTMLVideoElement & {
          captureStream?: () => MediaStream;
          mozCaptureStream?: () => MediaStream;
        };
        const mediaStream = videoAny.captureStream?.() ?? videoAny.mozCaptureStream?.();
        if (mediaStream) {
          for (const track of mediaStream.getAudioTracks()) {
            canvasStream.addTrack(track);
          }
        }
      }

      const mimeCandidates = [
        'video/webm;codecs=vp9,opus',
        'video/webm;codecs=vp8,opus',
        'video/webm',
      ];
      const mimeType = mimeCandidates.find((m) => MediaRecorder.isTypeSupported(m)) ?? '';
      const recorder = new MediaRecorder(canvasStream, {
        ...(mimeType ? { mimeType } : {}),
        videoBitsPerSecond: preset.bitrate,
      });
      recorderRef.current = recorder;

      const chunks: BlobPart[] = [];
      recorder.ondataavailable = (ev) => {
        if (ev.data && ev.data.size > 0) chunks.push(ev.data);
      };

      const donePromise = new Promise<Blob>((resolve) => {
        recorder.onstop = () => {
          resolve(new Blob(chunks, { type: mimeType || 'video/webm' }));
        };
      });

      recorder.start(250);
      await video.play();

      let animId = 0;
      const renderFrame = () => {
        if (video.paused || video.ended || recorder.state === 'inactive') {
          return;
        }
        ctx.drawImage(video, 0, 0, outW, outH);
        if (video.duration > 0) {
          setProgressPct(Math.min(99, Math.round((video.currentTime / video.duration) * 100)));
        }
        animId = requestAnimationFrame(renderFrame);
      };
      animId = requestAnimationFrame(renderFrame);

      await new Promise<void>((resolve) => {
        video.onended = () => resolve();
      });
      cancelAnimationFrame(animId);
      ctx.drawImage(video, 0, 0, outW, outH);

      if (recorder.state !== 'inactive') {
        recorder.stop();
      }
      const blob = await donePromise;
      const outUrl = URL.createObjectURL(blob);
      const savedPct = sourceFile.size > 0
        ? Math.max(0, Math.round(((sourceFile.size - blob.size) / sourceFile.size) * 100))
        : 0;
      const stem = sourceFile.name.replace(/\.[^.]+$/, '');
      setProgressPct(100);
      setOutputResult({
        url: outUrl,
        size: blob.size,
        name: `${stem}_compressed_${preset.id}.webm`,
        savedPct,
      });
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : String(err));
    } finally {
      setCompressing(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900 dark:text-slate-100">
            {isAr ? 'ضاغط الفيديو الحقيقي' : 'Real Video Compressor'}
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400">
            {isAr
              ? 'اختر أي فيديو من جهازك لضغطه فعلياً وتقليل الدقة والبت ريت مع مقارنة الحجم قبل وبعد والتحميل المباشر.'
              : 'Pick any video file to re-encode at a lower resolution and bitrate in-browser, then compare sizes and download.'}
          </p>
        </div>

        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          disabled={compressing}
          className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-semibold rounded-lg bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-50 transition-colors cursor-pointer"
        >
          <Upload className="w-4 h-4" />
          <span>{isAr ? 'اختيار فيديو من الجهاز' : 'Select Video File'}</span>
        </button>
        <input
          ref={fileInputRef}
          type="file"
          accept="video/*"
          className="hidden"
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) handleSelectFile(f);
          }}
        />
      </div>

      {!sourceFile ? (
        <div className="bg-white dark:bg-slate-900 border border-dashed border-slate-300 dark:border-slate-700 rounded-xl p-12 text-center space-y-3">
          <Film className="w-10 h-10 mx-auto text-slate-400" />
          <div className="text-sm font-medium text-slate-700 dark:text-slate-300">
            {isAr ? 'لم يتم اختيار فيديو بعد' : 'No video selected yet'}
          </div>
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="px-4 py-2 text-xs font-medium rounded-lg border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
          >
            {isAr ? 'تصفح ملفات الفيديو (.mp4, .mov, .webm)' : 'Browse Video Files (.mp4, .mov, .webm)'}
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <section className="lg:col-span-6 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 space-y-4">
            <div className="flex items-center justify-between gap-2">
              <span className="text-sm font-semibold text-slate-900 dark:text-slate-100 truncate">
                {sourceFile.name}
              </span>
              <span className="text-xs font-mono tabular-nums text-slate-500 dark:text-slate-400">
                {formatBytes(sourceFile.size)}
              </span>
            </div>

            {sourceUrl && (
              <video
                src={sourceUrl}
                controls
                className="w-full rounded-lg bg-black max-h-64"
              />
            )}

            <div className="space-y-2">
              <label className="block text-xs font-medium text-slate-600 dark:text-slate-400">
                {isAr ? 'جودة الضغط المستهدفة' : 'Target Compression Preset'}
              </label>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                {PRESETS.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    disabled={compressing}
                    onClick={() => setPreset(p)}
                    className={`px-3 py-2 text-xs font-medium rounded-lg border text-start transition-colors cursor-pointer ${
                      preset.id === p.id
                        ? 'border-blue-600 bg-blue-50/50 dark:border-blue-500 dark:bg-blue-950/30 text-blue-700 dark:text-blue-300'
                        : 'border-slate-200 dark:border-slate-800 text-slate-700 dark:text-slate-300'
                    }`}
                  >
                    {isAr ? p.labelAr : p.labelEn}
                  </button>
                ))}
              </div>
            </div>

            <label className="flex items-center gap-2 text-xs text-slate-700 dark:text-slate-300 cursor-pointer">
              <input
                type="checkbox"
                checked={muteAudio}
                disabled={compressing}
                onChange={(e) => setMuteAudio(e.target.checked)}
                className="w-4 h-4 accent-blue-600"
              />
              <span>{isAr ? 'حذف الصوت لتقليل المساحة أكثر' : 'Strip audio track for smaller file size'}</span>
            </label>

            {compressing ? (
              <div className="space-y-2">
                <div className="flex justify-between text-xs font-mono tabular-nums text-slate-600 dark:text-slate-400">
                  <span>{isAr ? 'جارٍ الترميز والضغط...' : 'Compressing frames...'}</span>
                  <span>{progressPct}%</span>
                </div>
                <div className="w-full h-2 bg-slate-200 dark:bg-slate-800 rounded-full overflow-hidden">
                  <div className="h-full bg-blue-600 transition-all" style={{ width: `${progressPct}%` }} />
                </div>
                <button
                  type="button"
                  onClick={handleCancel}
                  className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-medium rounded-lg border border-red-300 dark:border-red-800 text-red-700 dark:text-red-300 cursor-pointer"
                >
                  <Square className="w-3.5 h-3.5" />
                  <span>{isAr ? 'إيقاف الضغط' : 'Cancel Compression'}</span>
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => void handleStartCompress()}
                className="w-full inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold rounded-lg bg-blue-600 text-white hover:bg-blue-700 transition-colors cursor-pointer"
              >
                <Play className="w-4 h-4" />
                <span>{isAr ? 'ابدأ ضغط الفيديو الآن' : 'Compress Video Now'}</span>
              </button>
            )}

            {errorMsg && (
              <div className="p-3 rounded-lg bg-red-50 dark:bg-red-950/30 border border-red-200 dark:border-red-900 text-xs text-red-700 dark:text-red-300">
                {errorMsg}
              </div>
            )}
          </section>

          <section className="lg:col-span-6 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 flex flex-col justify-between space-y-4">
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              {isAr ? 'نتيجة الضغط والتحميل' : 'Compressed Output'}
            </h2>

            {outputResult ? (
              <>
                <div className="grid grid-cols-3 gap-3 p-3.5 rounded-lg bg-slate-50 dark:bg-slate-950 border border-slate-200 dark:border-slate-800 text-xs tabular-nums">
                  <div>
                    <div className="text-slate-500 dark:text-slate-400">{isAr ? 'الأصلي' : 'Original'}</div>
                    <div className="mt-0.5 font-mono font-semibold text-slate-900 dark:text-slate-100">
                      {formatBytes(sourceFile.size)}
                    </div>
                  </div>
                  <div>
                    <div className="text-slate-500 dark:text-slate-400">{isAr ? 'بعد الضغط' : 'Compressed'}</div>
                    <div className="mt-0.5 font-mono font-semibold text-emerald-600 dark:text-emerald-400">
                      {formatBytes(outputResult.size)}
                    </div>
                  </div>
                  <div>
                    <div className="text-slate-500 dark:text-slate-400">{isAr ? 'التوفير' : 'Saved'}</div>
                    <div className="mt-0.5 font-mono font-semibold text-blue-600 dark:text-blue-400">
                      {outputResult.savedPct}%
                    </div>
                  </div>
                </div>

                <video src={outputResult.url} controls className="w-full rounded-lg bg-black max-h-64" />

                <a
                  href={outputResult.url}
                  download={outputResult.name}
                  className="inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-semibold rounded-lg bg-emerald-600 text-white hover:bg-emerald-700 transition-colors"
                >
                  <Download className="w-4 h-4" />
                  <span>{isAr ? 'تحميل الفيديو المضغوط' : 'Download Compressed Video'}</span>
                </a>
              </>
            ) : (
              <div className="flex-1 flex items-center justify-center py-16 text-sm text-slate-500 dark:text-slate-400 text-center">
                {isAr
                  ? 'اضغط «ابدأ ضغط الفيديو الآن» ليتم ترميز الفيديو وتقليل حجمه مباشرة.'
                  : 'Click "Compress Video Now" to encode and download the smaller file.'}
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
};
