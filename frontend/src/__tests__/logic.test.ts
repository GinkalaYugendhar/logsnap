import { describe, expect, it } from 'vitest';
import { validateSignup } from '../pages/Signup';
import type { SignupForm } from '../pages/Signup';
import { validateLeave } from '../pages/employee/Leave';
import { fyOptions } from '../pages/employee/Salary';
import { monthGrid } from '../pages/employee/Attendance';
import { filterDirectory } from '../pages/employee/Directory';
import { toPayload, validateEmployee } from '../pages/admin/Employees';
import type { EmployeeForm } from '../pages/admin/Employees';
import { tally } from '../pages/admin/Attendance';
import { validateAnnouncement } from '../pages/admin/Announcements';
import { SLIP_COLUMNS, slipsFileName } from '../pages/admin/Payroll';
import { toCsv } from '../lib/csv';
import type { Slip } from '../types/api';
import { ADMIN_ROUTES, EMPLOYEE_ROUTES } from '../App';
import { ADMIN_NAV, EMPLOYEE_NAV } from '../components/Shell';

describe('signup validation', () => {
  const ok: SignupForm = { firstName: 'Asha', lastName: 'Rao', email: 'asha@logsnap.com', password: 'Passw0rdX', phone: '', role: 'EMPLOYEE', adminCode: '' };

  it('accepts a valid employee', () => expect(validateSignup(ok)).toEqual({}));

  it('rejects weak passwords and bad emails', () => {
    expect(validateSignup({ ...ok, password: 'short1' }).password).toBeTruthy();
    expect(validateSignup({ ...ok, password: 'onlyletters' }).password).toBeTruthy();
    expect(validateSignup({ ...ok, password: '12345678' }).password).toBeTruthy();
    expect(validateSignup({ ...ok, email: 'nope' }).email).toBeTruthy();
  });

  it('requires the access code for admin sign-up', () => {
    expect(validateSignup({ ...ok, role: 'ADMIN' }).adminCode).toBeTruthy();
    expect(validateSignup({ ...ok, role: 'ADMIN', adminCode: 'x' })).toEqual({});
  });
});

describe('leave validation', () => {
  it('requires dates in order and a reason', () => {
    expect(validateLeave({ startDate: '2026-11-10', endDate: '2026-11-09', reason: 'x' }).endDate).toBeTruthy();
    expect(validateLeave({ startDate: '2026-11-10', endDate: '2026-11-10', reason: '  ' }).reason).toBeTruthy();
    expect(validateLeave({ startDate: '2026-11-10', endDate: '2026-11-12', reason: 'Trip' })).toEqual({});
  });
});

describe('employee form', () => {
  const base: EmployeeForm = {
    firstName: 'A', lastName: 'B', email: 'a@b.co', password: 'longenough', phone: '', designation: '', departmentId: '3', managerId: '',
    dateOfJoining: '2026-01-01', dateOfBirth: '', gender: '', location: '', annualCtc: '600000', role: 'EMPLOYEE', active: true,
  };

  it('requires a password only when creating', () => {
    expect(validateEmployee({ ...base, password: '' }, true).password).toBeTruthy();
    expect(validateEmployee({ ...base, password: '' }, false)).toEqual({});
    expect(validateEmployee({ ...base, password: 'short' }, false).password).toBeTruthy();
  });

  it('rejects a missing or negative CTC', () => {
    expect(validateEmployee({ ...base, annualCtc: '' }, true).annualCtc).toBeTruthy();
    expect(validateEmployee({ ...base, annualCtc: '-1' }, true).annualCtc).toBeTruthy();
  });

  it('builds the API payload with numeric ids and nulls', () => {
    const p = toPayload({ ...base, password: '' });
    expect(p.departmentId).toBe(3);
    expect(p.managerId).toBeNull();
    expect(p.dateOfBirth).toBeNull();
    expect(p.annualCtc).toBe(600000);
    expect(p.password).toBeUndefined();
  });
});

