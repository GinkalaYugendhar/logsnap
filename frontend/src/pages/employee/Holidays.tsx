import { useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, DataTable, Empty, PageHead } from '../../components/ui';
import { formatDate } from '../../lib/format';
import type { Holiday } from '../../types/api';

export default function Holidays() {
  const [year, setYear] = useState(new Date().getFullYear());
  const state = useAsync(() => api.get<Holiday[]>('/api/holidays', { year }), [year]);
  return (
    <>
      <PageHead title="Holiday calendar" subtitle="Company holidays and optional holidays.">
        <Button variant="secondary" size="sm" aria-label="Previous year" onClick={() => setYear(year - 1)}>‹</Button>
        <strong>{year}</strong>
        <Button variant="secondary" size="sm" aria-label="Next year" onClick={() => setYear(year + 1)}>›</Button>
      </PageHead>
      <Card>
        <Async state={state} empty={<Empty icon="📅" title={`No holidays defined for ${year}`} />}>
          {(rows) => (
            <DataTable<Holiday> rows={rows} columns={[
              { key: 'date', header: 'Date', nowrap: true, render: (r) => formatDate(r.date) },
              { key: 'day', header: 'Day', render: (r) => r.dayOfWeek },
              { key: 'name', header: 'Holiday', render: (r) => <strong>{r.name}</strong> },
              { key: 'type', header: 'Type', render: (r) => <span className={`badge ${r.optional ? 'warn' : 'primary'}`}>{r.optional ? 'Optional' : 'Company holiday'}</span> },
            ]} />
          )}
        </Async>
      </Card>
    </>
  );
}
