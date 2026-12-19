const dateFmt = new Intl.DateTimeFormat('de-DE', { dateStyle: 'medium' });
const dateTimeFmt = new Intl.DateTimeFormat('de-DE', { dateStyle: 'medium', timeStyle: 'short' });
const numFmt = new Intl.NumberFormat('de-DE');

export function fmtDate(v: string | null | undefined): string {
  return v ? dateFmt.format(new Date(v)) : '–';
}
export function fmtDateTime(v: string | null | undefined): string {
  return v ? dateTimeFmt.format(new Date(v)) : '–';
}
export function fmtNum(v: number | null | undefined): string {
  return v === null || v === undefined ? '–' : numFmt.format(v);
}
export function fmtPct(v: number | null | undefined, digits = 0): string {
  return v === null || v === undefined ? '–' : `${(v * 100).toLocaleString('de-DE', { maximumFractionDigits: digits })} %`;
}
export function fmtMoney(v: number | null | undefined, currency = 'EUR'): string {
  if (v === null || v === undefined || isNaN(v)) return '–';
  try {
    return new Intl.NumberFormat('de-DE', { style: 'currency', currency }).format(v);
  } catch {
    return `${v.toFixed(2)} ${currency}`;
  }
}
export function fmtRelative(v: string | null | undefined): string {
  if (!v) return 'nie';
  const diff = Date.now() - new Date(v).getTime();
  const min = Math.round(diff / 60000);
  if (min < 1) return 'gerade eben';
  if (min < 60) return `vor ${min} Min.`;
  const h = Math.round(min / 60);
  if (h < 24) return `vor ${h} Std.`;
  const d = Math.round(h / 24);
  if (d < 60) return `vor ${d} Tag${d === 1 ? '' : 'en'}`;
  return fmtDate(v);
}
export function fmtSeconds(s: number | null | undefined): string {
  if (!s) return '–';
  const m = Math.floor(s / 60);
  const sec = s % 60;
  return m ? `${m} Min. ${sec ? sec + ' s' : ''}`.trim() : `${sec} s`;
}
export function userName(u: { firstname: string | null; lastname: string | null }): string {
  return [u.firstname, u.lastname].filter(Boolean).join(' ') || '–';
}
