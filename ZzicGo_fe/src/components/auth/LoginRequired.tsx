import { useLocation, useNavigate } from 'react-router-dom';
import { PATH } from '../../constants/paths';
import AuthExpiredModal from './AuthExpiredModal';

export default function LoginRequired() {
  const navigate = useNavigate();
  const location = useLocation();
  return <AuthExpiredModal
    open
    message="마이페이지와 사진 인증은 로그인 후 이용할 수 있어요."
    onClose={() => {
      if (location.key !== 'default') navigate(-1);
      else navigate(PATH.Z1_MAIN, { replace: true });
    }}
    onLogin={() => navigate(PATH.LOGIN, { replace: true })}
  />;
}
