import { useMemo, useState } from 'react';
import { Check, Copy, Download, FileCode2, Search } from 'lucide-react';
import { PROJECT_FILES, ProjectFile } from '../data/projectFiles';

const CATEGORIES: ProjectFile['category'][] = [
  'Build & Config',
  'Integration',
  'Services',
  'Models',
  'Tests & Docs',
];

export function CodeExplorer() {
  const [selectedId, setSelectedId] = useState<string>('mail-config');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const filteredFiles = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return PROJECT_FILES;
    return PROJECT_FILES.filter(
      (file) =>
        file.name.toLowerCase().includes(q) ||
        file.path.toLowerCase().includes(q) ||
        file.summary.toLowerCase().includes(q),
    );
  }, [searchQuery]);

  const activeFile = useMemo(
    () => PROJECT_FILES.find((f) => f.id === selectedId) ?? PROJECT_FILES[0],
    [selectedId],
  );

  const lines = useMemo(() => activeFile.content.replace(/\n$/, '').split('\n'), [activeFile]);

  const handleCopyFile = async () => {
    await navigator.clipboard.writeText(activeFile.content);
    setCopiedId(activeFile.id);
    window.setTimeout(() => setCopiedId((prev) => (prev === activeFile.id ? null : prev)), 1800);
  };

  const handleDownloadFile = () => {
    const blob = new Blob([activeFile.content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = activeFile.name;
    anchor.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-[280px_minmax(0,1fr)] gap-6 items-start">
      <aside className="bg-white border border-slate-200 rounded-xl p-4">
        <div className="relative mb-4">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Filter files..."
            aria-label="Filter project files"
            className="w-full pl-9 pr-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-blue-600/20 focus:border-blue-600"
          />
        </div>

        <nav aria-label="Project file tree" className="space-y-4">
          {CATEGORIES.map((category) => {
            const categoryFiles = filteredFiles.filter((f) => f.category === category);
            if (categoryFiles.length === 0) return null;

            return (
              <div key={category}>
                <div className="px-2 pb-1.5 text-xs font-medium text-slate-500">
                  {category}
                </div>
                <ul className="space-y-0.5">
                  {categoryFiles.map((file) => {
                    const isActive = file.id === activeFile.id;
                    return (
                      <li key={file.id}>
                        <button
                          type="button"
                          onClick={() => setSelectedId(file.id)}
                          className={`w-full text-left px-2.5 py-2 rounded-lg text-sm transition-colors flex items-center gap-2 min-h-[40px] ${
                            isActive
                              ? 'bg-blue-50 text-blue-700 font-medium'
                              : 'text-slate-700 hover:bg-slate-100 hover:text-slate-900'
                          }`}
                        >
                          <FileCode2 className="w-4 h-4 shrink-0 opacity-75" />
                          <span className="truncate">{file.name}</span>
                        </button>
                      </li>
                    );
                  })}
                </ul>
              </div>
            );
          })}

          {filteredFiles.length === 0 && (
            <div className="px-2 py-6 text-center text-sm text-slate-500">
              <p className="mb-2">No files match "{searchQuery}".</p>
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="text-blue-700 font-medium hover:underline"
              >
                Clear filter
              </button>
            </div>
          )}
        </nav>
      </aside>

      <section className="bg-white border border-slate-200 rounded-xl overflow-hidden min-w-0">
        <div className="px-5 py-4 border-b border-slate-200 flex flex-wrap items-center justify-between gap-4">
          <div className="min-w-0">
            <h2 className="text-base font-semibold text-slate-900 truncate font-mono">
              {activeFile.path}
            </h2>
            <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
              <span>{activeFile.category}</span>
              <span aria-hidden="true">·</span>
              <span className="tabular-nums">{lines.length} lines</span>
              <span aria-hidden="true">·</span>
              <span>{activeFile.summary}</span>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleCopyFile}
              className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-200 rounded-lg hover:bg-slate-50 transition-colors whitespace-nowrap shrink-0 min-h-[40px]"
            >
              {copiedId === activeFile.id ? (
                <>
                  <Check className="w-3.5 h-3.5 text-emerald-600" />
                  <span>Copied</span>
                </>
              ) : (
                <>
                  <Copy className="w-3.5 h-3.5" />
                  <span>Copy File</span>
                </>
              )}
            </button>
            <button
              type="button"
              onClick={handleDownloadFile}
              className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 transition-colors whitespace-nowrap shrink-0 min-h-[40px]"
            >
              <Download className="w-3.5 h-3.5" />
              <span>Download</span>
            </button>
          </div>
        </div>

        <div className="overflow-x-auto bg-slate-950 text-slate-100">
          <table className="w-full border-collapse text-xs leading-6 font-mono">
            <tbody>
              {lines.map((line, index) => (
                <tr key={index} className="hover:bg-slate-900/70">
                  <td
                    className="select-none text-right pr-4 pl-4 py-0 text-slate-500 tabular-nums w-12 align-top border-r border-slate-800/80"
                    aria-hidden="true"
                  >
                    {index + 1}
                  </td>
                  <td className="pl-4 pr-6 py-0 whitespace-pre text-slate-100">
                    {line || ' '}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
