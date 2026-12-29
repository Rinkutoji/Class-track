import { ROLE_LABELS } from '../constants/roles.js';
import DetailList from './DetailList.jsx';

export default function AccountCard({ account }) {
  return (
    <DetailList
      title="Your account"
      items={[
        ['Full name', account.fullName],
        ['Username', account.username],
        ['Role', ROLE_LABELS[account.role]],
        ['Email', account.email],
        ['Phone', account.phone],
      ]}
    />
  );
}
