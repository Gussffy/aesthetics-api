import { statuses } from './agendaData'

export function StatusBadge({ status }) {
  const { label, tone } = statuses[status] || { label: 'Indefinido', tone: 'unknown' }
  return <span className={`status-badge ${tone}`}><span className={`dot ${tone}`} />{label}</span>
}
