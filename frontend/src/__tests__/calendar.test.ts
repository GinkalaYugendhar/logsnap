import { describe, expect, it } from 'vitest';
import { cellState, leaveDayCount, leaveMonthGrid } from '../lib/calendar';

type Cells = ReturnType<typeof leaveMonthGrid>;
const days = (cells: Cells) => cells.filter((c): c is NonNullable<Cells[number]> => c !== null);
const leave = (startDate: string, endDate: string, status = 'APPROVED', leaveType = 'CASUAL') => ({ startDate, endDate, status, leaveType });

describe('leaveMonthGrid layout', () => {
  it('pads with blanks so that weeks start on Monday (1 Nov 2026 is a Sunday)', () => {
    const cells = leaveMonthGrid(2026, 11);
    expect(cells).toHaveLength(6 + 30);
    expect(cells.slice(0, 6).every((c) => c === null)).toBe(true);
    expect(cells[6]?.iso).toBe('2026-11-01');
    expect(cells[6]?.weekend).toBe(true);
  });

  it('needs no padding when the month starts on a Monday (1 Feb 2027)', () => {
    const cells = leaveMonthGrid(2027, 2);
    expect(cells).toHaveLength(28);
    expect(cells[0]?.iso).toBe('2027-02-01');
    expect(cells[0]?.weekend).toBe(false);
  });
});

describe('leaveMonthGrid leave placement', () => {
  it('marks only working days inside an approved range (weekends are not charged)', () => {
    // Thu 5 Nov .. Tue 10 Nov 2026 includes Sat 7 and Sun 8
    const cells = leaveMonthGrid(2026, 11, [leave('2026-11-05', '2026-11-10')]);
    const marked = days(cells).filter((c) => c.leave).map((c) => c.day);
    expect(marked).toEqual([5, 6, 9, 10]);
    expect(leaveDayCount(cells)).toBe(4);
  });

  it('does not show leave on a company holiday, but does on an optional one', () => {
    const holidays = [{ date: '2026-11-09', name: 'Founders Day', optional: false }, { date: '2026-11-10', name: 'Optional', optional: true }];
    const cells = leaveMonthGrid(2026, 11, [leave('2026-11-05', '2026-11-10')], holidays);
    const marked = days(cells).filter((c) => c.leave).map((c) => c.day);
    expect(marked).toEqual([5, 6, 10]);
  });

  it('prefers an approved request over a pending one on the same day', () => {
    const cells = leaveMonthGrid(2026, 11, [leave('2026-11-10', '2026-11-10', 'PENDING', 'SICK'), leave('2026-11-10', '2026-11-10', 'APPROVED', 'CASUAL')]);
    const cell = days(cells).find((c) => c.day === 10);
    expect(cell?.leave?.status).toBe('APPROVED');
    expect(cell?.leave?.leaveType).toBe('CASUAL');
  });

  it('ignores rejected and cancelled requests', () => {
    const cells = leaveMonthGrid(2026, 11, [leave('2026-11-10', '2026-11-11', 'REJECTED'), leave('2026-11-12', '2026-11-12', 'CANCELLED')]);
    expect(leaveDayCount(cells)).toBe(0);
  });

  it('handles requests that start before or end after the month', () => {
    // Oct 29 - Nov 3: Sun 1 is a weekend -> 2, 3.   Nov 27 - Dec 2: Sat 28 / Sun 29 are weekend -> 27, 30.
    const cells = leaveMonthGrid(2026, 11, [leave('2026-10-29', '2026-11-03'), leave('2026-11-27', '2026-12-02')]);
    expect(days(cells).filter((c) => c.leave).map((c) => c.day)).toEqual([2, 3, 27, 30]);
  });

  it('accepts holiday dates that carry a time part', () => {
    const cells = leaveMonthGrid(2026, 11, [], [{ date: '2026-11-04T00:00:00', name: 'X', optional: false }]);
    expect(days(cells).find((c) => c.day === 4)?.holiday?.name).toBe('X');
  });
});

describe('cellState', () => {
  it('derives the CSS state with leave > holiday > weekend precedence', () => {
    const holidays = [{ date: '2026-11-09', name: 'H', optional: false }, { date: '2026-11-10', name: 'O', optional: true }];
    const cells = days(leaveMonthGrid(2026, 11, [leave('2026-11-04', '2026-11-04'), leave('2026-11-05', '2026-11-05', 'PENDING')], holidays));
    const state = (d: number) => cellState(cells.find((c) => c.day === d) ?? null);
    expect(state(4)).toBe('LEAVE_APPROVED');
    expect(state(5)).toBe('LEAVE_PENDING');
    expect(state(9)).toBe('HOLIDAY');
    expect(state(10)).toBe('');
    expect(state(7)).toBe('WEEKEND');
    expect(state(11)).toBe('');
    expect(cellState(null)).toBe('');
  });

  it('shows a company holiday on a weekend as a holiday', () => {
    const cells = days(leaveMonthGrid(2026, 11, [], [{ date: '2026-11-15', name: 'Sunday holiday', optional: false }]));
    expect(cellState(cells.find((c) => c.day === 15) ?? null)).toBe('HOLIDAY');
  });
});
