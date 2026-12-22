import { describe, expect, it } from 'vitest';
import { isActive } from '../lib/router';

describe('isActive', () => {
  it('matches section roots exactly', () => {
    expect(isActive('/employee', '/employee', true)).toBe(true);
    expect(isActive('/employee/leave', '/employee', true)).toBe(false);
  });

  it('matches nested paths for non-exact links', () => {
    expect(isActive('/employee/leave', '/employee/leave')).toBe(true);
    expect(isActive('/employee/leave/history', '/employee/leave')).toBe(true);
    expect(isActive('/employee/leaves', '/employee/leave')).toBe(false);
  });

  it('ignores trailing slashes', () => {
    expect(isActive('/admin/', '/admin', true)).toBe(true);
  });
});
