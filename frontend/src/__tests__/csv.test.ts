import { describe, expect, it } from 'vitest';
import { csvCell, toCsv } from '../lib/csv';

describe('csvCell', () => {
  it('leaves plain values alone and renders null/undefined as empty', () => {
    expect(csvCell('hello')).toBe('hello');
    expect(csvCell(42)).toBe('42');
    expect(csvCell(0)).toBe('0');
    expect(csvCell(null)).toBe('');
    expect(csvCell(undefined)).toBe('');
  });

  it('quotes cells containing commas, quotes or line breaks (RFC 4180)', () => {
    expect(csvCell('a,b')).toBe('"a,b"');
    expect(csvCell('say "hi"')).toBe('"say ""hi"""');
    expect(csvCell('line1\nline2')).toBe('"line1\nline2"');
  });

  it('neutralises spreadsheet formulas (CSV injection)', () => {
    expect(csvCell('=SUM(A1:A9)')).toBe("'=SUM(A1:A9)");
    expect(csvCell('+1+1')).toBe("'+1+1");
    expect(csvCell('-2+3')).toBe("'-2+3");
    expect(csvCell('@cmd')).toBe("'@cmd");
    expect(csvCell("=HYPERLINK(\"http://x\",\"y\")")).toBe('"\'=HYPERLINK(""http://x"",""y"")"');
  });

  it('keeps negative numbers numeric', () => {
    expect(csvCell(-5)).toBe('-5');
    expect(csvCell('-12.50')).toBe('-12.50');
  });
});

describe('toCsv', () => {
  type Row = { name: string; net: number };
  const columns = [{ header: 'Name', value: (r: Row) => r.name }, { header: 'Net pay', value: (r: Row) => r.net }];

  it('writes a header row and one line per record, CRLF separated', () => {
    expect(toCsv(columns, [{ name: 'Asha', net: 100.5 }, { name: 'Ravi, K', net: 90 }])).toBe('Name,Net pay\r\nAsha,100.5\r\n"Ravi, K",90');
  });

  it('writes only the header for no rows', () => {
    expect(toCsv(columns, [])).toBe('Name,Net pay');
  });
});
