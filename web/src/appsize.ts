// How much fits on the car display per app (hold menu): Normal by default,
// Compact for more room. The phone turns it into a logical size. No DOM here.

export type AppSize = 'normal' | 'compact';
/** Only overrides are kept: an app not listed is Normal. */
export type AppSizes = Record<string, 'compact'>;

export const SIZES_KEY = 'tslink.appSizes';
export const MAX_SIZES = 64;

export function parseSizes(raw: string | null): AppSizes {
  let v: unknown;
  try { v = JSON.parse(raw || '{}'); } catch { return {}; }
  if (!v || typeof v !== 'object' || Array.isArray(v)) return {};
  const out: AppSizes = {};
  for (const [pkg, size] of Object.entries(v)) {
    if (Object.keys(out).length === MAX_SIZES) break;
    if (size === 'compact') out[pkg] = size;
  }
  return out;
}

export const nextSize = (s: AppSize): AppSize => (s === 'normal' ? 'compact' : 'normal');

/** The overrides with [pkg] set; null if the list is full. */
export function withSize(all: AppSizes, pkg: string, size: AppSize): AppSizes | null {
  const out = { ...all };
  if (size === 'normal') delete out[pkg];
  else if (pkg in out || Object.keys(out).length < MAX_SIZES) out[pkg] = size;
  else return null;
  return out;
}

export const sizeLabel = (s: AppSize) => `Size: ${s === 'normal' ? 'Normal' : 'Compact'}`;
