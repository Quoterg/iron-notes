import { t } from '../lib/i18n';
import type { View } from '../state';

/** The personal-record mark. */
export function Trophy() {
  return (
    <svg class="trophy" viewBox="0 0 24 24" role="img" aria-label={t('record')}>
      <title>{t('record')}</title>
      <path
        fill="currentColor"
        d="M7 3h10v2h3v3a4 4 0 0 1-4 4h-.3A5 5 0 0 1 13 14.9V18h3v3H8v-3h3v-3.1A5 5 0 0 1 8.3 12H8a4 4 0 0 1-4-4V5h3V3zm0 4H6v1a2 2 0 0 0 1 1.7V7zm10 0v2.7A2 2 0 0 0 18 8V7h-1z"
      />
    </svg>
  );
}

// Line icons for the tabs, as Iron Log's (24×24, drawn with currentColor).
const TAB_PATHS: Record<View, string> = {
  log: 'M6.5 4h11A1.5 1.5 0 0 1 19 5.5v13a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 5 18.5v-13A1.5 1.5 0 0 1 6.5 4ZM8.5 9h7M8.5 13h7M8.5 16.5h4',
  calendar: 'M6.5 6h11A1.5 1.5 0 0 1 19 7.5v11a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 5 18.5v-11A1.5 1.5 0 0 1 6.5 6ZM5 10.5h14M9 4v3.5M15 4v3.5',
  routines: 'M7 7v10M4 9.5v5M17 7v10M20 9.5v5M7 12h10',
  body: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2ZM8 11a4.5 4.5 0 0 1 8 0ZM12 11l1.2-2',
  settings: 'M4 7h9M18.5 7H20M4 17h1.5M11 17h9M18.4 7a2.6 2.6 0 1 1-5.2 0 2.6 2.6 0 0 1 5.2 0ZM10.8 17a2.6 2.6 0 1 1-5.2 0 2.6 2.6 0 0 1 5.2 0Z',
};

export function TabIcon({ tab }: { tab: View }) {
  return (
    <span class="tab-icon">
      <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d={TAB_PATHS[tab]} />
      </svg>
    </span>
  );
}

export function Dot({ color }: { color?: string }) {
  return <span class="dot" style={{ background: color ?? '#888' }} aria-hidden="true" />;
}
