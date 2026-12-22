import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import type {
  ButtonHTMLAttributes,
  ChangeEvent,
  HTMLAttributes,
  InputHTMLAttributes,
  ReactNode,
  SelectHTMLAttributes,
  TextareaHTMLAttributes,
} from 'react';
import { titleCase } from '../lib/format';
import { errorMessage } from '../lib/api';
import type { AsyncState } from '../lib/hooks';

// ---- layout ----------------------------------------------------------------------------------------------

interface CardProps extends Omit<HTMLAttributes<HTMLElement>, 'title'> {
  title?: ReactNode;
  actions?: ReactNode;
}

export function Card({ title, actions, children, className = '', ...rest }: CardProps) {
  return (
    <section className={`card ${className}`} {...rest}>
      {(title || actions) && (
        <div className="card-head">
          {title && <h2>{title}</h2>}
          {actions && <div className="row wrap">{actions}</div>}
        </div>
      )}
      {children}
    </section>
  );
}

export function Stat({ label, value, hint }: { label: ReactNode; value: ReactNode; hint?: ReactNode }) {
  return (
    <div className="stat">
      <span className="label">{label}</span>
      <span className="value">{value}</span>
      {hint && <span className="hint">{hint}</span>}
    </div>
  );
}

export function PageHead({ title, subtitle, children }: { title: ReactNode; subtitle?: ReactNode; children?: ReactNode }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      <div className="row wrap">{children}</div>
    </div>
  );
}

// ---- buttons & badges --------------------------------------------------------------------------------------

export type ButtonVariant = '' | 'secondary' | 'ghost' | 'danger' | 'ok';
export type ButtonSize = '' | 'sm';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  loading?: boolean;
}

export function Button({ variant = '', size = '', loading = false, children, disabled, type = 'button', className = '', ...rest }: ButtonProps) {
  return (
    <button type={type} className={`btn ${variant} ${size} ${className}`.replace(/\s+/g, ' ').trim()} disabled={disabled || loading} {...rest}>
      {loading && <span className="spinner" style={{ width: 16, height: 16, borderWidth: 2 }} aria-hidden="true" />}
      {children}
    </button>
  );
}

const STATUS_TONE: Record<string, string> = {
  APPROVED: 'ok', PRESENT: 'ok', ACTIVE: 'ok', PUBLISHED: 'ok', VERIFIED: 'ok', CLOSED: 'ok',
  PENDING: 'warn', OPEN: 'warn', DRAFT: 'warn', HALF_DAY: 'warn', PROCESSED: 'warn', SUBMITTED: 'info',
  IN_PROGRESS: 'info', ON_LEAVE: 'info', HOLIDAY: 'primary', REJECTED: 'bad', ABSENT: 'bad', CANCELLED: '', INACTIVE: 'bad', WEEKEND: '',
};

export function StatusBadge({ status }: { status: string }) {
  return <span className={`badge ${STATUS_TONE[status] ?? ''}`}>{titleCase(status)}</span>;
}

export function Badge({ tone = '', children }: { tone?: string; children: ReactNode }) {
  return <span className={`badge ${tone}`.trim()}>{children}</span>;
}

// ---- feedback ----------------------------------------------------------------------------------------------

export function Spinner({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="center" role="status" aria-live="polite">
      <span className="spinner" />
      <span className="sr-only">{label}</span>
    </div>
  );
}

export function Empty({ icon = '📭', title, children }: { icon?: string; title: ReactNode; children?: ReactNode }) {
  return (
    <div className="empty">
      <div className="big" aria-hidden="true">{icon}</div>
      <strong>{title}</strong>
      {children && <div className="small">{children}</div>}
    </div>
  );
}

export function ErrorNote({ error, onRetry }: { error: Error | null; onRetry?: () => void }) {
  if (!error) return null;
  return (
    <div className="alert bad row between" role="alert">
      <span>{error.message || 'Something went wrong'}</span>
      {onRetry && <Button size="sm" variant="secondary" onClick={onRetry}>Retry</Button>}
    </div>
  );
}

