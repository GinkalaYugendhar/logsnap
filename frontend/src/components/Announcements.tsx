import type { ReactNode } from 'react';
import { api } from '../lib/api';
import { useAsync } from '../lib/hooks';
import { Async, Card, Empty } from './ui';
import { formatDateTime } from '../lib/format';
import type { Announcement } from '../types/api';

/** One announcement. `actions` is optional (admin buttons). */
export function AnnouncementItem({ a, actions }: { a: Announcement; actions?: ReactNode }) {
  return (
    <article className="announcement">
      <div className="row between">
        <strong>{a.pinned && <span title="Pinned" aria-label="Pinned">📌 </span>}{a.title}</strong>
        {actions}
      </div>
      <p className="post-text">{a.body}</p>
      <span className="small muted">{a.authorName} · {formatDateTime(a.createdAt)}</span>
    </article>
  );
}

/** Full list for the Engage page. */
export function AnnouncementsFeed() {
  const state = useAsync(() => api.get<Announcement[]>('/api/announcements'));
  return (
    <Async state={state} empty={<Card><Empty icon="📢" title="No announcements yet">HR will post company news here.</Empty></Card>}>
      {(rows) => (
        <div className="stack">
          {rows.map((a) => <Card key={a.id}><AnnouncementItem a={a} /></Card>)}
        </div>
      )}
    </Async>
  );
}
