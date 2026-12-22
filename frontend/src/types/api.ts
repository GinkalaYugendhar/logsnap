/**
 * Types for the LogSnap REST API. They mirror the Java DTOs in com.gy.logsnap.dto.
 * Dates are ISO strings: LocalDate -> 'YYYY-MM-DD', LocalDateTime -> 'YYYY-MM-DDTHH:mm:ss', Instant -> '...Z'.
 * BigDecimal values are serialised as JSON numbers.
 */

// ---- enums ---------------------------------------------------------------------------------------------
export type Role = 'ADMIN' | 'EMPLOYEE';
export type AttendanceStatus = 'PRESENT' | 'HALF_DAY' | 'ABSENT' | 'ON_LEAVE' | 'HOLIDAY' | 'WEEKEND';
export type LeaveType = 'CASUAL' | 'SICK' | 'EARNED' | 'UNPAID';
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';
export type RequestType = 'HELPDESK' | 'REIMBURSEMENT' | 'DOCUMENT' | 'FEEDBACK';
export type RequestStatus = 'OPEN' | 'IN_PROGRESS' | 'APPROVED' | 'REJECTED' | 'CLOSED';
export type DeclarationStatus = 'DRAFT' | 'SUBMITTED' | 'VERIFIED' | 'REJECTED';
export type PayrollStatus = 'PROCESSED' | 'PUBLISHED';
export type TaxSection = '80C' | '80D' | '80CCD' | '24B' | 'HRA' | 'LTA' | 'FBP' | 'OTHER';

// ---- common --------------------------------------------------------------------------------------------
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Message {
  message: string;
}

export interface LabelValue {
  label: string;
  value: number;
}

export type FieldErrors = Record<string, string>;

/** Body returned by every failing call. */
export interface ApiErrorBody {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  fieldErrors?: FieldErrors | null;
}

// ---- auth & people -------------------------------------------------------------------------------------
export interface Employee {
  id: number;
  employeeCode: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role;
  phone: string | null;
  designation: string | null;
  departmentId: number | null;
  department: string | null;
  managerId: number | null;
  managerName: string | null;
  dateOfJoining: string;
  dateOfBirth: string | null;
  gender: string | null;
  location: string | null;
  annualCtc: number;
  active: boolean;
}

export interface Tokens {
  accessToken: string;
  refreshToken: string;
}

export interface AuthResponse extends Tokens {
  tokenType: string;
  expiresIn: number;
  user: Employee;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface SignupRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  phone?: string;
  role?: Role;
  adminCode?: string;
}

export interface ProfileUpdateRequest {
  phone: string;
  location: string;
  gender: string;
  dateOfBirth: string | null;
}

export interface EmployeeRequest {
  firstName: string;
  lastName: string;
  email: string;
  password?: string;
  phone: string;
  designation: string;
  departmentId: number | null;
  managerId: number | null;
  dateOfJoining: string;
  dateOfBirth: string | null;
  gender: string;
  location: string;
  annualCtc: number;
  role: Role;
  active: boolean;
}

export interface DirectoryEntry {
  id: number;
  name: string;
  employeeCode: string;
  designation: string | null;
  department: string | null;
}

export interface Department {
  id: number;
  name: string;
  description: string | null;
  headcount: number;
}

export interface DepartmentRequest {
  name: string;
  description: string;
}

export interface Holiday {
  id: number;
  name: string;
  date: string;
  optional: boolean;
  dayOfWeek: string;
}

export interface HolidayRequest {
  name: string;
  date: string;
  optional: boolean;
}

// ---- attendance ----------------------------------------------------------------------------------------
export interface AttendanceEntry {
  id: number | null;
  employeeId: number;
  employeeName: string;
  employeeCode: string;
  date: string;
  checkIn: string | null;
  checkOut: string | null;
  status: AttendanceStatus;
  workMinutes: number | null;
}

export interface AttendanceToday {
  checkedIn: boolean;
  checkedOut: boolean;
  entry: AttendanceEntry | null;
  serverTime: string;
}

export interface AttendanceSummary {
  year: number;
  month: number;
  present: number;
  halfDay: number;
  absent: number;
  onLeave: number;
  holidays: number;
  weekends: number;
  totalWorkMinutes: number;
  entries: AttendanceEntry[];
}

// ---- leave ---------------------------------------------------------------------------------------------
export interface LeaveApplyRequest {
  leaveType: LeaveType;
  startDate: string;
  endDate: string;
  reason: string;
}

export interface LeaveRequest {
  id: number;
  employeeId: number;
  employeeName: string;
  employeeCode: string;
  leaveType: LeaveType;
  startDate: string;
  endDate: string;
  days: number;
  reason: string;
  status: LeaveStatus;
  reviewedBy: string | null;
  reviewComment: string | null;
  createdAt: string;
  reviewedAt: string | null;
}