describe('attendance helpers', () => {
  it('lays out a month starting on Monday', () => {
    // 1 Nov 2026 is a Sunday -> six leading blanks
    const cells = monthGrid(2026, 11, [{ date: '2026-11-02', status: 'PRESENT' as const }]);
    expect(cells.slice(0, 6).every((c) => c === null)).toBe(true);
    expect(cells[6]?.day).toBe(1);
    expect(cells.filter(Boolean)).toHaveLength(30);
    expect(cells.find((c) => c && c.day === 2)?.entry?.status).toBe('PRESENT');
  });

  it('tallies statuses for the admin view', () => {
    const t = tally([{ status: 'PRESENT' }, { status: 'PRESENT' }, { status: 'ABSENT' }, { status: 'ON_LEAVE' }]);
    expect(t.PRESENT).toBe(2);
    expect(t.ABSENT).toBe(1);
    expect(t.ON_LEAVE).toBe(1);
    expect(t.HOLIDAY).toBe(0);
  });
});

describe('directory and tax helpers', () => {
  const people = [
    { name: 'Priya Sharma', employeeCode: 'EMP0002', designation: 'Engineer', department: 'Engineering' },
    { name: 'Rohan Gupta', employeeCode: 'EMP0003', designation: 'Sales Lead', department: 'Sales' },
  ];

  it('filters by any visible field, case-insensitively', () => {
    expect(filterDirectory(people, 'priya')).toHaveLength(1);
    expect(filterDirectory(people, 'SALES')).toHaveLength(1);
    expect(filterDirectory(people, 'emp000')).toHaveLength(2);
    expect(filterDirectory(people, '  ')).toHaveLength(2);
    expect(filterDirectory(people, 'zzz')).toHaveLength(0);
  });

  it('offers the current and two previous financial years', () => {
    expect(fyOptions(new Date(2026, 10, 5))).toEqual(['2026-27', '2025-26', '2024-25']);
    expect(fyOptions(new Date(2027, 1, 5))).toEqual(['2026-27', '2025-26', '2024-25']);
  });
});

describe('announcement validation', () => {
  it('requires a title and a message within the backend limits', () => {
    expect(validateAnnouncement({ title: ' ', body: 'x', pinned: false }).title).toBeTruthy();
    expect(validateAnnouncement({ title: 'Hi', body: '  ', pinned: false }).body).toBeTruthy();
    expect(validateAnnouncement({ title: 'x'.repeat(151), body: 'x', pinned: false }).title).toBeTruthy();
    expect(validateAnnouncement({ title: 'x', body: 'y'.repeat(2001), pinned: true }).body).toBeTruthy();
    expect(validateAnnouncement({ title: 'Office closed', body: 'Diwali break', pinned: true })).toEqual({});
  });
});

describe('navigation', () => {
  it('has a route for every navigation entry', () => {
    EMPLOYEE_NAV.forEach((n) => expect(EMPLOYEE_ROUTES[n.to], n.to).toBeDefined());
    ADMIN_NAV.forEach((n) => expect(ADMIN_ROUTES[n.to], n.to).toBeDefined());
  });
});

describe('payroll CSV export', () => {
  const slip = { employeeCode: 'EMP0002', employeeName: 'Priya Sharma', department: 'Engineering', designation: 'QA', period: 'October 2026',
    lopDays: 1.5, basic: 50000, hra: 25000, specialAllowance: 25000, gross: 100000, pf: 6000, professionalTax: 200, incomeTax: 4000,
    lopDeduction: 3333.33, totalDeductions: 13533.33, netPay: 86466.67 } as Slip;

  it('names the file after the pay period', () => {
    expect(slipsFileName({ year: 2026, month: 9 })).toBe('payroll-2026-09.csv');
    expect(slipsFileName({ year: 2026, month: 11 })).toBe('payroll-2026-11.csv');
  });

  it('exports every salary component in a stable column order', () => {
    const [header, row] = toCsv(SLIP_COLUMNS, [slip]).split('\r\n');
    expect(header.split(',')).toHaveLength(16);
    expect(header.startsWith('Employee code,Employee,Department,Designation,Period,LOP days,Basic')).toBe(true);
    expect(row).toBe('EMP0002,Priya Sharma,Engineering,QA,October 2026,1.5,50000,25000,25000,100000,6000,200,4000,3333.33,13533.33,86466.67');
  });
});
