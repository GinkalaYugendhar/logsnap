// CSV export helpers (pure; only downloadCsv touches the DOM).

export interface CsvColumn<T> { header: string; value: (row: T) => string | number | null | undefined }

/**
 * Quotes one CSV cell.
 *  - Values starting with = + - @ (or a tab/CR) would be executed as formulas by Excel/Sheets ("CSV injection"),
 *    so they are prefixed with an apostrophe. Plain numbers such as -12.5 are left alone.
 *  - Cells containing a comma, quote or line break are wrapped in quotes with quotes doubled (RFC 4180).
 */
export function csvCell(value: unknown): string {
  if (value === null || value === undefined) return '';
  let s = String(value);
  if (/^[=+\-@\t\r]/.test(s) && !/^-?\d+(\.\d+)?$/.test(s)) s = `'${s}`;
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

export function toCsv<T>(columns: ReadonlyArray<CsvColumn<T>>, rows: ReadonlyArray<T>): string {
  const lines = [columns.map((c) => csvCell(c.header)).join(',')];
  rows.forEach((row) => lines.push(columns.map((c) => csvCell(c.value(row))).join(',')));
  return lines.join('\r\n');
}

/** Triggers a browser download. A UTF-8 BOM makes Excel show characters like the rupee sign correctly. */
export function downloadCsv(filename: string, csv: string): void {
  const blob = new Blob(['\uFEFF', csv], { type: 'text/csv;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
