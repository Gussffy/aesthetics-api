import { useState } from 'react'
import { mutate } from '../../api'
import { useRemote } from '../../hooks/useRemote'
import { RemoteStatus } from '../../components/PortalLayout'
import { clinicToday, isUpcoming } from './agendaData'

export function AppointmentActions({ appointment, role, onChange }) {
  const [date, setDate] = useState('')
  const [changing, setChanging] = useState(false)
  const [cancel, setCancel] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [result, setResult] = useState('')
  const path = `/web/appointments/${appointment.id}`
  const times = useRemote(changing && date ? `${path}/slots?day=${date}` : null)
  const owner = role === 'OWNER'
  const active = ['PENDING', 'CONFIRMED'].includes(appointment.status)
  const future = isUpcoming(appointment.scheduledAt)

  async function apply(action, body, message) {
    setError('')
    setResult('')
    setBusy(true)
    try {
      const updated = await mutate(`${path}/${action}`, body, 'PATCH')
      setChanging(false)
      setCancel(false)
      setResult(message)
      onChange(updated)
    } catch (failure) {
      setError(failure.message)
      if (action === 'reschedule' && failure.status === 409) times.reload()
    } finally {
      setBusy(false)
    }
  }

  return <div className="appointment-controls">
    {active && <div className="inline-actions">
      {owner && future && appointment.status === 'PENDING' && <button className="secondary-button" type="button" disabled={busy}
        onClick={() => apply('status', { status: 'CONFIRMED' }, 'Horário confirmado.')}>Confirmar horário</button>}
      {owner && !future && appointment.status === 'CONFIRMED' && <button className="secondary-button" type="button" disabled={busy}
        onClick={() => apply('status', { status: 'COMPLETED' }, 'Atendimento concluído.')}>Concluir atendimento</button>}
      {future && <button className="secondary-button" type="button" disabled={busy} onClick={() => {
        setCancel(false)
        setChanging(!changing)
        if (!date) setDate(appointment.scheduledAt.slice(0, 10))
      }}>Reagendar</button>}
      {(owner || future) && <button className="danger-button" type="button" disabled={busy} onClick={() => {
        setChanging(false)
        setCancel(!cancel)
      }}>Cancelar agendamento</button>}
    </div>}
    {cancel && <div className="portal-note"><p>Cancelar e liberar este horário?</p>
      <button className="danger-button" type="button" disabled={busy}
        onClick={() => apply('status', { status: 'CANCELLED' }, 'Agendamento cancelado.')}>Confirmar cancelamento</button></div>}
    {changing && <form className="portal-form" onSubmit={event => {
      event.preventDefault()
      const scheduledAt = new FormData(event.currentTarget).get('scheduledAt')
      void apply('reschedule', { scheduledAt }, 'Agendamento atualizado.')
    }}>
      <label>Nova data<input type="date" min={clinicToday()} required value={date} onChange={event => setDate(event.target.value)} /></label>
      <RemoteStatus resource={times} label="horários" />
      {times.data?.length === 0 && <p>Nenhum horário disponível nesta data.</p>}
      {times.data?.length > 0 && <>
        <label>Novo horário<select name="scheduledAt" key={date} required defaultValue="">
          <option value="" disabled>Selecione um horário</option>
          {times.data.map(time => <option key={time} value={time}>{time.slice(11, 16)}</option>)}
        </select></label>
        <button className="primary-button" disabled={busy}>Salvar novo horário</button>
      </>}
    </form>}
    {error && <p className="notice" role="alert">{error}</p>}
    {result && <p className="portal-note" role="status">{result}</p>}
  </div>
}
