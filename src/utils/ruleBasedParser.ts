export interface ParsedQueryResult {
  apiQuery: string;
  isCountry: boolean;
  displayName: string;
  matchedStrategy: 'Key-Value Pattern' | 'Natural-Language Pattern' | 'Bare Line Fallback';
}

export interface PipelineTrace {
  subjectMatchesImapSubstring: boolean;
  subjectMatchesExactFilter: boolean;
  cleanedBody: string;
  parsedQuery: ParsedQueryResult | null;
  geocodeEndpoint: string | null;
  weatherEndpointTemplate: string | null;
  replySubject: string;
  replyPreview: string;
}

const TARGET_SUBJECT = 'Find weather Details';

const COUNTRY_NAME_TO_ISO: Record<string, { iso: string; canonical: string }> = {
  afghanistan: { iso: 'AF', canonical: 'Afghanistan' },
  albania: { iso: 'AL', canonical: 'Albania' },
  algeria: { iso: 'DZ', canonical: 'Algeria' },
  argentina: { iso: 'AR', canonical: 'Argentina' },
  australia: { iso: 'AU', canonical: 'Australia' },
  austria: { iso: 'AT', canonical: 'Austria' },
  bangladesh: { iso: 'BD', canonical: 'Bangladesh' },
  belgium: { iso: 'BE', canonical: 'Belgium' },
  brazil: { iso: 'BR', canonical: 'Brazil' },
  canada: { iso: 'CA', canonical: 'Canada' },
  chile: { iso: 'CL', canonical: 'Chile' },
  china: { iso: 'CN', canonical: 'China' },
  colombia: { iso: 'CO', canonical: 'Colombia' },
  denmark: { iso: 'DK', canonical: 'Denmark' },
  egypt: { iso: 'EG', canonical: 'Egypt' },
  finland: { iso: 'FI', canonical: 'Finland' },
  france: { iso: 'FR', canonical: 'France' },
  germany: { iso: 'DE', canonical: 'Germany' },
  greece: { iso: 'GR', canonical: 'Greece' },
  india: { iso: 'IN', canonical: 'India' },
  indonesia: { iso: 'ID', canonical: 'Indonesia' },
  iran: { iso: 'IR', canonical: 'Iran' },
  iraq: { iso: 'IQ', canonical: 'Iraq' },
  ireland: { iso: 'IE', canonical: 'Ireland' },
  israel: { iso: 'IL', canonical: 'Israel' },
  italy: { iso: 'IT', canonical: 'Italy' },
  japan: { iso: 'JP', canonical: 'Japan' },
  kenya: { iso: 'KE', canonical: 'Kenya' },
  malaysia: { iso: 'MY', canonical: 'Malaysia' },
  mexico: { iso: 'MX', canonical: 'Mexico' },
  morocco: { iso: 'MA', canonical: 'Morocco' },
  nepal: { iso: 'NP', canonical: 'Nepal' },
  netherlands: { iso: 'NL', canonical: 'Netherlands' },
  'the netherlands': { iso: 'NL', canonical: 'Netherlands' },
  'new zealand': { iso: 'NZ', canonical: 'New Zealand' },
  nigeria: { iso: 'NG', canonical: 'Nigeria' },
  norway: { iso: 'NO', canonical: 'Norway' },
  pakistan: { iso: 'PK', canonical: 'Pakistan' },
  peru: { iso: 'PE', canonical: 'Peru' },
  philippines: { iso: 'PH', canonical: 'Philippines' },
  poland: { iso: 'PL', canonical: 'Poland' },
  portugal: { iso: 'PT', canonical: 'Portugal' },
  qatar: { iso: 'QA', canonical: 'Qatar' },
  russia: { iso: 'RU', canonical: 'Russia' },
  'saudi arabia': { iso: 'SA', canonical: 'Saudi Arabia' },
  singapore: { iso: 'SG', canonical: 'Singapore' },
  'south africa': { iso: 'ZA', canonical: 'South Africa' },
  'south korea': { iso: 'KR', canonical: 'South Korea' },
  spain: { iso: 'ES', canonical: 'Spain' },
  'sri lanka': { iso: 'LK', canonical: 'Sri Lanka' },
  sweden: { iso: 'SE', canonical: 'Sweden' },
  switzerland: { iso: 'CH', canonical: 'Switzerland' },
  taiwan: { iso: 'TW', canonical: 'Taiwan' },
  thailand: { iso: 'TH', canonical: 'Thailand' },
  turkey: { iso: 'TR', canonical: 'Turkey' },
  turkiye: { iso: 'TR', canonical: 'Türkiye' },
  uae: { iso: 'AE', canonical: 'United Arab Emirates' },
  'united arab emirates': { iso: 'AE', canonical: 'United Arab Emirates' },
  uk: { iso: 'GB', canonical: 'United Kingdom' },
  'u.k.': { iso: 'GB', canonical: 'United Kingdom' },
  'united kingdom': { iso: 'GB', canonical: 'United Kingdom' },
  england: { iso: 'GB', canonical: 'United Kingdom' },
  usa: { iso: 'US', canonical: 'United States' },
  'u.s.a.': { iso: 'US', canonical: 'United States' },
  us: { iso: 'US', canonical: 'United States' },
  'united states': { iso: 'US', canonical: 'United States' },
  'united states of america': { iso: 'US', canonical: 'United States' },
  vietnam: { iso: 'VN', canonical: 'Vietnam' },
};

