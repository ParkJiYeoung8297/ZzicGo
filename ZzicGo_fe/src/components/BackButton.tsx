import { FiArrowLeft } from 'react-icons/fi';
import { useLocation, useNavigate } from 'react-router-dom';

export default function BackButton({ fallback, className = '' }: { fallback: string; className?: string }) {
  const location = useLocation();
  const navigate = useNavigate();
  return <button type="button" className={`app-icon-button ${className}`} aria-label="뒤로 가기" onClick={() => {
    if (location.key !== 'default') navigate(-1);
    else navigate(fallback, { replace: true });
  }}><FiArrowLeft aria-hidden="true" /></button>;
}
