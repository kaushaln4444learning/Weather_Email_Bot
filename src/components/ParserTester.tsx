import { useMemo, useState } from 'react';
import { ArrowRight, RotateCcw } from 'lucide-react';
import { traceEmailPipeline } from '../utils/ruleBasedParser';

interface PresetExample {
  label: string;
  subject: string;
  body: string;
}

const PRESETS: PresetExample[] = [
  {
    label: 'Bare City',
    subject: 'Find weather Details',
    body: 'Lucknow',
  },
  {
    label: 'Key-Value Line',
    subject: 'find weather details',
    body: 'Hello,\n\nCity: Lucknow\n\nThanks,\nRohan',
  },
  {
    label: 'Question (City)',
    subject: 'Find weather Details',
    body: 'Hi team,\nwhat is temperature of Lucknow.\nBest regards,\nAsha',
  },
  {
    label: 'Question (Country)',
    subject: 'Find weather Details',
    body: 'Good morning,\nWhat is temperature of India?\n\nSent from my iPhone',
  },
  {
    label: 'Reply Subject (Skipped)',
    subject: 'Re: Find weather Details',
    body: 'Tokyo',
  },
  {
    label: 'Unrecognized Body',
    subject: 'Find weather Details',
    body: 'Hello, can you check my account status please?',
  },
];

