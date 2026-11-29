import { useEffect, useRef } from 'react'
import { X } from 'lucide-react'
import { formatPrice, formatSchedule } from './agendaData'
import { StatusBadge } from './StatusBadge'
import { AppointmentActions } from './AppointmentActions'

export function AppointmentDetails({ appointment, onClose, onChange, role = 'OWNER' }) {
  const dialog = useRef(null)

  useEffect(() => {
    const element = dialog.current
    element.showModal()
    return () => element.close()
  }, [])

  function close() {
    dialog.current.close()
    onClose()
  }

  return (
    <dialog ref={dialog} className="details-dialog" aria-labelledby="details-title"
      onCancel={(event) => { event.preventDefault(); close() }}>
      <header>
        <div><p className="eyebrow">AGENDAMENTO #{appointment.id}</p><h2 id="details-title">{role === 'OWNER' ? appointment.clientName : appointment.establishmentName}</h2></div>
        <button type="button" className="icon-button" aria-label="Fechar detalhes" onClick={close}><X size={22} /></button>
      </header>
      <dl>
        <div><dt>Serviço</dt><dd>{appointment.serviceName}</dd></div>
        <div><dt>Unidade</dt><dd>{appointment.branchName}</dd></div>
        <div><dt>Data e hora</dt><dd>{formatSchedule(appointment.scheduledAt)}</dd></div>
        <div><dt>Valor do serviço</dt><dd>{formatPrice(appointment.servicePrice)}</dd></div>
        <div><dt>Status</dt><dd><StatusBadge status={appointment.status} /></dd></div>
      </dl>
      <AppointmentActions appointment={appointment} role={role} onChange={onChange} />
    </dialog>
  )
}
