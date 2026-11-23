import { describe, expect, it } from 'vitest';
import { MAX_SIZES, nextSize, parseSizes, sizeLabel, withSize, type AppSizes } from './appsize';

describe('app sizes', () => {
  it('keeps only valid overrides from storage', () => {
    expect(parseSizes('{"a.b":"compact","c.d":"normal","e.f":"phone","g.h":1}')).toEqual({ 'a.b': 'compact' });
    expect(parseSizes('nope')).toEqual({});
    expect(parseSizes(null)).toEqual({});
    expect(parseSizes('[1]')).toEqual({});
  });

  it('toggles Normal and Compact', () => {
    expect(nextSize('normal')).toBe('compact');
    expect(nextSize('compact')).toBe('normal');
  });

  it('stores overrides; Normal removes one', () => {
    expect(withSize({}, 'a.b', 'compact')).toEqual({ 'a.b': 'compact' });
    expect(withSize({ 'a.b': 'compact' }, 'a.b', 'normal')).toEqual({});
  });

  it('refuses a new app when full', () => {
    let m: AppSizes = {};
    for (let i = 0; i < MAX_SIZES; i++) m = withSize(m, `a.b${i}`, 'compact')!;
    expect(Object.keys(m).length).toBe(MAX_SIZES);
    expect(withSize(m, 'a.new', 'compact')).toBeNull();
    expect(withSize(m, 'a.b0', 'compact')).toEqual(m);
    expect(withSize(m, 'a.new', 'normal')).toEqual(m);
  });

  it('labels the menu', () => {
    expect(sizeLabel('normal')).toBe('Size: Normal');
    expect(sizeLabel('compact')).toBe('Size: Compact');
  });
});
