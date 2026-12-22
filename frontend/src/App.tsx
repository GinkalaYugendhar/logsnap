import { useEffect } from 'react';
import type { ComponentType } from 'react';
import { AuthProvider, useAuth } from './lib/auth';
import { RouterProvider, useRouter } from './lib/router';
import { ToastProvider, Spinner } from './components/ui';
import Shell from './components/Shell';
import type { Area } from './components/Shell';
import Landing from './pages/Landing';
import Login from './pages/Login';
import Signup from './pages/Signup';
import NotFound from './pages/NotFound';
import Home from './pages/employee/Home';
import Attendance from './pages/employee/Attendance';
import Leave from './pages/employee/Leave';
import Salary from './pages/employee/Salary';
import Tax from './pages/employee/Tax';
import Requests from './pages/employee/Requests';
import Documents from './pages/employee/Documents';
import Engage from './pages/employee/Engage';
import Holidays from './pages/employee/Holidays';
import Directory from './pages/employee/Directory';
import Profile from './pages/employee/Profile';
import AdminDashboard from './pages/admin/Dashboard';
import AdminEmployees from './pages/admin/Employees';
import AdminDepartments from './pages/admin/Departments';
import AdminAttendance from './pages/admin/Attendance';
import AdminLeaves from './pages/admin/Leaves';
import AdminPayroll from './pages/admin/Payroll';
import AdminRequests from './pages/admin/Requests';
import AdminTax from './pages/admin/Tax';
import AdminAnnouncements from './pages/admin/Announcements';
import AdminHolidays from './pages/admin/Holidays';

type RouteTable = Readonly<Record<string, ComponentType>>;

export const PUBLIC_ROUTES: RouteTable = { '/': Landing, '/login': Login, '/signup': Signup };

export const EMPLOYEE_ROUTES: RouteTable = {
  '/employee': Home,
  '/employee/attendance': Attendance,
  '/employee/leave': Leave,
  '/employee/salary': Salary,
  '/employee/tax': Tax,
  '/employee/requests': Requests,
  '/employee/documents': Documents,
  '/employee/engage': Engage,
  '/employee/holidays': Holidays,
  '/employee/directory': Directory,
  '/employee/profile': Profile,
};

export const ADMIN_ROUTES: RouteTable = {
  '/admin': AdminDashboard,
  '/admin/employees': AdminEmployees,
  '/admin/departments': AdminDepartments,
  '/admin/attendance': AdminAttendance,
  '/admin/leaves': AdminLeaves,
  '/admin/payroll': AdminPayroll,
  '/admin/requests': AdminRequests,
  '/admin/tax': AdminTax,
  '/admin/announcements': AdminAnnouncements,
  '/admin/holidays': AdminHolidays,
};

const normalize = (p: string): string => p.replace(/\/+$/, '') || '/';

export function Redirect({ to }: { to: string }) {
  const { navigate } = useRouter();
  useEffect(() => navigate(to, { replace: true }), [to, navigate]);
  return null;
}

export function Routes() {
  const { path } = useRouter();
  const { user, loading, isAdmin } = useAuth();
  const p = normalize(path);

  if (loading) return <Spinner label="Restoring your session" />;

  const home = isAdmin ? '/admin' : '/employee';
  const publicPage = PUBLIC_ROUTES[p];
  if (publicPage) {
    if (user && p !== '/') return <Redirect to={home} />;
    const Page = publicPage;
    return <Page />;
  }

  if (p.startsWith('/admin') || p.startsWith('/employee')) {
    if (!user) return <Redirect to="/login" />;
    if (p.startsWith('/admin') && !isAdmin) return <Redirect to="/employee" />;
    const area: Area = p.startsWith('/admin') ? 'admin' : 'employee';
    const Page = (area === 'admin' ? ADMIN_ROUTES : EMPLOYEE_ROUTES)[p];
    return <Shell area={area}>{Page ? <Page /> : <NotFound home={`/${area}`} />}</Shell>;
  }
  return <NotFound home="/" />;
}

export default function App() {
  return (
    <RouterProvider>
      <ToastProvider>
        <AuthProvider>
          <Routes />
        </AuthProvider>
      </ToastProvider>
    </RouterProvider>
  );
}
