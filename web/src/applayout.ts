// Layout per app (hold menu): Auto lets the phone decide (React Native apps
// need the phone's density); Phone or Tablet override it. No DOM here.

export type LayoutMode = 'auto' | 'phone' | 'tablet';
/** Only overrides are kept: an app not listed is Auto. */
export type AppLayouts = Record<string, 'phone' | 'tablet'>;

export const LAYOUTS_KEY = 'tslink.appLayouts';
export const MAX_LAYOUTS = 64;

export function parseLayouts(raw: string | null): AppLayouts {
  let v: unknown;
  try { v = JSON.parse(raw || '{}'); } catch { return {}; }
  if (!v || typeof v !== 'object' || Array.isArray(v)) return {};
  const out: AppLayouts = {};
  for (const [pkg, mode] of Object.entries(v)) {
    if (Object.keys(out).length === MAX_LAYOUTS) break;
    if (mode === 'phone' || mode === 'tablet') out[pkg] = mode;
  }
  return out;
}

export const nextLayout = (m: LayoutMode): LayoutMode => (m === 'auto' ? 'phone' : m === 'phone' ? 'tablet' : 'auto');

export function withLayout(all: AppLayouts, pkg: string, mode: LayoutMode): AppLayouts {
  const out = { ...all };
  if (mode === 'auto') delete out[pkg];
  else if (pkg in out || Object.keys(out).length < MAX_LAYOUTS) out[pkg] = mode;
  return out;
}

export const layoutLabel = (m: LayoutMode) => `Layout: ${m === 'auto' ? 'Auto' : m === 'phone' ? 'Phone' : 'Tablet'}`;

/** The override took (the list wasn't full): `after` is the result of withLayout. */
export const layoutSaved = (after: AppLayouts, pkg: string, mode: LayoutMode) => mode === 'auto' || after[pkg] === mode;
