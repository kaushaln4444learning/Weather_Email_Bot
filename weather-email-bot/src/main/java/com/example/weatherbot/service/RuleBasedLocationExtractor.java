package com.example.weatherbot.service;

import com.example.weatherbot.model.ParsedQuery;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Default zero-AI location extractor combining line/greeting/signature normalization,
 * key-value &amp; natural-language regex patterns, {@link Locale#getISOCountries()} lookup,
 * and country-to-capital resolution.
 */
@Service
@Profile("!ai")
public class RuleBasedLocationExtractor implements LocationExtractor {

    private static final Pattern KEY_VALUE_PATTERN = Pattern.compile(
            "(?im)^\\s*(?:city|location|place|country|town|region|area|destination)\\s*[:=\\-]\\s*(.+?)\\s*$"
    );

    private static final Pattern NATURAL_LANGUAGE_PATTERN = Pattern.compile(
            "(?i)(?:what(?:'s|\\s+is|\\s+are)|how(?:'s|\\s+is)|tell\\s+me|check|find|get|give\\s+me|show\\s+me|send\\s+me)?"
                    + "\\s*(?:the\\s+)?(?:current\\s+|live\\s+|today(?:'s)?\\s+)?"
                    + "(?:weather|temperature|temp|forecast|climate|conditions?|humidity|wind)"
                    + "(?:\\s+(?:report|details|info|information|update))?"
                    + "\\s+(?:of|for|in|at|around|near)\\s+([^\\n\\r?!.;]+)"
    );

    private static final Pattern LEADING_GREETING_LINE = Pattern.compile(
            "(?i)^(?:hi|hello|hey|greetings|dear\\s+[^,\\n!]+|good\\s+(?:morning|afternoon|evening|day))(?:\\s+[^,\\n!]{1,30})?[,!.:\\s]*$"
    );

    private static final Pattern INLINE_GREETING_PREFIX = Pattern.compile(
            "(?i)^(?:hi|hello|hey|good\\s+(?:morning|afternoon|evening))\\b[,!.:\\s-]*"
    );

    private static final Pattern SIGNATURE_LINE = Pattern.compile(
            "(?i)^(?:--+|___|thanks(?:\\s+a\\s+lot|\\s+in\\s+advance)?|thank\\s+you|regards|best\\s+regards|kind\\s+regards|warm\\s+regards|warmly|sincerely|cheers|sent\\s+from\\s+my\\s+.*|on\\s+.+wrote:)\\b.*$"
    );

    private static final Pattern POLITE_PREFIX = Pattern.compile(
            "(?i)^(?:could\\s+you\\s+|can\\s+you\\s+|would\\s+you\\s+|please\\s+|kindly\\s+|pls\\s+)+"
    );

    private static final Pattern TRAILING_NOISE = Pattern.compile(
            "(?i)(?:\\s+(?:please|pls|today|tomorrow|now|right\\s+now|currently|thank\\s+you|thanks))+$"
    );

    private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[?.!,;:\"'\\s]+$");
    private static final Pattern LEADING_PUNCTUATION = Pattern.compile("^[?.!,;:\"'\\s]+");

    private static final Map<String, String> COUNTRY_NAME_TO_ISO = buildCountryNameMap();
    private static final Map<String, String> ISO_TO_CAPITAL = buildCapitalMap();

    @Override
    public Optional<ParsedQuery> extract(String emailBody) {
        if (emailBody == null || emailBody.isBlank()) {
            return Optional.empty();
        }

        String cleanedBody = stripGreetingsAndSignatures(emailBody);
        if (cleanedBody.isBlank()) {
            return Optional.empty();
        }

        // 1. Key-value lines such as "City: Lucknow" or "Country: India"
        Matcher kvMatcher = KEY_VALUE_PATTERN.matcher(cleanedBody);
        if (kvMatcher.find()) {
            Optional<ParsedQuery> parsed = resolveCandidate(kvMatcher.group(1));
            if (parsed.isPresent()) {
                return parsed;
            }
        }

        // 2. Natural-language questions such as "what is temperature of Lucknow."
        Matcher nlMatcher = NATURAL_LANGUAGE_PATTERN.matcher(cleanedBody);
        if (nlMatcher.find()) {
            Optional<ParsedQuery> parsed = resolveCandidate(nlMatcher.group(1));
            if (parsed.isPresent()) {
                return parsed;
            }
        }

        // 3. Fallback: evaluate remaining non-empty lines as bare city/country names
        for (String line : cleanedBody.split("\\R")) {
            String candidateLine = POLITE_PREFIX.matcher(line.trim()).replaceFirst("");
            Optional<ParsedQuery> parsed = resolveCandidate(candidateLine);
            if (parsed.isPresent()) {
                return parsed;
            }
        }

        return Optional.empty();
    }

    private String stripGreetingsAndSignatures(String rawBody) {
        String normalized = rawBody.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n");
        List<String> kept = new ArrayList<>();

        boolean pastLeadingGreetings = false;
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                if (pastLeadingGreetings) {
                    kept.add("");
                }
                continue;
            }
            if (line.startsWith(">")) {
                break;
            }
            if (SIGNATURE_LINE.matcher(line).matches()) {
                break;
            }
            if (!pastLeadingGreetings && LEADING_GREETING_LINE.matcher(line).matches()) {
                continue;
            }
            if (!pastLeadingGreetings) {
                line = INLINE_GREETING_PREFIX.matcher(line).replaceFirst("").trim();
                if (line.isEmpty()) {
                    continue;
                }
                pastLeadingGreetings = true;
            }
            kept.add(line);
        }

        return String.join("\n", kept).trim();
    }

    private Optional<ParsedQuery> resolveCandidate(String rawCandidate) {
        if (rawCandidate == null || rawCandidate.isBlank()) {
            return Optional.empty();
        }

        String candidate = sanitizeCandidate(rawCandidate);
        if (candidate.isBlank() || candidate.length() > 100) {
            return Optional.empty();
        }

        // Strip trailing "India?" or "Lucknow, IN"
        String normalizedKey = candidate.toLowerCase(Locale.ENGLISH);

        // Check exact country name match (e.g., "India", "United Kingdom", "Japan")
        String isoFromCountry = COUNTRY_NAME_TO_ISO.get(normalizedKey);
        if (isoFromCountry != null) {
            String capital = ISO_TO_CAPITAL.get(isoFromCountry);
            String canonicalCountryName = resolveCanonicalCountryName(isoFromCountry, candidate);
            if (capital != null && !capital.isBlank()) {
                return Optional.of(new ParsedQuery(capital + "," + isoFromCountry, true, canonicalCountryName));
            }
            return Optional.of(new ParsedQuery(canonicalCountryName, true, canonicalCountryName));
        }

        // Check "City, Country" or "City, ISO" format (e.g., "London, UK" or "Paris, France")
        int commaIdx = candidate.indexOf(',');
        if (commaIdx > 0 && commaIdx < candidate.length() - 1) {
            String cityPart = sanitizeCandidate(candidate.substring(0, commaIdx));
            String countryPart = sanitizeCandidate(candidate.substring(commaIdx + 1));
            if (!cityPart.isBlank() && !countryPart.isBlank()) {
                String iso = resolveCountryCode(countryPart);
                if (iso != null) {
                    return Optional.of(new ParsedQuery(cityPart + "," + iso, false, cityPart + ", " + countryPart));
                }
                return Optional.of(new ParsedQuery(cityPart + "," + countryPart, false, cityPart + ", " + countryPart));
            }
        }

        // Reject obvious non-location chatter if there are too many words
        String[] words = candidate.split("\\s+");
        if (words.length > 5) {
            return Optional.empty();
        }

        return Optional.of(new ParsedQuery(candidate, false, candidate));
    }

    private String sanitizeCandidate(String value) {
        String result = value.trim();
        result = LEADING_PUNCTUATION.matcher(result).replaceFirst("");
        result = TRAILING_PUNCTUATION.matcher(result).replaceFirst("");
        result = TRAILING_NOISE.matcher(result).replaceFirst("");
        result = TRAILING_PUNCTUATION.matcher(result).replaceFirst("");
        return result.replaceAll("\\s{2,}", " ").trim();
    }

    private String resolveCountryCode(String countryPart) {
        String trimmed = countryPart.trim();
        if (trimmed.length() == 2) {
            String upper = trimmed.toUpperCase(Locale.ENGLISH);
            if ("UK".equals(upper)) {
                return "GB";
            }
            if (ISO_TO_CAPITAL.containsKey(upper)) {
                return upper;
            }
        }
        return COUNTRY_NAME_TO_ISO.get(trimmed.toLowerCase(Locale.ENGLISH));
    }

    private String resolveCanonicalCountryName(String isoCode, String fallback) {
        String display = Locale.of("", isoCode).getDisplayCountry(Locale.ENGLISH);
        return (display != null && !display.isBlank()) ? display : fallback;
    }

    private static Map<String, String> buildCountryNameMap() {
        Map<String, String> map = new HashMap<>();
        for (String iso : Locale.getISOCountries()) {
            String englishName = Locale.of("", iso).getDisplayCountry(Locale.ENGLISH);
            if (englishName != null && !englishName.isBlank()) {
                map.put(englishName.toLowerCase(Locale.ENGLISH), iso);
            }
        }
        // Common aliases & abbreviations
        map.put("usa", "US");
        map.put("u.s.a.", "US");
        map.put("u.s.", "US");
        map.put("us", "US");
        map.put("united states of america", "US");
        map.put("america", "US");
        map.put("uk", "GB");
        map.put("u.k.", "GB");
        map.put("britain", "GB");
        map.put("great britain", "GB");
        map.put("england", "GB");
        map.put("uae", "AE");
        map.put("south korea", "KR");
        map.put("north korea", "KP");
        map.put("russia", "RU");
        map.put("vietnam", "VN");
        map.put("czech republic", "CZ");
        map.put("turkey", "TR");
        map.put("turkiye", "TR");
        map.put("iran", "IR");
        map.put("syria", "SY");
        map.put("taiwan", "TW");
        map.put("tanzania", "TZ");
        map.put("bolivia", "BO");
        map.put("venezuela", "VE");
        map.put("moldova", "MD");
        map.put("laos", "LA");
        map.put("brunei", "BN");
        map.put("ivory coast", "CI");
        map.put("holland", "NL");
        map.put("the netherlands", "NL");
        return Map.copyOf(map);
    }

    private static Map<String, String> buildCapitalMap() {
        Map<String, String> capitals = new HashMap<>();
        capitals.put("AF", "Kabul");
        capitals.put("AL", "Tirana");
        capitals.put("DZ", "Algiers");
        capitals.put("AD", "Andorra la Vella");
        capitals.put("AO", "Luanda");
        capitals.put("AG", "Saint John's");
        capitals.put("AR", "Buenos Aires");
        capitals.put("AM", "Yerevan");
        capitals.put("AU", "Canberra");
        capitals.put("AT", "Vienna");
        capitals.put("AZ", "Baku");
        capitals.put("BS", "Nassau");
        capitals.put("BH", "Manama");
        capitals.put("BD", "Dhaka");
        capitals.put("BB", "Bridgetown");
        capitals.put("BY", "Minsk");
        capitals.put("BE", "Brussels");
        capitals.put("BZ", "Belmopan");
        capitals.put("BJ", "Porto-Novo");
        capitals.put("BT", "Thimphu");
        capitals.put("BO", "La Paz");
        capitals.put("BA", "Sarajevo");
        capitals.put("BW", "Gaborone");
        capitals.put("BR", "Brasilia");
        capitals.put("BN", "Bandar Seri Begawan");
        capitals.put("BG", "Sofia");
        capitals.put("BF", "Ouagadougou");
        capitals.put("BI", "Gitega");
        capitals.put("CV", "Praia");
        capitals.put("KH", "Phnom Penh");
        capitals.put("CM", "Yaounde");
        capitals.put("CA", "Ottawa");
        capitals.put("CF", "Bangui");
        capitals.put("TD", "N'Djamena");
        capitals.put("CL", "Santiago");
        capitals.put("CN", "Beijing");
        capitals.put("CO", "Bogota");
        capitals.put("KM", "Moroni");
        capitals.put("CG", "Brazzaville");
        capitals.put("CD", "Kinshasa");
        capitals.put("CR", "San Jose");
        capitals.put("CI", "Yamoussoukro");
        capitals.put("HR", "Zagreb");
        capitals.put("CU", "Havana");
        capitals.put("CY", "Nicosia");
        capitals.put("CZ", "Prague");
        capitals.put("DK", "Copenhagen");
        capitals.put("DJ", "Djibouti");
        capitals.put("DM", "Roseau");
        capitals.put("DO", "Santo Domingo");
        capitals.put("EC", "Quito");
        capitals.put("EG", "Cairo");
        capitals.put("SV", "San Salvador");
        capitals.put("GQ", "Malabo");
        capitals.put("ER", "Asmara");
        capitals.put("EE", "Tallinn");
        capitals.put("SZ", "Mbabane");
        capitals.put("ET", "Addis Ababa");
        capitals.put("FJ", "Suva");
        capitals.put("FI", "Helsinki");
        capitals.put("FR", "Paris");
        capitals.put("GA", "Libreville");
        capitals.put("GM", "Banjul");
        capitals.put("GE", "Tbilisi");
        capitals.put("DE", "Berlin");
        capitals.put("GH", "Accra");
        capitals.put("GR", "Athens");
        capitals.put("GD", "Saint George's");
        capitals.put("GT", "Guatemala City");
        capitals.put("GN", "Conakry");
        capitals.put("GW", "Bissau");
        capitals.put("GY", "Georgetown");
        capitals.put("HT", "Port-au-Prince");
        capitals.put("HN", "Tegucigalpa");
        capitals.put("HK", "Hong Kong");
        capitals.put("HU", "Budapest");
        capitals.put("IS", "Reykjavik");
        capitals.put("IN", "New Delhi");
        capitals.put("ID", "Jakarta");
        capitals.put("IR", "Tehran");
        capitals.put("IQ", "Baghdad");
        capitals.put("IE", "Dublin");
        capitals.put("IL", "Jerusalem");
        capitals.put("IT", "Rome");
        capitals.put("JM", "Kingston");
        capitals.put("JP", "Tokyo");
        capitals.put("JO", "Amman");
        capitals.put("KZ", "Astana");
        capitals.put("KE", "Nairobi");
        capitals.put("KI", "Tarawa");
        capitals.put("KP", "Pyongyang");
        capitals.put("KR", "Seoul");
        capitals.put("KW", "Kuwait City");
        capitals.put("KG", "Bishkek");
        capitals.put("LA", "Vientiane");
        capitals.put("LV", "Riga");
        capitals.put("LB", "Beirut");
        capitals.put("LS", "Maseru");
        capitals.put("LR", "Monrovia");
        capitals.put("LY", "Tripoli");
        capitals.put("LI", "Vaduz");
        capitals.put("LT", "Vilnius");
        capitals.put("LU", "Luxembourg");
        capitals.put("MG", "Antananarivo");
        capitals.put("MW", "Lilongwe");
        capitals.put("MY", "Kuala Lumpur");
        capitals.put("MV", "Male");
        capitals.put("ML", "Bamako");
        capitals.put("MT", "Valletta");
        capitals.put("MH", "Majuro");
        capitals.put("MR", "Nouakchott");
        capitals.put("MU", "Port Louis");
        capitals.put("MX", "Mexico City");
        capitals.put("FM", "Palikir");
        capitals.put("MD", "Chisinau");
        capitals.put("MC", "Monaco");
        capitals.put("MN", "Ulaanbaatar");
        capitals.put("ME", "Podgorica");
        capitals.put("MA", "Rabat");
        capitals.put("MZ", "Maputo");
        capitals.put("MM", "Naypyidaw");
        capitals.put("NA", "Windhoek");
        capitals.put("NR", "Yaren");
        capitals.put("NP", "Kathmandu");
        capitals.put("NL", "Amsterdam");
        capitals.put("NZ", "Wellington");
        capitals.put("NI", "Managua");
        capitals.put("NE", "Niamey");
        capitals.put("NG", "Abuja");
        capitals.put("MK", "Skopje");
        capitals.put("NO", "Oslo");
        capitals.put("OM", "Muscat");
        capitals.put("PK", "Islamabad");
        capitals.put("PW", "Ngerulmud");
        capitals.put("PA", "Panama City");
        capitals.put("PG", "Port Moresby");
        capitals.put("PY", "Asuncion");
        capitals.put("PE", "Lima");
        capitals.put("PH", "Manila");
        capitals.put("PL", "Warsaw");
        capitals.put("PT", "Lisbon");
        capitals.put("QA", "Doha");
        capitals.put("RO", "Bucharest");
        capitals.put("RU", "Moscow");
        capitals.put("RW", "Kigali");
        capitals.put("KN", "Basseterre");
        capitals.put("LC", "Castries");
        capitals.put("VC", "Kingstown");
        capitals.put("WS", "Apia");
        capitals.put("SM", "San Marino");
        capitals.put("ST", "Sao Tome");
        capitals.put("SA", "Riyadh");
        capitals.put("SN", "Dakar");
        capitals.put("RS", "Belgrade");
        capitals.put("SC", "Victoria");
        capitals.put("SL", "Freetown");
        capitals.put("SG", "Singapore");
        capitals.put("SK", "Bratislava");
        capitals.put("SI", "Ljubljana");
        capitals.put("SB", "Honiara");
        capitals.put("SO", "Mogadishu");
        capitals.put("ZA", "Pretoria");
        capitals.put("SS", "Juba");
        capitals.put("ES", "Madrid");
        capitals.put("LK", "Colombo");
        capitals.put("SD", "Khartoum");
        capitals.put("SR", "Paramaribo");
        capitals.put("SE", "Stockholm");
        capitals.put("CH", "Bern");
        capitals.put("SY", "Damascus");
        capitals.put("TW", "Taipei");
        capitals.put("TJ", "Dushanbe");
        capitals.put("TZ", "Dodoma");
        capitals.put("TH", "Bangkok");
        capitals.put("TL", "Dili");
        capitals.put("TG", "Lome");
        capitals.put("TO", "Nuku'alofa");
        capitals.put("TT", "Port of Spain");
        capitals.put("TN", "Tunis");
        capitals.put("TR", "Ankara");
        capitals.put("TM", "Ashgabat");
        capitals.put("TV", "Funafuti");
        capitals.put("UG", "Kampala");
        capitals.put("UA", "Kyiv");
        capitals.put("AE", "Abu Dhabi");
        capitals.put("GB", "London");
        capitals.put("US", "Washington");
        capitals.put("UY", "Montevideo");
        capitals.put("UZ", "Tashkent");
        capitals.put("VU", "Port Vila");
        capitals.put("VA", "Vatican City");
        capitals.put("VE", "Caracas");
        capitals.put("VN", "Hanoi");
        capitals.put("YE", "Sana'a");
        capitals.put("ZM", "Lusaka");
        capitals.put("ZW", "Harare");
        return Map.copyOf(capitals);
    }
}