interface AsyncProps<T> {
  state: AsyncState<T>;
  children: (data: T) => ReactNode;
  /** Rendered instead of `children` when the loaded value is an empty array. */
  empty?: ReactNode;
}

/** Renders loading / error / content for a useAsync result. */
export function Async<T>({ state, children, empty }: AsyncProps<T>) {
  if (state.loading && state.data === null) return <Spinner />;
  if (state.error && state.data === null) return <ErrorNote error={state.error} onRetry={() => void state.reload()} />;
  if (state.data === null) return null;
  if (empty && Array.isArray(state.data) && state.data.length === 0) return <>{empty}</>;
  return <>{children(state.data)}</>;
}

// ---- form controls -----------------------------------------------------------------------------------------

/** Change event of any text-like control, so one handler factory can serve inputs, selects and textareas. */
export type FormChange = ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>;

interface FieldProps {
  label?: ReactNode;
  error?: string;
  htmlFor?: string;
  full?: boolean;
  children: ReactNode;
}

export function Field({ label, error, children, htmlFor, full }: FieldProps) {
  return (
    <div className={`field ${full ? 'full' : ''}`}>
      {label && <label htmlFor={htmlFor}>{label}</label>}
      {children}
      {error && <span className="err" role="alert">{error}</span>}
    </div>
  );
}

interface ControlExtras {
  label?: ReactNode;
  error?: string;
  full?: boolean;
}

export function Input({ id, label, error, full, ...rest }: InputHTMLAttributes<HTMLInputElement> & ControlExtras) {
  return (
    <Field label={label} error={error} htmlFor={id} full={full}>
      <input id={id} className="input" aria-invalid={Boolean(error)} {...rest} />
    </Field>
  );
}

export type SelectOption = string | { value: string | number; label: string };

export function Select({
  id, label, error, full, options, placeholder, ...rest
}: SelectHTMLAttributes<HTMLSelectElement> & ControlExtras & { options: ReadonlyArray<SelectOption>; placeholder?: string }) {
  return (
    <Field label={label} error={error} htmlFor={id} full={full}>
      <select id={id} className="input" aria-invalid={Boolean(error)} {...rest}>
        {placeholder !== undefined && <option value="">{placeholder}</option>}
        {options.map((o) => (typeof o === 'string'
          ? <option key={o} value={o}>{titleCase(o)}</option>
          : <option key={o.value} value={o.value}>{o.label}</option>))}
      </select>
    </Field>
  );
}

export function Textarea({ id, label, error, full, ...rest }: TextareaHTMLAttributes<HTMLTextAreaElement> & ControlExtras) {
  return (
    <Field label={label} error={error} htmlFor={id} full={full}>
      <textarea id={id} className="input" aria-invalid={Boolean(error)} {...rest} />
    </Field>
  );
}

export function Tabs<T extends string>({
  tabs, value, onChange,
}: { tabs: ReadonlyArray<{ value: T; label: string }>; value: T; onChange: (value: T) => void }) {
  return (
    <div className="tabs" role="tablist">
      {tabs.map((t) => (
        <button key={t.value} role="tab" type="button" aria-selected={value === t.value} onClick={() => onChange(t.value)}>
          {t.label}
        </button>
      ))}
    </div>
  );
}

// ---- overlays ----------------------------------------------------------------------------------------------

export function Modal({
  title, onClose, children, footer,
}: { title: string; onClose: () => void; children: ReactNode; footer?: ReactNode }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    const prev = document.activeElement as HTMLElement | null;
    ref.current?.querySelector<HTMLElement>('input, select, textarea, button')?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('keydown', onKey);
      prev?.focus?.();
    };
  }, [onClose]);
  return (
    <div className="modal-backdrop" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={title} ref={ref}>
        <div className="card-head">
          <h2>{title}</h2>
          <button className="icon-btn" type="button" aria-label="Close" onClick={onClose}>✕</button>
        </div>
        <div className="stack">{children}</div>
        {footer && <div className="row" style={{ justifyContent: 'flex-end', marginTop: 18 }}>{footer}</div>}
      </div>
    </div>
  );
}