const ISO_TO_CAPITAL: Record<string, string> = {
  AF: 'Kabul', AL: 'Tirana', DZ: 'Algiers', AR: 'Buenos Aires', AU: 'Canberra',
  AT: 'Vienna', BD: 'Dhaka', BE: 'Brussels', BR: 'Brasilia', CA: 'Ottawa',
  CL: 'Santiago', CN: 'Beijing', CO: 'Bogota', DK: 'Copenhagen', EG: 'Cairo',
  FI: 'Helsinki', FR: 'Paris', DE: 'Berlin', GR: 'Athens', IN: 'New Delhi',
  ID: 'Jakarta', IR: 'Tehran', IQ: 'Baghdad', IE: 'Dublin', IL: 'Jerusalem',
  IT: 'Rome', JP: 'Tokyo', KE: 'Nairobi', MY: 'Kuala Lumpur', MX: 'Mexico City',
  MA: 'Rabat', NP: 'Kathmandu', NL: 'Amsterdam', NZ: 'Wellington', NG: 'Abuja',
  NO: 'Oslo', PK: 'Islamabad', PE: 'Lima', PH: 'Manila', PL: 'Warsaw',
  PT: 'Lisbon', QA: 'Doha', RU: 'Moscow', SA: 'Riyadh', SG: 'Singapore',
  ZA: 'Pretoria', KR: 'Seoul', ES: 'Madrid', LK: 'Colombo', SE: 'Stockholm',
  CH: 'Bern', TW: 'Taipei', TH: 'Bangkok', TR: 'Ankara', AE: 'Abu Dhabi',
  GB: 'London', US: 'Washington', VN: 'Hanoi',
};

