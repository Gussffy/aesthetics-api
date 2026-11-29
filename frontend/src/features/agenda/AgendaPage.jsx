import { useEffect, useRef, useState } from 'react'
import { RefreshCw } from 'lucide-react'
import { Sidebar } from '../../components/Sidebar'
import { AgendaCalendar } from './AgendaCalendar'
import { AppointmentList } from './AppointmentList'
import { AttendanceChart } from './AttendanceChart'
import { clinicToday, dateKey } from './agendaData'

function startOfMonth(date) {
  return new Date(date.getFullYear(), date.getMonth(), 1)
}

export function AgendaPage({ appointments, onSignOut, logoutPending, logoutError, onChange, refreshing, onRefresh }) {
  const [today] = useState(() => new Date(`${clinicToday()}T12:00:00`))
  const [month, setMonth] = useState(() => startOfMonth(today))
  const [selected, setSelected] = useState('')
  const title = useRef(null)
  const visibleMonth = dateKey(month).slice(0, 7)
  const monthAppointments = appointments.filter((item) => item.scheduledAt.startsWith(visibleMonth))

  useEffect(() => {
    window.scrollTo(0, 0)
    title.current.focus({ preventScroll: true })
  }, [])

  function changeMonth(delta) {
    setMonth(new Date(month.getFullYear(), month.getMonth() + delta, 1))
    setSelected('')
  }

  function selectDay(day) {
    const key = dateKey(day)
    setMonth(startOfMonth(day))
    setSelected(key === selected ? '' : key)
  }

  function selectToday() {
    setMonth(startOfMonth(today))
    setSelected(dateKey(today))
  }

  return (
    <div className="app-layout">
      <a className="skip-link" href="#agenda">Ir para a agenda</a>
      <Sidebar onSignOut={onSignOut} logoutPending={logoutPending} />
      <main id="agenda" className="workspace" tabIndex="-1">
        <header className="page-heading">
          <div><p className="eyebrow">ESTABELECIMENTO</p><h1 tabIndex="-1" ref={title}>Agenda</h1>
            <p>Acompanhe os agendamentos do seu estabelecimento.</p></div>
          <button className="secondary-button" type="button" disabled={refreshing} onClick={onRefresh}>
            <RefreshCw size={16} aria-hidden="true" /> {refreshing ? 'Atualizando…' : 'Atualizar agenda'}
          </button>
        </header>
        {logoutError && <p className="notice agenda-notice" role="alert">{logoutError}</p>}
        <div className="overview">
          <AttendanceChart appointments={monthAppointments} />
          <AgendaCalendar month={month} selected={selected} today={dateKey(today)} appointments={appointments}
            onMonth={changeMonth} onDay={selectDay} />
        </div>
        <AppointmentList key={`${visibleMonth}/${selected}`} appointments={monthAppointments} selectedDate={selected} today={dateKey(today)}
          onClearDate={() => setSelected('')} onToday={selectToday} onChange={onChange} />
      </main>
    </div>
  )
}
