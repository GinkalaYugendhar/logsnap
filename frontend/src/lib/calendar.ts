// Month grid for the leave calendar (pure, unit-tested).

import { toISODate } from './format';

export interface CalendarLeave { startDate: string; endDate: string; status: string; leaveType: string }
export interface CalendarHoliday { date: string; name: string; optional?: boolean }
export interface CalendarCell<L extends CalendarLeave = CalendarLeave> {
  iso: string;
  day: number;
  weekend: boolean;
  holiday: CalendarHoliday | null;
  leave: L | null;
}
export type CellState = 'LEAVE_APPROVED' | 'LEAVE_PENDING' | 'HOLIDAY' | 'WEEKEND' | '';

const isWeekend = (d: Date): boolean => d.getDay() === 0 || d.getDay() === 6;

/**
 * Builds the cells of a Monday-first month grid. `null` cells are the blanks before the 1st.
 *
 * A day shows a leave only when it is a counted working day: weekends and company holidays are not charged
 * against the balance (optional holidays are working days), mirroring the server's rules.
 * When an approved and a pending request overlap, the approved one wins. Rejected/cancelled requests are ignored.
 *
 * @param month 1-12
 */
export function leaveMonthGrid<L extends CalendarLeave>(
  year: number, month: number, leaves: ReadonlyArray<L> = [], holidays: ReadonlyArray<CalendarHoliday> = [],
): Array<CalendarCell<L> | null> {
  const first = new Date(year, month - 1, 1);
  const daysInMonth = new Date(year, month, 0).getDate();
  const lead = (first.getDay() + 6) % 7;
  const holidayByIso = new Map(holidays.map((h) => [String(h.date).slice(0, 10), h]));
  const live = leaves.filter((l) => l.status === 'APPROVED' || l.status === 'PENDING');

  const cells: Array<CalendarCell<L> | null> = Array<null>(lead).fill(null);
  for (let day = 1; day <= daysInMonth; day += 1) {
    const date = new Date(year, month - 1, day);
    const iso = toISODate(date);
    const weekend = isWeekend(date);
    const holiday = holidayByIso.get(iso) ?? null;
    let leave: L | null = null;
    if (!weekend && !(holiday && !holiday.optional)) {
      const hits = live.filter((l) => l.startDate <= iso && iso <= l.endDate);
      leave = hits.find((l) => l.status === 'APPROVED') ?? hits[0] ?? null;
    }
    cells.push({ iso, day, weekend, holiday, leave });
  }
  return cells;
}

/** CSS state of a cell: LEAVE_APPROVED | LEAVE_PENDING | HOLIDAY | WEEKEND | '' */
export function cellState(cell: CalendarCell | null): CellState {
  if (!cell) return '';
  if (cell.leave) return cell.leave.status === 'APPROVED' ? 'LEAVE_APPROVED' : 'LEAVE_PENDING';
  if (cell.holiday && !cell.holiday.optional) return 'HOLIDAY';
  if (cell.weekend) return 'WEEKEND';
  return '';
}

/** Number of leave days (approved + pending) shown in a grid. */
export function leaveDayCount(cells: ReadonlyArray<CalendarCell | null>): number {
  return cells.filter((c) => c && c.leave).length;
}
