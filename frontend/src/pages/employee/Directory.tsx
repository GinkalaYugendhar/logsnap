import { useMemo, useState } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Avatar, Card, Empty, Input, PageHead } from '../../components/ui';
import type { DirectoryEntry } from '../../types/api';

type Searchable = Pick<DirectoryEntry, 'name' | 'employeeCode' | 'designation' | 'department'>;

export function filterDirectory<T extends Searchable>(list: ReadonlyArray<T>, q: string): T[] {
  const needle = q.trim().toLowerCase();
  if (!needle) return [...list];
  return list.filter((p) => [p.name, p.employeeCode, p.designation, p.department].some((v) => (v || '').toLowerCase().includes(needle)));
}

export default function Directory() {
  const state = useAsync(() => api.get<DirectoryEntry[]>('/api/employee/directory'));
  const [q, setQ] = useState('');
  const shown = useMemo(() => filterDirectory(state.data ?? [], q), [state.data, q]);
  return (
    <>
      <PageHead title="People directory" subtitle="Find a colleague by name, role or department." />
      <div style={{ maxWidth: 420 }}><Input id="q" aria-label="Search people" placeholder="Search people…" value={q} onChange={(e) => setQ(e.target.value)} /></div>
      <Async state={state}>
        {() => shown.length === 0 ? <Card><Empty icon="🔎" title="No one matches your search" /></Card> : (
          <div className="grid cols-3">
            {shown.map((p) => (
              <Card key={p.id}><div className="row"><Avatar name={p.name} /><div className="grow"><strong>{p.name}</strong>
                <div className="small muted">{p.designation || 'Employee'}</div><div className="small muted">{p.department || '—'} · {p.employeeCode}</div></div></div></Card>
            ))}
          </div>
        )}
      </Async>
    </>
  );
}
