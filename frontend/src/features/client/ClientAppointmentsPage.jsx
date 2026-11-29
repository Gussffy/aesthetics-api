import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { PortalLayout, RemoteStatus } from '../../components/PortalLayout'
import { useRemote } from '../../hooks/useRemote'
import { AppointmentDetails } from '../agenda/AppointmentDetails'
import { formatPrice, formatSchedule, isUpcoming } from '../agenda/agendaData'
import { StatusBadge } from '../agenda/StatusBadge'
import { clientLinks } from './CatalogPages'

export function ClientAppointmentsPage({ actions }) {
  const appointments = useRemote('/web/appointments/mine')
  const location = useLocation()
  const [history, setHistory] = useState(false)
  const [selected, setSelected] = useState(null)
  const all = appointments.data || []
  const upcoming = item => isUpcoming(item.scheduledAt) && ['PENDING', 'CONFIRMED'].includes(item.status)
  const visible = all.filter(item => upcoming(item) !== history)
  const details = all.find(item => item.id === selected)

  return <PortalLayout title="Meus agendamentos" description="Acompanhe confirmações e gerencie seus próximos horários."
    links={clientLinks} actions={actions}>
    {location.state?.notice && <p className="portal-note" role="status">{location.state.notice}</p>}
    <RemoteStatus resource={appointments} label="agendamentos" />
    <section className="portal-card">
      <div className="portal-section-head">
        <div className="inline-actions" aria-label="Filtro de agendamentos">
          <button type="button" className="secondary-button" aria-pressed={!history} onClick={() => setHistory(false)}>Próximos</button>
          <button type="button" className="secondary-button" aria-pressed={history} onClick={() => setHistory(true)}>Histórico</button>
          <button type="button" className="secondary-button" disabled={appointments.loading} onClick={appointments.reload}>Atualizar</button>
        </div>
        <Link className="primary-button" to="/estabelecimentos">Novo agendamento</Link>
      </div>
      {appointments.data && visible.length === 0 && <p className="portal-note">
        {history ? 'Seu histórico ainda está vazio.' : 'Você não tem próximos agendamentos.'}
      </p>}
      <ul className="portal-list">{visible.map(item => <li key={item.id}>
        <div><strong>{item.serviceName}</strong><p>{item.establishmentName} · {item.branchName}</p>
          <p>{formatSchedule(item.scheduledAt)} · {formatPrice(item.servicePrice)}</p><StatusBadge status={item.status} /></div>
        <button type="button" className="secondary-button" onClick={() => setSelected(item.id)}>Ver detalhes</button>
      </li>)}</ul>
    </section>
    {details && <AppointmentDetails role="CLIENT" appointment={details} onClose={() => setSelected(null)}
      onChange={updated => appointments.replace(items => items.map(item => item.id === updated.id ? updated : item))} />}
  </PortalLayout>
}
