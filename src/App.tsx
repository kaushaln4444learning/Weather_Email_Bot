import { useState } from 'react';
import { Download } from 'lucide-react';
import { CodeExplorer } from './components/CodeExplorer';
import { ParserTester } from './components/ParserTester';
import { SetupGuide } from './components/SetupGuide';
import { PROJECT_FILES } from './data/projectFiles';
import { buildProjectZipBlob } from './utils/zipBuilder';

type ActiveTab = 'files' | 'tester' | 'setup';

export default function App() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('files');

  const handleDownloadProjectZip = () => {
    const zipBlob = buildProjectZipBlob(
      PROJECT_FILES.map((file) => ({
        path: `weather-email-bot/${file.path}`,
        content: file.content,
      })),
    );
    const url = URL.createObjectURL(zipBlob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = 'weather-email-bot.zip';
    anchor.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="bg-white border-b border-slate-200">
        <div className="max-w-[1360px] mx-auto px-6 py-4 flex flex-wrap items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('files');
            }}
            className="text-lg font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0 font-display"
          >
            Weather Email Bot
          </a>

          <nav aria-label="Primary sections" className="flex items-center gap-6 text-sm font-medium">
            <button
              type="button"
              onClick={() => setActiveTab('files')}
              className={`py-1.5 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === 'files'
                  ? 'border-blue-700 text-slate-900'
                  : 'border-transparent text-slate-600 hover:text-slate-900'
              }`}
            >
              Source Files
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('tester')}
              className={`py-1.5 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === 'tester'
                  ? 'border-blue-700 text-slate-900'
                  : 'border-transparent text-slate-600 hover:text-slate-900'
              }`}
            >
              Parser Tester
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('setup')}
              className={`py-1.5 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                activeTab === 'setup'
                  ? 'border-blue-700 text-slate-900'
                  : 'border-transparent text-slate-600 hover:text-slate-900'
              }`}
            >
              Local Run &amp; Gmail Setup
            </button>
          </nav>

          <button
            type="button"
            onClick={handleDownloadProjectZip}
            className="inline-flex items-center gap-2 px-4 py-2 text-xs font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 transition-colors whitespace-nowrap shrink-0 min-h-[40px]"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Download Project ZIP</span>
          </button>
        </div>
      </header>

      <main className="max-w-[1360px] mx-auto px-6 py-8 space-y-6">
        <div className="flex flex-wrap items-end justify-between gap-4 pb-6 border-b border-slate-200">
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 font-display text-balance">
              Java 21 &amp; Spring Boot 3 Gmail Weather Responder
            </h1>
            <div className="mt-1.5 flex flex-wrap items-center gap-2 text-xs text-slate-500">
              <span>Spring Boot 3.4.3</span>
              <span aria-hidden="true">·</span>
              <span>Auto-loads local .env</span>
              <span aria-hidden="true">·</span>
              <span>Windows / macOS / Linux ready</span>
              <span aria-hidden="true">·</span>
              <span className="tabular-nums">{PROJECT_FILES.length} project files</span>
            </div>
          </div>
        </div>

        {activeTab === 'files' && <CodeExplorer />}
        {activeTab === 'tester' && <ParserTester />}
        {activeTab === 'setup' && <SetupGuide />}
      </main>
    </div>
  );
}
