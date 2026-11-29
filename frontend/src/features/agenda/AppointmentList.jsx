import { useState } from 'react'
import { ArrowUpRight, CalendarDays, ChevronLeft, ChevronRight, Search } from 'lucide-react'
import { formatPrice, formatSchedule, normalize, statuses } from './agendaData'
import { AppointmentDetails } from './AppointmentDetails'
import { StatusBadge } from './StatusBadge'

const pageSize = 8
const dayFormat = new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'long' })

export function AppointmentList({ appointments, selectedDate, today, onClearDate, onToday, onChange }) {
  const [query, setQuery] = useState('')
  const [service, setService] = useState('')
  const [branch, setBranch] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(1)
  const [checked, setChecked] = useState([])
  const [detailsId, setDetails] = useState(null)
  const details = appointments.find(item => item.id === detailsId)
  const branches = [...new Map(appointments.map(item => [item.branchId, item.branchName]))]
  const services = [...new Set(appointments.map((item) => item.serviceName))].sort((a, b) => a.localeCompare(b, 'pt-BR'))
  const term = normalize(query.trim())

  const filtered = appointments.filter((item) => (
    (!branch || String(item.branchId) === branch) &&
    (!selectedDate || item.scheduledAt.startsWith(selectedDate)) &&
    (!service || item.serviceName === service) &&
    (!status || item.status === status) &&
    normalize(`${item.clientName} ${item.serviceName}`).includes(term)
  )).sort((a, b) => a.scheduledAt.localeCompare(b.scheduledAt) || a.id - b.id)
  const pageCount = Math.max(1, Math.ceil(filtered.length / pageSize))
  const currentPage = Math.min(page, pageCount)
  const rows = filtered.slice((currentPage - 1) * pageSize, currentPage * pageSize)
  const dateLabel = selectedDate ? dayFormat.format(new Date(`${selectedDate}T12:00:00`)) : 'Mês inteiro'

  function resetFilters() {
    setBranch('')
    setQuery('')
    setService('')
    setStatus('')
    setPage(1)
    onClearDate()
  }

  function toggle(id) {
    setChecked((items) => items.includes(id) ? items.filter((item) => item !== id) : [...items, id])
  }

  return (
    <section className="appointment-section" aria-labelledby="appointment-heading">
      <div className="list-heading">
        <div>
          <h2 id="appointment-heading">Lista de agendamentos</h2>
          <p aria-live="polite">{dateLabel} <span aria-hidden="true">·</span> {filtered.length} {filtered.length === 1 ? 'agendamento' : 'agendamentos'}</p>
        </div>
        <div className="filters">
          <select aria-label="Filtrar por unidade" value={branch} onChange={event => { setBranch(event.target.value); setPage(1) }}>
            <option value="">Unidades</option>
            {branches.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
          </select>
          <div className="search-field">
            <Search size={17} aria-hidden="true" />
            <input type="search" aria-label="Buscar cliente ou serviço" placeholder="Buscar cliente ou serviço"
              value={query} onChange={(event) => { setQuery(event.target.value); setPage(1) }} />
          </div>
          <div className="date-filter">
            <CalendarDays size={16} aria-hidden="true" />
            <select aria-label="Filtrar por data" value={selectedDate === today ? 'today' : selectedDate ? 'selected' : 'month'}
              onChange={(event) => { setPage(1); event.target.value === 'today' ? onToday() : onClearDate() }}>
              <option value="month">Mês inteiro</option>
              <option value="today">Hoje</option>
              {selectedDate && selectedDate !== today && <option value="selected" disabled>{dateLabel}</option>}
            </select>
          </div>
          <select aria-label="Filtrar por serviço" value={service} onChange={(event) => { setService(event.target.value); setPage(1) }}>
            <option value="">Serviços</option>
            {services.map((name) => <option key={name}>{name}</option>)}
          </select>
          <select aria-label="Filtrar por status" value={status} onChange={(event) => { setStatus(event.target.value); setPage(1) }}>
            <option value="">Status</option>
            {Object.entries(statuses).map(([value, { label }]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </div>
      </div>
      {checked.length > 0 && (
        <div className="selection-summary"><span>{checked.length} {checked.length === 1 ? 'selecionado' : 'selecionados'}</span>
          <button type="button" onClick={() => setChecked([])}>Limpar seleção</button></div>
      )}
      {rows.length ? (
        <div className="table-shell" role="region" aria-label="Tabela de agendamentos" tabIndex="0">
          <table>
            <thead><tr>
              <th scope="col"><span className="sr-only">Seleção</span></th>
              <th scope="col">Nº</th>
              <th scope="col">Cliente</th>
              <th scope="col">Serviço</th>
              <th scope="col">Data e hora</th>
              <th scope="col">Valor do serviço</th>
              <th scope="col">Status</th>
              <th scope="col"><span className="sr-only">Ações</span></th>
            </tr></thead>
            <tbody>{rows.map((item) => (
              <tr key={item.id} className={checked.includes(item.id) ? 'is-checked' : undefined}>
                <td><input type="checkbox" aria-label={`Selecionar agendamento ${item.id} de ${item.clientName}`}
                  checked={checked.includes(item.id)} onChange={() => toggle(item.id)} /></td>
                <td className="appointment-number">{String(item.id).padStart(2, '0')}</td>
                <th scope="row">{item.clientName}</th>
                <td>{item.serviceName}</td>
                <td className="nowrap">{formatSchedule(item.scheduledAt)}</td>
                <td className="nowrap">{formatPrice(item.servicePrice)}</td>
                <td><StatusBadge status={item.status} /></td>
                <td><button type="button" className="icon-button row-action" aria-label={`Ver detalhes do agendamento ${item.id} de ${item.clientName}`}
                  onClick={() => setDetails(item.id)}><ArrowUpRight size={19} /></button></td>
              </tr>
            ))}</tbody>
          </table>
        </div>
      ) : (
        <div className="empty-state">
          <CalendarDays size={24} aria-hidden="true" />
          <h3>Nenhum agendamento encontrado</h3>
          <p>{appointments.length ? 'Experimente mudar a data ou limpar os filtros.' : 'Escolha outro mês no calendário para consultar a agenda.'}</p>
          {appointments.length > 0 && <button className="text-button" type="button" onClick={resetFilters}>Limpar filtros</button>}
        </div>
      )}
      {rows.length > 0 && <nav className="pagination" aria-label="Paginação dos agendamentos">
        <button type="button" disabled={currentPage === 1} onClick={() => setPage(currentPage - 1)}><ChevronLeft size={16} /> Anterior</button>
        <span aria-live="polite">Página {currentPage} de {pageCount}</span>
        <button type="button" disabled={currentPage === pageCount} onClick={() => setPage(currentPage + 1)}>Próxima <ChevronRight size={16} /></button>
      </nav>}
      {details && <AppointmentDetails appointment={details} onClose={() => setDetails(null)} onChange={onChange} />}
    </section>
  )
}
