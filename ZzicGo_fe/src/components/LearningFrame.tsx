import { useLocation } from 'react-router-dom';

export default function LearningFrame({ title, source }: { title: string; source: string }) {
  const { search } = useLocation();
  const params = new URLSearchParams(search);
  params.set('embedded', '1');
  return <iframe className="learning-frame" title={title} src={`${source}?${params}`} />;
}
