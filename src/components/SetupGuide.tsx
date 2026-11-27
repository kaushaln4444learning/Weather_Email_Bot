import { useMemo, useState } from 'react';
import { Check, Copy, Download } from 'lucide-react';

export function SetupGuide() {
  const [gmailUsername, setGmailUsername] = useState<string>('weather.bot@gmail.com');
  const [pollDelayMs, setPollDelayMs] = useState<string>('15000');
  const [enableAiProfile, setEnableAiProfile] = useState<boolean>(false);
  const [copiedEnv, setCopiedEnv] = useState<boolean>(false);

  const encodedUsername = useMemo(() => encodeURIComponent(gmailUsername.trim()), [gmailUsername]);

  const dotEnvContent = useMemo(() => {
    const lines = [
      `GMAIL_USERNAME=${gmailUsername.trim() || 'your.bot@gmail.com'}`,
      `GMAIL_USERNAME_ENCODED=${encodedUsername || 'your.bot%40gmail.com'}`,
      `GMAIL_APP_PASSWORD=your16charapppassword`,
      `OPENWEATHER_API_KEY=your_openweathermap_api_key`,
      `IMAP_POLL_DELAY_MS=${pollDelayMs.trim() || '15000'}`,
    ];
    if (enableAiProfile) {
      lines.push(`OPENAI_API_KEY=your_openai_api_key`);
    }
    return lines.join('\n') + '\n';
  }, [gmailUsername, encodedUsername, pollDelayMs, enableAiProfile]);

  const mavenCommand = enableAiProfile
    ? 'mvn spring-boot:run -Dspring-boot.run.profiles=ai'
    : 'mvn spring-boot:run';

  const handleCopyEnv = async () => {
    await navigator.clipboard.writeText(dotEnvContent);
    setCopiedEnv(true);
    window.setTimeout(() => setCopiedEnv(false), 1800);
  };

  const handleDownloadDotEnv = () => {
    const blob = new Blob([dotEnvContent], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = '.env';
    anchor.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
      <section className="bg-white border border-slate-200 rounded-xl p-6 space-y-5">
        <div>
          <h2 className="text-base font-semibold text-slate-900">
            Running Locally on Your Machine
          </h2>
          <p className="text-sm text-slate-600 mt-1">
            Requires JDK 21 and Apache Maven 3.9+ (or IntelliJ IDEA / VS Code Java extension). Spring Boot automatically imports a <span className="font-mono text-xs text-slate-900">.env</span> file in the project root.
          </p>
        </div>

        <ol className="space-y-4 text-sm text-slate-700">
          <li className="pb-4 border-b border-slate-100">
            <div className="font-medium text-slate-900">01. Download &amp; Extract the Project ZIP</div>
            <p className="mt-1 text-slate-600">
              Click <span className="font-medium text-slate-900">Download Project ZIP</span> in the top bar and extract <span className="font-mono text-xs text-slate-900">weather-email-bot.zip</span> anywhere on Windows, macOS, or Linux.
            </p>
          </li>
          <li className="pb-4 border-b border-slate-100">
            <div className="font-medium text-slate-900">02. Generate a 16-Character Gmail App Password</div>
            <p className="mt-1 text-slate-600">
              Enable 2-Step Verification on your Google Account, open <span className="font-mono text-xs text-slate-900">myaccount.google.com/apppasswords</span>, create an app named <span className="font-medium text-slate-900">Weather Email Bot</span>, and ensure IMAP is enabled in Gmail settings.
            </p>
          </li>
          <li className="pb-4 border-b border-slate-100">
            <div className="font-medium text-slate-900">03. Place Your Local .env File in the Project Root</div>
            <p className="mt-1 text-slate-600">
              Download or copy the generated <span className="font-mono text-xs text-slate-900">.env</span> file into <span className="font-mono text-xs text-slate-900">weather-email-bot/.env</span> and fill in your App Password and OpenWeatherMap API key.
            </p>
          </li>
          <li>
            <div className="font-medium text-slate-900">04. Test &amp; Launch Locally</div>
            <p className="mt-1 text-slate-600">
              Run <span className="font-mono text-xs text-slate-900">mvn test</span> to verify parsing, MIME extraction, and weather formatting, then start the bot with <span className="font-mono text-xs text-slate-900">{mavenCommand}</span> or run <span className="font-mono text-xs text-slate-900">WeatherEmailBotApplication</span> from your IDE.
            </p>
          </li>
        </ol>
      </section>

      <section className="bg-white border border-slate-200 rounded-xl p-6 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-semibold text-slate-900">
              Local .env File Generator
            </h2>
            <p className="text-sm text-slate-600 mt-0.5">
              Auto-loaded by <span className="font-mono text-xs">application.yml</span> on startup across Windows, macOS, and Linux.
            </p>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleCopyEnv}
              className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-200 rounded-lg hover:bg-slate-50 transition-colors whitespace-nowrap shrink-0 min-h-[40px]"
            >
              {copiedEnv ? (
                <>
                  <Check className="w-3.5 h-3.5 text-emerald-600" />
                  <span>Copied</span>
                </>
              ) : (
                <>
                  <Copy className="w-3.5 h-3.5" />
                  <span>Copy .env</span>
                </>
              )}
            </button>
            <button
              type="button"
              onClick={handleDownloadDotEnv}
              className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-white bg-blue-700 rounded-lg hover:bg-blue-800 transition-colors whitespace-nowrap shrink-0 min-h-[40px]"
            >
              <Download className="w-3.5 h-3.5" />
              <span>Download .env</span>
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label htmlFor="gmail-input" className="block text-xs font-medium text-slate-600 mb-1.5">
              GMAIL_USERNAME
            </label>
            <input
              id="gmail-input"
              type="email"
              value={gmailUsername}
              onChange={(e) => setGmailUsername(e.target.value)}
              className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg text-slate-900 font-mono focus:outline-none focus:ring-2 focus:ring-blue-600/20 focus:border-blue-600"
            />
          </div>

          <div>
            <label htmlFor="poll-delay-input" className="block text-xs font-medium text-slate-600 mb-1.5">
              IMAP_POLL_DELAY_MS
            </label>
            <input
              id="poll-delay-input"
              type="number"
              min={5000}
              step={1000}
              value={pollDelayMs}
              onChange={(e) => setPollDelayMs(e.target.value)}
              className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg text-slate-900 font-mono tabular-nums focus:outline-none focus:ring-2 focus:ring-blue-600/20 focus:border-blue-600"
            />
          </div>
        </div>

        <div className="flex items-center justify-between gap-4 py-3 px-4 bg-slate-50 border border-slate-200 rounded-lg">
          <div>
            <div className="text-sm font-medium text-slate-900">Extractor Implementation</div>
            <div className="text-xs text-slate-500 mt-0.5">
              {enableAiProfile
                ? 'AiLocationExtractor (@Profile("ai") via Spring AI ChatClient)'
                : 'RuleBasedLocationExtractor (default zero-AI regex + ISO lookup)'}
            </div>
          </div>
          <div className="flex items-center gap-1 p-1 bg-slate-200/80 rounded-lg shrink-0">
            <button
              type="button"
              onClick={() => setEnableAiProfile(false)}
              className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                !enableAiProfile ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Rule-Based
            </button>
            <button
              type="button"
              onClick={() => setEnableAiProfile(true)}
              className={`px-3 py-1.5 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 ${
                enableAiProfile ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Spring AI
            </button>
          </div>
        </div>

        <div>
          <div className="text-xs font-medium text-slate-500 mb-1.5">
            weather-email-bot/.env
          </div>
          <pre className="bg-slate-950 text-slate-100 rounded-lg p-4 text-xs font-mono leading-6 overflow-x-auto">
            {dotEnvContent}
          </pre>
        </div>

        <div>
          <div className="text-xs font-medium text-slate-500 mb-1.5">
            Terminal Commands
          </div>
          <pre className="bg-slate-950 text-slate-100 rounded-lg p-4 text-xs font-mono leading-6 overflow-x-auto">
            {`cd weather-email-bot\nmvn test\n${mavenCommand}`}
          </pre>
        </div>
      </section>
    </div>
  );
}
