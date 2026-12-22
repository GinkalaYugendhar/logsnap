import { useState } from 'react';
import type { FormEvent } from 'react';
import { api } from '../../lib/api';
import { useAsync } from '../../lib/hooks';
import { Async, Avatar, Button, Card, Empty, Modal, PageHead, Select, Stat, Tabs, Textarea, useAction } from '../../components/ui';
import type { FormChange } from '../../components/ui';
import { formatDateTime } from '../../lib/format';
import { AnnouncementsFeed } from '../../components/Announcements';
import type { DirectoryEntry, Kudos, KudosSummary, PageResponse, Post } from '../../types/api';

export const BADGES: ReadonlyArray<string> = ['Team Player', 'Great Job', 'Quality Champion', 'Rising Star', 'Customer Hero', 'Problem Solver'];

function Feed() {
  const [page, setPage] = useState(0);
  const state = useAsync(() => api.get<PageResponse<Post>>('/api/engage/posts', { page, size: 10 }), [page]);
  const [text, setText] = useState('');
  const { run, busy } = useAction();
  const post = async (e: FormEvent) => {
    e.preventDefault();
    if (!text.trim()) return;
    const r = await run(() => api.post('/api/engage/posts', { content: text.trim() }), 'Posted');
    if (r.ok) { setText(''); if (page === 0) void state.reload(); else setPage(0); }
  };
  const like = async (id: number) => {
    const r = await run(() => api.post(`/api/engage/posts/${id}/like`));
    if (r.ok) void state.reload();
  };
  const emptyFeed = <Card><Empty icon="💬" title="No posts yet">Be the first to say hello.</Empty></Card>;
  return (
    <div className="stack">
      <Card>
        <form className="stack sm" onSubmit={post}>
          <Textarea id="post" label="Share something with the team" maxLength={1000} value={text} onChange={(e) => setText(e.target.value)} />
          <div className="row between"><span className="small muted">{text.length}/1000</span><Button type="submit" loading={busy} disabled={!text.trim()}>Post</Button></div>
        </form>
      </Card>
      <Async state={state}>
        {(res) => (
          res.content.length === 0 ? emptyFeed : (
            <>
              {res.content.map((p) => (
                <Card key={p.id}>
                  <article className="post">
                    <div className="row"><Avatar name={p.authorName} /><div><strong>{p.authorName}</strong><div className="small muted">{p.authorDesignation} · {formatDateTime(p.createdAt)}</div></div></div>
                    <p className="post-text">{p.content}</p>
                    <div><Button size="sm" variant={p.likedByMe ? '' : 'secondary'} aria-pressed={p.likedByMe} onClick={() => like(p.id)}>{p.likedByMe ? '❤️' : '🤍'} {p.likes}</Button></div>
                  </article>
                </Card>
              ))}
              <div className="row between">
                <Button size="sm" variant="secondary" disabled={page === 0} onClick={() => setPage(page - 1)}>Newer</Button>
                <span className="small muted">Page {res.page + 1} of {Math.max(res.totalPages, 1)}</span>
                <Button size="sm" variant="secondary" disabled={page + 1 >= res.totalPages} onClick={() => setPage(page + 1)}>Older</Button>
              </div>
            </>
          )
        )}
      </Async>
    </div>
  );
}

interface KudosForm {
  toEmployeeId: string;
  badge: string;
  message: string;
}

function SendKudos({ onClose, onDone }: { onClose: () => void; onDone: () => void }) {
  const dir = useAsync(() => api.get<DirectoryEntry[]>('/api/employee/directory'));
  const [f, setF] = useState<KudosForm>({ toEmployeeId: '', badge: BADGES[0], message: '' });
  const { run, busy } = useAction();
  const set = (k: keyof KudosForm) => (e: FormChange) => setF((s) => ({ ...s, [k]: e.target.value }));
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!f.toEmployeeId || !f.message.trim()) return;
    const r = await run(() => api.post('/api/engage/kudos', { ...f, toEmployeeId: Number(f.toEmployeeId), message: f.message.trim() }), 'Kudos sent!');
    if (r.ok) { onDone(); onClose(); }
  };
  return (
    <Modal title="Send kudos" onClose={onClose} footer={<><Button variant="secondary" onClick={onClose}>Cancel</Button><Button type="submit" form="kudos-form" loading={busy} disabled={!f.toEmployeeId || !f.message.trim()}>Send</Button></>}>
      <form id="kudos-form" className="form-grid" onSubmit={submit}>
        <Select id="to" full label="Colleague" value={f.toEmployeeId} onChange={set('toEmployeeId')} placeholder="Choose a colleague"
          options={(dir.data ?? []).map((d) => ({ value: d.id, label: `${d.name}${d.department ? ` · ${d.department}` : ''}` }))} />
        <Select id="badge" full label="Badge" value={f.badge} onChange={set('badge')} options={BADGES.map((b) => ({ value: b, label: b }))} />
        <Textarea id="msg" full label="Message" maxLength={500} value={f.message} onChange={set('message')} />
      </form>
    </Modal>
  );
}

function KudosTab() {
  const list = useAsync(() => api.get<Kudos[]>('/api/engage/kudos'));
  const summary = useAsync(() => api.get<KudosSummary>('/api/engage/kudos/summary'));
  const [open, setOpen] = useState(false);
  const reload = () => { void list.reload(); void summary.reload(); };
  return (
    <div className="stack">
      <div className="grid cols-3 keep2">
        <Card><Stat label="Received" value={summary.data?.received ?? '-'} /></Card>
        <Card><Stat label="Given" value={summary.data?.given ?? '-'} /></Card>
        <Card className="row between"><span className="muted">Appreciate a colleague</span><Button onClick={() => setOpen(true)}>Send kudos</Button></Card>
      </div>
      <Card title="Recent kudos">
        <Async state={list} empty={<Empty icon="🏅" title="No kudos yet" />}>
          {(rows) => (
            <div className="list">
              {rows.map((k) => (
                <div key={k.id} className="row" style={{ alignItems: 'flex-start' }}>
                  <Avatar name={k.toName} />
                  <div className="grow"><div><strong>{k.fromName}</strong> → <strong>{k.toName}</strong> <span className="badge primary">{k.badge}</span></div>
                    <p>{k.message}</p><span className="small muted">{formatDateTime(k.createdAt)}</span></div>
                </div>
              ))}
            </div>
          )}
        </Async>
      </Card>
      {open && <SendKudos onClose={() => setOpen(false)} onDone={reload} />}
    </div>
  );
}

type EngageTab = 'feed' | 'announcements' | 'kudos';

export default function Engage() {
  const [tab, setTab] = useState<EngageTab>('feed');
  return (
    <>
      <PageHead title="Engage" subtitle="Connect with your colleagues.">
        <Tabs<EngageTab> value={tab} onChange={setTab} tabs={[{ value: 'feed', label: 'Feed' }, { value: 'announcements', label: 'Announcements' }, { value: 'kudos', label: 'Kudos' }]} />
      </PageHead>
      {tab === 'feed' && <Feed />}
      {tab === 'announcements' && <AnnouncementsFeed />}
      {tab === 'kudos' && <KudosTab />}
    </>
  );
}