/** quota and available are null for unlimited leave types (unpaid). */
export interface LeaveBalance {
  leaveType: LeaveType;
  quota: number | null;
  used: number;
  pending: number;
  available: number | null;
}

// ---- payroll -------------------------------------------------------------------------------------------
export interface Payroll {
  id: number;
  month: number;
  year: number;
  period: string;
  status: PayrollStatus;
  employeeCount: number;
  totalGross: number;
  totalNet: number;
  processedAt: string;
  publishedAt: string | null;
}

export interface Slip {
  id: number;
  payrollId: number;
  employeeId: number;
  employeeName: string;
  employeeCode: string;
  designation: string | null;
  department: string | null;
  month: number;
  year: number;
  period: string;
  daysInMonth: number;
  lopDays: number;
  basic: number;
  hra: number;
  specialAllowance: number;
  gross: number;
  pf: number;
  professionalTax: number;
  incomeTax: number;
  lopDeduction: number;
  totalDeductions: number;
  netPay: number;
  generatedAt: string;
}

export interface MonthRow {
  month: number;
  year: number;
  period: string;
  gross: number;
  deductions: number;
  incomeTax: number;
  netPay: number;
}

export interface YtdReport {
  financialYear: string;
  months: MonthRow[];
  totalGross: number;
  totalDeductions: number;
  totalIncomeTax: number;
  totalNet: number;
}

// ---- service requests ----------------------------------------------------------------------------------
export interface ServiceRequestCreate {
  type: RequestType;
  category?: string;
  subject: string;
  description?: string;
  amount?: number;
}

export interface ServiceRequestUpdate {
  status: RequestStatus;
  response: string;
}

export interface ServiceRequest {
  id: number;
  employeeId: number;
  employeeName: string;
  type: RequestType;
  category: string | null;
  subject: string;
  description: string | null;
  amount: number | null;
  status: RequestStatus;
  response: string | null;
  createdAt: string;
  updatedAt: string;
}

// ---- tax -----------------------------------------------------------------------------------------------
export interface DeclarationRequest {
  financialYear: string;
  taxSection: TaxSection;
  description?: string;
  amount: number;
}

export interface Declaration {
  id: number;
  employeeId: number;
  employeeName: string;
  financialYear: string;
  taxSection: TaxSection;
  description: string | null;
  amount: number;
  status: DeclarationStatus;
  proofReference: string | null;
  createdAt: string;
}

export interface TaxStatement {
  financialYear: string;
  annualCtc: number;
  grossYtd: number;
  pfYtd: number;
  professionalTaxYtd: number;
  tdsYtd: number;
  standardDeduction: number;
  taxableIncome: number;
  estimatedAnnualTax: number;
  balanceTax: number;
  totalDeclared: number;
  regime: string;
  notes: string[];
}

// ---- engage --------------------------------------------------------------------------------------------
export interface Post {
  id: number;
  authorId: number;
  authorName: string;
  authorDesignation: string | null;
  content: string;
  likes: number;
  likedByMe: boolean;
  createdAt: string;
}

export interface KudosRequest {
  toEmployeeId: number;
  badge: string;
  message: string;
}

export interface Kudos {
  id: number;
  fromId: number;
  fromName: string;
  toId: number;
  toName: string;
  badge: string;
  message: string;
  createdAt: string;
}

export interface KudosSummary {
  received: number;
  given: number;
}

export interface Announcement {
  id: number;
  title: string;
  body: string;
  pinned: boolean;
  authorName: string;
  createdAt: string;
}

export interface AnnouncementRequest {
  title: string;
  body: string;
  pinned: boolean;
}

// ---- dashboards ----------------------------------------------------------------------------------------
export interface Celebration {
  employeeId: number;
  name: string;
  type: 'BIRTHDAY' | 'ANNIVERSARY';
  date: string;
  years: number;
}

export interface EmployeeDashboard {
  profile: Employee;
  attendanceToday: AttendanceToday;
  leaveBalances: LeaveBalance[];
  latestPayslip: Slip | null;
  upcomingHolidays: Holiday[];
  pendingLeaves: number;
  openRequests: number;
  kudosReceived: number;
  celebrations: Celebration[];
  announcements: Announcement[];
}

export interface AdminStats {
  totalEmployees: number;
  activeEmployees: number;
  departments: number;
  presentToday: number;
  onLeaveToday: number;
  pendingLeaves: number;
  openRequests: number;
  headcountByDepartment: LabelValue[];
  attendanceTrend: LabelValue[];
  payrollTrend: LabelValue[];
  leaveByType: LabelValue[];
}
