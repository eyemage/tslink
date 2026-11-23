import { describe, expect, it } from 'vitest';
import { layoutLabel, MAX_LAYOUTS, nextLayout, parseLayouts, withLayout } from './applayout';
import type { AppLayouts } from './applayout';

describe('app layouts', () => {
  it('keeps only valid overrides from storage', () => {
    expect(parseLayouts('{"a.b":"phone","c.d":"tablet","e.f":"auto","g.h":1}')).toEqual({ 'a.b': 'phone', 'c.d': 'tablet' });
    expect(parseLayouts('nope')).toEqual({});
    expect(parseLayouts(null)).toEqual({});
    expect(parseLayouts('[1]')).toEqual({});
  });

  it('cycles Auto, Phone, Tablet', () => {
    expect(nextLayout('auto')).toBe('phone');
    expect(nextLayout('phone')).toBe('tablet');
    expect(nextLayout('tablet')).toBe('auto');
  });

  it('stores overrides; Auto removes one', () => {
    expect(withLayout({}, 'a.b', 'phone')).toEqual({ 'a.b': 'phone' });
    expect(withLayout({ 'a.b': 'phone' }, 'a.b', 'auto')).toEqual({});
  });

  it('stays under the cap', () => {
    let m: AppLayouts = {};
    for (let i = 0; i < MAX_LAYOUTS; i++) m = withLayout(m, `a.b${i}`, 'phone')!;
    expect(Object.keys(m).length).toBe(MAX_LAYOUTS);
    expect(withLayout(m, 'a.new', 'phone')).toBeNull();
    expect(withLayout(m, 'a.b0', 'tablet')?.['a.b0']).toBe('tablet');
    expect(withLayout(m, 'a.new', 'auto')).toEqual(m);
  });

  it('labels the menu', () => {
    expect(layoutLabel('auto')).toBe('Layout: Auto');
    expect(layoutLabel('phone')).toBe('Layout: Phone');
    expect(layoutLabel('tablet')).toBe('Layout: Tablet');
  });
});