const KEY_VALUE_REGEX = /^(?:city|location|place|country|town|region|area|destination)\s*[:=-]\s*(.+?)\s*$/im;
const NATURAL_LANGUAGE_REGEX =
  /(?:what(?:'s|\s+is|\s+are)|how(?:'s|\s+is)|tell\s+me|check|find|get|give\s+me|show\s+me|send\s+me)?\s*(?:the\s+)?(?:current\s+|live\s+|today(?:'s)?\s+)?(?:weather|temperature|temp|forecast|climate|conditions?|humidity|wind)(?:\s+(?:report|details|info|information|update))?\s+(?:of|for|in|at|around|near)\s+([^\n\r?!.;]+)/i;

const LEADING_GREETING_LINE =
  /^(?:hi|hello|hey|greetings|dear\s+[^,\n!]+|good\s+(?:morning|afternoon|evening|day))(?:\s+[^,\n!]{1,30})?[,!.:\s]*$/i;
const INLINE_GREETING_PREFIX =
  /^(?:hi|hello|hey|good\s+(?:morning|afternoon|evening))\b[,!.:\s-]*/i;
const SIGNATURE_LINE =
  /^(?:--+|___|thanks(?:\s+a\s+lot|\s+in\s+advance)?|thank\s+you|regards|best\s+regards|kind\s+regards|warm\s+regards|warmly|sincerely|cheers|sent\s+from\s+my\s+.*|on\s+.+wrote:)\b.*$/i;
const POLITE_PREFIX = /^(?:could\s+you\s+|can\s+you\s+|would\s+you\s+|please\s+|kindly\s+|pls\s+)+/i;
const TRAILING_NOISE = /(?:\s+(?:please|pls|today|tomorrow|now|right\s+now|currently|thank\s+you|thanks))+$/i;

function sanitizeCandidate(value: string): string {
  return value
    .trim()
    .replace(/^[?.!,;:"'\s]+/, '')
    .replace(/[?.!,;:"'\s]+$/, '')
    .replace(TRAILING_NOISE, '')
    .replace(/[?.!,;:"'\s]+$/, '')
    .replace(/\s{2,}/g, ' ')
    .trim();
}

function stripGreetingsAndSignatures(rawBody: string): string {
  const lines = rawBody.replace(/\r\n/g, '\n').replace(/\r/g, '\n').split('\n');
  const kept: string[] = [];
  let pastLeadingGreetings = false;

  for (const rawLine of lines) {
    let line = rawLine.trim();
    if (!line) {
      if (pastLeadingGreetings) kept.push('');
      continue;
    }
    if (line.startsWith('>') || SIGNATURE_LINE.test(line)) {
      break;
    }
    if (!pastLeadingGreetings && LEADING_GREETING_LINE.test(line)) {
      continue;
    }
    if (!pastLeadingGreetings) {
      line = line.replace(INLINE_GREETING_PREFIX, '').trim();
      if (!line) continue;
      pastLeadingGreetings = true;
    }
    kept.push(line);
  }

  return kept.join('\n').trim();
}

function resolveCandidate(
  rawCandidate: string,
  matchedStrategy: ParsedQueryResult['matchedStrategy'],
): ParsedQueryResult | null {
  const candidate = sanitizeCandidate(rawCandidate);
  if (!candidate || candidate.length > 100) {
    return null;
  }

  const countryMatch = COUNTRY_NAME_TO_ISO[candidate.toLowerCase()];
  if (countryMatch) {
    const capital = ISO_TO_CAPITAL[countryMatch.iso];
    return {
      apiQuery: capital ? `${capital},${countryMatch.iso}` : countryMatch.canonical,
      isCountry: true,
      displayName: countryMatch.canonical,
      matchedStrategy,
    };
  }

  const commaIdx = candidate.indexOf(',');
  if (commaIdx > 0 && commaIdx < candidate.length - 1) {
    const cityPart = sanitizeCandidate(candidate.slice(0, commaIdx));
    const countryPart = sanitizeCandidate(candidate.slice(commaIdx + 1));
    if (cityPart && countryPart) {
      const upper = countryPart.toUpperCase();
      let iso: string | null = null;
      if (countryPart.length === 2) {
        iso = upper === 'UK' ? 'GB' : ISO_TO_CAPITAL[upper] ? upper : null;
      } else {
        iso = COUNTRY_NAME_TO_ISO[countryPart.toLowerCase()]?.iso ?? null;
      }
      return {
        apiQuery: `${cityPart},${iso ?? countryPart}`,
        isCountry: false,
        displayName: `${cityPart}, ${countryPart}`,
        matchedStrategy,
      };
    }
  }

  if (candidate.split(/\s+/).length > 5) {
    return null;
  }

  return {
    apiQuery: candidate,
    isCountry: false,
    displayName: candidate,
    matchedStrategy,
  };
}

export function traceEmailPipeline(subject: string, body: string): PipelineTrace {
  const trimmedSubject = subject.trim();
  const subjectMatchesImapSubstring = trimmedSubject.toLowerCase().includes(TARGET_SUBJECT.toLowerCase());
  const subjectMatchesExactFilter = trimmedSubject.toLowerCase() === TARGET_SUBJECT.toLowerCase();

  const cleanedBody = stripGreetingsAndSignatures(body);
  let parsedQuery: ParsedQueryResult | null = null;

  if (cleanedBody) {
    const kvMatch = cleanedBody.match(KEY_VALUE_REGEX);
    if (kvMatch?.[1]) {
      parsedQuery = resolveCandidate(kvMatch[1], 'Key-Value Pattern');
    }

    if (!parsedQuery) {
      const nlMatch = cleanedBody.match(NATURAL_LANGUAGE_REGEX);
      if (nlMatch?.[1]) {
        parsedQuery = resolveCandidate(nlMatch[1], 'Natural-Language Pattern');
      }
    }

    if (!parsedQuery) {
      for (const line of cleanedBody.split(/\r?\n/)) {
        const stripped = line.trim().replace(POLITE_PREFIX, '');
        const candidate = resolveCandidate(stripped, 'Bare Line Fallback');
        if (candidate) {
          parsedQuery = candidate;
          break;
        }
      }
    }
  }

  const geocodeEndpoint = parsedQuery
    ? `https://api.openweathermap.org/geo/1.0/direct?q=${encodeURIComponent(parsedQuery.apiQuery)}&limit=1&appid={OPENWEATHER_API_KEY}`
    : null;

  const weatherEndpointTemplate = parsedQuery
    ? 'https://api.openweathermap.org/data/2.5/weather?lat={lat}&lon={lon}&appid={OPENWEATHER_API_KEY}&units=metric'
    : null;

  const replySubject = trimmedSubject.toLowerCase().startsWith('re:')
    ? trimmedSubject
    : `Re: ${trimmedSubject || TARGET_SUBJECT}`;

  let replyPreview: string;
  if (!subjectMatchesExactFilter) {
    replyPreview = '[Message filtered out by IntegrationFlow — exact subject does not match "Find weather Details". IMAP folder closed without marking SEEN.]';
  } else if (!parsedQuery) {
    replyPreview = `Hello,

Thank you for your message. I could not identify a city or country name in your email.

Please reply with a city or country name (for example: "Lucknow", "City: Tokyo", or "What is temperature of India?") and I will send back the latest weather report.

Best regards,
Weather Notification Service`;
  } else {
    const heading = parsedQuery.isCountry
      ? `Weather Report for ${parsedQuery.displayName} (Capital: ${parsedQuery.apiQuery.replace(',', ', ')})`
      : `Weather Report for ${parsedQuery.displayName}`;

    replyPreview = `Hello,

Here is the current weather update you requested:

${heading}
${'-'.repeat(heading.length)}
Condition   : <weather[0].description from OpenWeatherMap>
Temperature : <main.temp> °C
Feels Like  : <main.feels_like> °C
Humidity    : <main.humidity>%
Pressure    : <main.pressure> hPa
Wind Speed  : <wind.speed * 3.6> km/h
Coordinates : <geo.lat>, <geo.lon>${
      parsedQuery.isCountry
        ? `\n\nNote: You requested weather for ${parsedQuery.displayName}, so conditions for its capital city (${parsedQuery.apiQuery.replace(',', ', ')}) are shown.`
        : ''
    }

Best regards,
Weather Notification Service`;
  }

  return {
    subjectMatchesImapSubstring,
    subjectMatchesExactFilter,
    cleanedBody,
    parsedQuery,
    geocodeEndpoint,
    weatherEndpointTemplate,
    replySubject,
    replyPreview,
  };
}
