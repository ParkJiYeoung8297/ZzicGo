import GeneralModal from '../GeneralModal';
import { clearTokens } from '../../utils/authStorage';

interface Props {
  open: boolean;
  onClose: () => void;
  onLogin?: () => void;
  message?: string;
}

export default function AuthExpiredModal({ open, onClose, onLogin, message = '서비스를 이용하려면 다시 로그인해주세요.' }: Props) {
  const handleLogin = () => {
    if (onLogin) {
      onLogin();
      return;
    }
    clearTokens();
    window.location.href = '/login';
  };

  return <GeneralModal open={open} onClose={onClose}>
    <div className="text-center" role="dialog" aria-modal="true" aria-labelledby="login-required-title">
      <h2 id="login-required-title" className="mb-3 text-xl font-bold text-gray-800">로그인이 필요합니다</h2>
      <p className="mb-6 text-sm leading-relaxed text-gray-500">{message}</p>
      <div className="flex gap-3">
        <button type="button" onClick={onClose} className="flex-1 rounded-xl bg-gray-200 py-3 text-sm text-gray-700">닫기</button>
        <button type="button" onClick={handleLogin} className="app-primary-button flex-1 rounded-xl bg-blue-600 py-3 text-sm font-semibold text-white hover:bg-blue-700">로그인하러 가기</button>
      </div>
    </div>
  </GeneralModal>;
}
