import { describe, expect, it } from 'vitest';
import { layoutLabel, MAX_LAYOUTS, nextLayout, parseLayouts, withLayout } from './applayout';

describe('app layouts', () => {
  it('keeps only valid overrides from storage', () => {
    expect(parseLayouts('{"a.b":"on","c.d":"off","e.f":"auto","g.h":1}')).toEqual({ 'a.b': 'on', 'c.d': 'off' });
    expect(parseLayouts('nope')).toEqual({});
    expect(parseLayouts(null)).toEqual({});
    expect(parseLayouts('[1]')).toEqual({});
  });

  it('cycles Auto, On, Off', () => {
    expect(nextLayout('auto')).toBe('on');
    expect(nextLayout('on')).toBe('off');
    expect(nextLayout('off')).toBe('auto');
  });

  it('stores overrides; Auto removes one', () => {
    expect(withLayout({}, 'a.b', 'on')).toEqual({ 'a.b': 'on' });
    expect(withLayout({ 'a.b': 'on' }, 'a.b', 'auto')).toEqual({});
  });

  it('stays under the cap', () => {
    let m = {};
    for (let i = 0; i < MAX_LAYOUTS + 5; i++) m = withLayout(m, `a.b${i}`, 'on');
    expect(Object.keys(m).length).toBe(MAX_LAYOUTS);
  });

  it('labels the menu', () => {
    expect(layoutLabel('auto')).toBe('Phone layout: Auto');
    expect(layoutLabel('on')).toBe('Phone layout: On');
    expect(layoutLabel('off')).toBe('Phone layout: Off');
  });
});