export function ParserTester() {
  const [subject, setSubject] = useState<string>(PRESETS[3].subject);
  const [body, setBody] = useState<string>(PRESETS[3].body);

  const trace = useMemo(() => traceEmailPipeline(subject, body), [subject, body]);

  return (
    <div className="space-y-6">
      <div className="bg-white border border-slate-200 rounded-xl p-5">
        <div className="flex flex-wrap items-center justify-between gap-4 pb-4 border-b border-slate-200">
          <div>
            <h2 className="text-base font-semibold text-slate-900">
              Email Pipeline &amp; RuleBasedLocationExtractor Verifier
            </h2>
            <p className="text-sm text-slate-600 mt-0.5">
              Test how the IMAP exact-subject filter, greeting/signature stripper, ISO capital mapper, and UTF-8 reply formatter process incoming messages.
            </p>
          </div>
          <button
            type="button"
            onClick={() => {
              setSubject(PRESETS[0].subject);
              setBody(PRESETS[0].body);
            }}
            className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-200 rounded-lg hover:bg-slate-50 transition-colors whitespace-nowrap shrink-0 min-h-[40px]"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>Reset</span>
          </button>
        </div>

        <div className="pt-4">
          <div className="text-xs font-medium text-slate-500 mb-2">Sample Inputs</div>
          <div className="flex flex-wrap gap-2">
            {PRESETS.map((preset) => (
              <button
                key={preset.label}
                type="button"
                onClick={() => {
                  setSubject(preset.subject);
                  setBody(preset.body);
                }}
                className="px-3 py-1.5 text-xs font-medium text-slate-700 bg-slate-100 hover:bg-slate-200 rounded-lg transition-colors whitespace-nowrap shrink-0 min-h-[36px]"
              >
                {preset.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4">
          <h3 className="text-sm font-semibold text-slate-900">Incoming Gmail Message</h3>

          <div>
            <label htmlFor="email-subject" className="block text-xs font-medium text-slate-600 mb-1.5">
              Subject Header
            </label>
            <input
              id="email-subject"
              type="text"
              value={subject}
              onChange={(e) => setSubject(e.target.value)}
              className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg text-slate-900 font-mono focus:outline-none focus:ring-2 focus:ring-blue-600/20 focus:border-blue-600"
            />
          </div>

          <div>
            <label htmlFor="email-body" className="block text-xs font-medium text-slate-600 mb-1.5">
              Plain-Text Body (Extracted from MIME Parts)
            </label>
            <textarea
              id="email-body"
              rows={7}
              value={body}
              onChange={(e) => setBody(e.target.value)}
              className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg text-slate-900 font-mono focus:outline-none focus:ring-2 focus:ring-blue-600/20 focus:border-blue-600"
            />
          </div>

          <div className="pt-2 border-t border-slate-200 space-y-2.5 text-sm">
            <div className="flex items-center justify-between gap-4">
              <span className="text-slate-600">JavaMail SubjectTerm (substring)</span>
              <span className={`font-medium ${trace.subjectMatchesImapSubstring ? 'text-emerald-700' : 'text-slate-500'}`}>
                {trace.subjectMatchesImapSubstring ? 'Matched' : 'Not matched'}
              </span>
            </div>
            <div className="flex items-center justify-between gap-4">
              <span className="text-slate-600">IntegrationFlow Exact Filter</span>
              <span className={`font-medium ${trace.subjectMatchesExactFilter ? 'text-emerald-700' : 'text-red-700'}`}>
                {trace.subjectMatchesExactFilter ? 'Accepted (Exact match)' : 'Discarded (Not exact)'}
              </span>
            </div>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-5">
          <h3 className="text-sm font-semibold text-slate-900">Extraction &amp; Reply Output</h3>

          <div>
            <div className="text-xs font-medium text-slate-500 mb-1.5">
              ParsedQuery Record
            </div>
            {trace.subjectMatchesExactFilter && trace.parsedQuery ? (
              <div className="bg-slate-50 border border-slate-200 rounded-lg p-3.5 text-xs font-mono space-y-1.5 text-slate-800">
                <div>
                  <span className="text-slate-500">apiQuery:</span>{' '}
                  <span className="font-medium text-blue-700">"{trace.parsedQuery.apiQuery}"</span>
                </div>
                <div>
                  <span className="text-slate-500">isCountry:</span>{' '}
                  <span className="font-medium">{String(trace.parsedQuery.isCountry)}</span>
                </div>
                <div>
                  <span className="text-slate-500">displayName:</span>{' '}
                  <span className="font-medium">"{trace.parsedQuery.displayName}"</span>
                </div>
                <div>
                  <span className="text-slate-500">strategy:</span>{' '}
                  <span>{trace.parsedQuery.matchedStrategy}</span>
                </div>
              </div>
            ) : (
              <div className="bg-slate-50 border border-slate-200 rounded-lg p-3.5 text-sm text-slate-600">
                {trace.subjectMatchesExactFilter
                  ? 'Optional.empty() — no valid city or country found; polite clarification fallback selected.'
                  : 'Skipped before extraction — non-matching subject will not be marked SEEN.'}
              </div>
            )}
          </div>

          {trace.subjectMatchesExactFilter && trace.geocodeEndpoint && trace.weatherEndpointTemplate && (
            <div>
              <div className="text-xs font-medium text-slate-500 mb-1.5">
                OpenWeatherMap Two-Step Lookup
              </div>
              <div className="bg-slate-50 border border-slate-200 rounded-lg p-3.5 text-xs font-mono space-y-2 text-slate-700 break-all">
                <div className="flex items-start gap-2">
                  <span className="text-slate-500 shrink-0">1.</span>
                  <span>{trace.geocodeEndpoint}</span>
                </div>
                <div className="flex items-start gap-2">
                  <ArrowRight className="w-3.5 h-3.5 text-slate-400 shrink-0 mt-0.5" />
                  <span>{trace.weatherEndpointTemplate}</span>
                </div>
              </div>
            </div>
          )}

          <div>
            <div className="flex items-center justify-between gap-4 mb-1.5">
              <span className="text-xs font-medium text-slate-500">UTF-8 Reply Preview</span>
              <span className="text-xs font-mono text-slate-600 truncate">
                Subject: {trace.replySubject}
              </span>
            </div>
            <pre className="bg-slate-950 text-slate-100 rounded-lg p-4 text-xs font-mono leading-relaxed overflow-x-auto whitespace-pre-wrap">
              {trace.replyPreview}
            </pre>
          </div>
        </div>
      </div>
    </div>
  );
}
