// "Phone layout" per app (hold menu): Auto lets the phone decide (React Native
// apps need the phone's density); On/Off override it. No DOM here.

export type LayoutMode = 'auto' | 'on' | 'off';
/** Only overrides are kept: an app not listed is Auto. */
export type AppLayouts = Record<string, 'on' | 'off'>;

export const LAYOUTS_KEY = 'tslink.appLayouts';
export const MAX_LAYOUTS = 64;

export function parseLayouts(raw: string | null): AppLayouts {
  let v: unknown;
  try { v = JSON.parse(raw || '{}'); } catch { return {}; }
  if (!v || typeof v !== 'object' || Array.isArray(v)) return {};
  const out: AppLayouts = {};
  for (const [pkg, mode] of Object.entries(v)) {
    if (Object.keys(out).length === MAX_LAYOUTS) break;
    if (mode === 'on' || mode === 'off') out[pkg] = mode;
  }
  return out;
}

export const nextLayout = (m: LayoutMode): LayoutMode => (m === 'auto' ? 'on' : m === 'on' ? 'off' : 'auto');

export function withLayout(all: AppLayouts, pkg: string, mode: LayoutMode): AppLayouts {
  const out = { ...all };
  if (mode === 'auto') delete out[pkg];
  else if (pkg in out || Object.keys(out).length < MAX_LAYOUTS) out[pkg] = mode;
  return out;
}

export const layoutLabel = (m: LayoutMode) => `Phone layout: ${m === 'auto' ? 'Auto' : m === 'on' ? 'On' : 'Off'}`;
