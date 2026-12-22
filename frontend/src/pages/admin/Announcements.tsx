import { useState } from 'react';
import type { FormEvent } from 'react';
import { api, fieldErrorsOf } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Button, Card, Empty, Input, Modal, PageHead, Textarea, useAction } from '../../components/ui';
import { AnnouncementItem } from '../../components/Announcements';
import type { Announcement, AnnouncementRequest, FieldErrors } from '../../types/api';

export function validateAnnouncement(f: AnnouncementRequest): FieldErrors {
  const errors: FieldErrors = {};
  if (!f.title.trim()) errors.title = 'A title is required';
  else if (f.title.trim().length > 150) errors.title = 'Keep the title under 150 characters';
  if (!f.body.trim()) errors.body = 'Write the announcement text';
  else if (f.body.trim().length > 2000) errors.body = 'Keep the text under 2000 characters';
  return errors;
}

function EditorModal({ existing, onClose, onDone }: { existing: Announcement | null; onClose: () => void; onDone: () => void }) {
  const [f, setF] = useState<AnnouncementRequest>({ title: existing?.title ?? '', body: existing?.body ?? '', pinned: existing?.pinned ?? false });
  const [errors, setErrors] = useState<FieldErrors>({});
  const { run, busy } = useAction();
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const v = validateAnnouncement(f);
    setErrors(v);
    if (Object.keys(v).length) return;
    const payload: AnnouncementRequest = { title: f.title.trim(), body: f.body.trim(), pinned: f.pinned };
    const r = await run(() => (existing ? api.put(`/api/admin/announcements/${existing.id}`, payload) : api.post('/api/admin/announcements', payload)),
      existing ? 'Announcement updated' : 'Announcement published');
    if (r.ok) { onDone(); onClose(); } else setErrors(fieldErrorsOf(r.error));
  };
  return (
    <Modal title={existing ? 'Edit announcement' : 'New announcement'} onClose={onClose}
      footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="ann-form" loading={busy}>{existing ? 'Save' : 'Publish'}</Button></>}>
      <form id="ann-form" className="stack" onSubmit={submit} noValidate>
        <Input id="title" label="Title" maxLength={150} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} error={errors.title} />
        <Textarea id="body" label="Message" maxLength={2000} value={f.body} onChange={(e) => setF({ ...f, body: e.target.value })} error={errors.body} />
        <label className="row"><input type="checkbox" checked={f.pinned} onChange={(e) => setF({ ...f, pinned: e.target.checked })} /> Pin to the top</label>
      </form>
    </Modal>
  );
}

export default function Announcements() {
  const state = useAsync(() => api.get<Announcement[]>('/api/announcements'));
  const [editing, setEditing] = useState<Announcement | 'new' | null>(null);
  const { run, busy } = useAction();

  const togglePin = async (a: Announcement) => {
    const r = await run(() => api.put(`/api/admin/announcements/${a.id}`, { title: a.title, body: a.body, pinned: !a.pinned }),
      a.pinned ? 'Unpinned' : 'Pinned');
    if (r.ok) void state.reload();
  };
  const remove = async (a: Announcement) => {
    if (!window.confirm(`Delete "${a.title}"?`)) return;
    const r = await run(() => api.del(`/api/admin/announcements/${a.id}`), 'Announcement deleted');
    if (r.ok) void state.reload();
  };

  return (
    <>
      <PageHead title="Announcements" subtitle="Company news shown on every employee's home page.">
        <Button onClick={() => setEditing('new')}>New announcement</Button>
      </PageHead>
      <Async state={state} empty={<Card><Empty icon="📢" title="No announcements yet">Publish the first one with "New announcement".</Empty></Card>}>
        {(rows) => (
          <div className="stack">
            {rows.map((a) => (
              <Card key={a.id}>
                <AnnouncementItem a={a} actions={(
                  <span className="row">
                    <Button size="sm" variant="secondary" disabled={busy} onClick={() => togglePin(a)}>{a.pinned ? 'Unpin' : 'Pin'}</Button>
                    <Button size="sm" variant="secondary" disabled={busy} onClick={() => setEditing(a)}>Edit</Button>
                    <Button size="sm" variant="ghost" disabled={busy} onClick={() => remove(a)}>Delete</Button>
                  </span>
                )} />
              </Card>
            ))}
          </div>
        )}
      </Async>
      {editing && <EditorModal existing={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onDone={() => void state.reload()} />}
    </>
  );
}