// ---- small visuals -----------------------------------------------------------------------------------------

export function Avatar({ name, size = '' }: { name?: string | null; size?: '' | 'lg' }) {
  const text = (name || '?').split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('');
  return <span className={`avatar ${size}`} aria-hidden="true">{text}</span>;
}

export function Progress({ value, max }: { value: number; max: number }) {
  const pct = max ? Math.min(100, Math.round((value / max) * 100)) : 0;
  return (
    <div className="progress" role="progressbar" aria-valuemin={0} aria-valuemax={max} aria-valuenow={value}>
      <span style={{ width: `${pct}%` }} />
    </div>
  );
}

// ---- table -------------------------------------------------------------------------------------------------

export interface Column<T> {
  key: string;
  header: string;
  align?: 'right';
  nowrap?: boolean;
  render?: (row: T) => ReactNode;
}

interface DataTableProps<T> {
  columns: ReadonlyArray<Column<T>>;
  rows: ReadonlyArray<T> | null | undefined;
  rowKey?: (row: T) => string | number;
  empty?: ReactNode;
}

export function DataTable<T>({ columns, rows, rowKey, empty }: DataTableProps<T>) {
  if (!rows?.length) return <>{empty ?? <Empty title="Nothing here yet" />}</>;
  const keyOf = rowKey ?? ((r: T) => (r as { id: string | number }).id);
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>{columns.map((c) => <th key={c.key} className={c.align === 'right' ? 'right' : ''}>{c.header}</th>)}</tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={keyOf(r)}>
              {columns.map((c) => (
                <td key={c.key} className={`${c.align === 'right' ? 'right' : ''} ${c.nowrap ? 'nowrap' : ''}`}>
                  {c.render ? c.render(r) : ((r as Record<string, unknown>)[c.key] as ReactNode)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

// ---- toasts ------------------------------------------------------------------------------------------------

type Tone = '' | 'ok' | 'bad';

export interface ToastApi {
  show: (message: string, tone?: Tone) => void;
  success: (message: string) => void;
  error: (message: string) => void;
}

const noop = () => {};
const ToastContext = createContext<ToastApi>({ show: noop, success: noop, error: noop });

interface ToastItem {
  id: string;
  message: string;
  tone: Tone;
}

export function ToastProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<ToastItem[]>([]);
  const push = useCallback((message: string, tone: Tone = '') => {
    const id = Math.random().toString(36).slice(2);
    setItems((s) => [...s, { id, message, tone }]);
    setTimeout(() => setItems((s) => s.filter((t) => t.id !== id)), 4200);
  }, []);
  const value = useMemo<ToastApi>(() => ({
    show: push,
    success: (m) => push(m, 'ok'),
    error: (m) => push(m, 'bad'),
  }), [push]);
  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="toasts" aria-live="polite">
        {items.map((t) => <div key={t.id} className={`toast ${t.tone}`} role="status">{t.message}</div>)}
      </div>
    </ToastContext.Provider>
  );
}

export const useToast = (): ToastApi => useContext(ToastContext);

export type ActionResult<T> = { ok: true; result: T } | { ok: false; error: unknown };

/** Runs an async action with loading state and toast feedback. */
export function useAction() {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const run = useCallback(async <T,>(fn: () => Promise<T>, successMessage?: string): Promise<ActionResult<T>> => {
    setBusy(true);
    try {
      const result = await fn();
      if (successMessage) toast.success(successMessage);
      return { ok: true, result };
    } catch (e) {
      toast.error(errorMessage(e, 'Action failed'));
      return { ok: false, error: e };
    } finally {
      setBusy(false);
    }
  }, [toast]);
  return { run, busy };
}
