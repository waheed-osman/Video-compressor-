import React, { useMemo, useState } from 'react';
import {
  Check,
  CheckCircle2,
  Copy,
  Download,
  FileCode2,
  Play,
  Terminal,
  XCircle,
} from 'lucide-react';
import { Language } from '../types/organizer';
import { buildDesktopProjectZipBlob, getDesktopProjectFiles } from '../engine/zipExport';
import { runVerificationSuite, TestCaseResult } from '../engine/selfTests';
import { UI_COPY } from '../i18n/translations';

interface DesktopPackageViewProps {
  lang: Language;
}

export const DesktopPackageView: React.FC<DesktopPackageViewProps> = ({ lang }) => {
  const t = UI_COPY[lang];
  const projectFiles = useMemo(() => getDesktopProjectFiles(), []);
  const [selectedPath, setSelectedPath] = useState<string>(
    projectFiles.find((f) => f.path === 'app/ui/main_window.py')?.path ??
      projectFiles[0]?.path ??
      '',
  );
  const [copiedPath, setCopiedPath] = useState<string | null>(null);
  const [testResults, setTestResults] = useState<TestCaseResult[]>([]);
  const [runningTests, setRunningTests] = useState(false);

  const selectedFile = projectFiles.find((f) => f.path === selectedPath) ?? projectFiles[0];

  const handleDownloadZip = () => {
    const blob = buildDesktopProjectZipBlob();
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = 'masar-windows-desktop-app.zip';
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    URL.revokeObjectURL(url);
  };

  const handleCopyCode = async (path: string, content: string) => {
    await navigator.clipboard.writeText(content);
    setCopiedPath(path);
    setTimeout(() => setCopiedPath(null), 1800);
  };

  const handleRunTests = async () => {
    setRunningTests(true);
    const res = await runVerificationSuite();
    setTestResults(res);
    setRunningTests(false);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900 dark:text-slate-100 text-balance">
            {t.desktop.title}
          </h1>
          <p className="mt-1 text-sm text-slate-600 dark:text-slate-400 max-w-3xl">
            {t.desktop.subtitle}
          </p>
        </div>

        <button
          type="button"
          onClick={handleDownloadZip}
          className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-semibold rounded-lg bg-blue-600 text-white hover:bg-blue-700 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
        >
          <Download className="w-4 h-4" />
          <span>{t.controls.downloadDesktopZip}</span>
        </button>
      </div>

      {/* Stack + Windows Setup Commands */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 space-y-3">
          <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
            {t.desktop.stackTitle}
          </h2>
          <div className="divide-y divide-slate-100 dark:divide-slate-800 text-sm">
            <div className="py-2 flex justify-between gap-4">
              <span className="font-medium text-slate-800 dark:text-slate-200">GUI & Threading</span>
              <span className="font-mono text-xs text-slate-500 dark:text-slate-400">
                Python 3.11+ · PySide6 (Qt 6 + QThreadPool + Qt.RightToLeft)
              </span>
            </div>
            <div className="py-2 flex justify-between gap-4">
              <span className="font-medium text-slate-800 dark:text-slate-200">Hashing Engine</span>
              <span className="font-mono text-xs text-slate-500 dark:text-slate-400">
                hashlib SHA-256 (64KB partial + 1MB chunked full)
              </span>
            </div>
            <div className="py-2 flex justify-between gap-4">
              <span className="font-medium text-slate-800 dark:text-slate-200">Image Sharpness</span>
              <span className="font-mono text-xs text-slate-500 dark:text-slate-400">
                OpenCV cv2.Laplacian + Pillow dimensions
              </span>
            </div>
            <div className="py-2 flex justify-between gap-4">
              <span className="font-medium text-slate-800 dark:text-slate-200">Recycle Bin & Packaging</span>
              <span className="font-mono text-xs text-slate-500 dark:text-slate-400">
                send2trash + PyInstaller (.exe) + pytest
              </span>
            </div>
          </div>
        </section>

        <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 space-y-3">
          <div className="flex items-center gap-2">
            <Terminal className="w-4 h-4 text-blue-600 dark:text-blue-400" />
            <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
              {t.desktop.setupTitle}
            </h2>
          </div>
          <pre
            dir="ltr"
            className="p-3.5 rounded-lg bg-slate-950 text-slate-100 font-mono text-xs overflow-x-auto leading-relaxed"
          >{`python -m venv .venv
.\\.venv\\Scripts\\Activate.ps1
pip install -r requirements.txt

# Run Desktop App
python -m app.main

# Run Automated Unit Tests
pytest -v tests/test_organizer.py

# Build Standalone Windows .exe
pyinstaller --noconfirm --windowed --name "MasarFileOrganizer" app/main.py`}</pre>
        </section>
      </div>

      {/* Live Verification Test Runner */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base font-semibold text-slate-900 dark:text-slate-100">
            {t.desktop.testsTitle}
          </h2>
          <button
            type="button"
            onClick={handleRunTests}
            disabled={runningTests}
            className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-lg bg-slate-900 dark:bg-slate-100 text-white dark:text-slate-900 hover:bg-slate-800 dark:hover:bg-slate-200 transition-colors cursor-pointer"
          >
            <Play className="w-3.5 h-3.5" />
            <span>{t.controls.runUnitTests}</span>
          </button>
        </div>

        {testResults.length > 0 && (
          <div className="divide-y divide-slate-100 dark:divide-slate-800 border border-slate-200 dark:border-slate-800 rounded-lg">
            {testResults.map((res) => (
              <div key={res.id} className="px-4 py-2.5 flex flex-wrap items-center justify-between gap-3 text-xs">
                <div className="flex items-center gap-2.5 min-w-0">
                  {res.passed ? (
                    <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 shrink-0" />
                  ) : (
                    <XCircle className="w-4 h-4 text-red-600 dark:text-red-400 shrink-0" />
                  )}
                  <div>
                    <div className="font-medium text-slate-900 dark:text-slate-100">{res.name}</div>
                    <div className="text-slate-500 dark:text-slate-400">{res.detail}</div>
                  </div>
                </div>
                <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400">
                  {res.durationMs} ms
                </span>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Complete /desktop-app Source Code Explorer */}
      <section className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl overflow-hidden">
        <div className="px-4 py-3 border-b border-slate-200 dark:border-slate-800 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <FileCode2 className="w-4 h-4 text-blue-600 dark:text-blue-400" />
            <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">
              {t.desktop.codeBrowserTitle} ({projectFiles.length})
            </h2>
          </div>
          {selectedFile && (
            <button
              type="button"
              onClick={() => handleCopyCode(selectedFile.path, selectedFile.content)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-md border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              {copiedPath === selectedFile.path ? (
                <Check className="w-3.5 h-3.5 text-emerald-600" />
              ) : (
                <Copy className="w-3.5 h-3.5" />
              )}
              <span>{copiedPath === selectedFile.path ? t.desktop.copied : t.desktop.copyFile}</span>
            </button>
          )}
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12" dir="ltr">
          <div className="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-slate-200 dark:border-slate-800 divide-y divide-slate-100 dark:divide-slate-800 max-h-[460px] overflow-y-auto">
            {projectFiles.map((file) => (
              <button
                key={file.path}
                type="button"
                onClick={() => setSelectedPath(file.path)}
                className={`w-full text-left px-3.5 py-2 text-xs font-mono transition-colors cursor-pointer ${
                  selectedFile?.path === file.path
                    ? 'bg-blue-50 dark:bg-blue-950/35 text-blue-700 dark:text-blue-300 font-semibold'
                    : 'text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800/40'
                }`}
              >
                {file.path}
              </button>
            ))}
          </div>

          <div className="lg:col-span-8 bg-slate-950 text-slate-100 max-h-[460px] overflow-auto p-4">
            <pre className="text-xs font-mono leading-relaxed whitespace-pre">
              {selectedFile?.content ?? ''}
            </pre>
          </div>
        </div>
      </section>
    </div>
  );
};
