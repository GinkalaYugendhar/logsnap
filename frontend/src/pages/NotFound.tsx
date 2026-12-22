import { Link } from '../lib/router';
import { Empty } from '../components/ui';

export default function NotFound({ home = '/' }: { home?: string }) {
  return (
    <div className="center">
      <Empty icon="🧭" title="Page not found">
        The page you are looking for does not exist. <Link to={home}>Go back home</Link>
      </Empty>
    </div>
  );
}
