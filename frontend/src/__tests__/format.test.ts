import { describe, expect, it } from 'vitest';
import { compactINR, financialYearOf, formatDate, formatINR, greeting, initials, minutesToHM, parseDate, titleCase, toISODate } from '../lib/format';

describe('format helpers', () => {
  it('formats rupees in the Indian grouping', () => {
    expect(formatINR(128800)).toBe('₹1,28,800');
    expect(formatINR(1234.5, { precise: true })).toBe('₹1,234.50');
    expect(formatINR(null)).toBe('-');
    expect(formatINR('abc')).toBe('-');
  });

  it('parses ISO dates as local dates without a timezone shift', () => {
    const d = parseDate('2026-11-05');
    expect(d && [d.getFullYear(), d.getMonth(), d.getDate()]).toEqual([2026, 10, 5]);
    expect(parseDate(null)).toBeNull();
    expect(formatDate('2026-01-26', { day: '2-digit', month: 'short' })).toMatch(/26/);
  });

  it('converts minutes to hours and minutes', () => {
    expect(minutesToHM(535)).toBe('8h 55m');
    expect(minutesToHM(60)).toBe('1h 00m');
    expect(minutesToHM(null)).toBe('-');
    expect(minutesToHM(-5)).toBe('0h 00m');
  });

  it('builds initials and title case labels', () => {
    expect(initials('Priya Sharma')).toBe('PS');
    expect(initials('  madonna ')).toBe('M');
    expect(initials('')).toBe('?');
    expect(titleCase('IN_PROGRESS')).toBe('In Progress');
  });

  it('serialises dates as local YYYY-MM-DD', () => {
    expect(toISODate(new Date(2026, 0, 5))).toBe('2026-01-05');
  });

  it('derives the Indian financial year', () => {
    expect(financialYearOf(new Date(2026, 10, 5))).toBe('2026-27');
    expect(financialYearOf(new Date(2027, 1, 1))).toBe('2026-27');
    expect(financialYearOf(new Date(2026, 2, 31))).toBe('2025-26');
    expect(financialYearOf(new Date(2026, 3, 1))).toBe('2026-27');
    expect(financialYearOf(new Date(2099, 5, 1))).toBe('2099-00');
  });

  it('shortens chart labels', () => {
    expect(compactINR(2900000)).toBe('₹29L');
    expect(compactINR(0)).toBe('₹0');
  });

  it('greets by time of day', () => {
    expect(greeting(new Date(2026, 0, 1, 8))).toBe('Good morning');
    expect(greeting(new Date(2026, 0, 1, 13))).toBe('Good afternoon');
    expect(greeting(new Date(2026, 0, 1, 20))).toBe('Good evening');
  });
});
