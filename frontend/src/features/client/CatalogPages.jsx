import { useRef, useState } from 'react'
import { ArrowUpRight } from 'lucide-react'
import { Link, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { PortalLayout, RemoteStatus } from '../../components/PortalLayout'
import { useRemote } from '../../hooks/useRemote'
import { mutate } from '../../api'
import { clinicToday, formatPrice } from '../agenda/agendaData'

export const clientLinks = [
  { to: '/estabelecimentos', label: 'Estabelecimentos' },
  { to: '/cliente', label: 'Meus agendamentos' },
]

function PublicActions({ account, actions }) {
  return account ? actions : <><Link to="/login">Entrar</Link><Link to="/cadastro">Criar conta</Link></>
}

export function StudioDirectory({ account, actions }) {
  const studios = useRemote('/web/public/establishments')
  return <PortalLayout title="Encontre um estabelecimento" description="Veja os serviços e escolha um horário para o seu atendimento."
    links={account?.role === 'CLIENT' ? clientLinks : []} actions={<PublicActions account={account} actions={actions} />}>
    <RemoteStatus resource={studios} label="estabelecimentos" />
    {studios.data?.length === 0 && <p className="portal-note">Nenhum estabelecimento está disponível no momento.</p>}
    <div className="portal-grid">{studios.data?.map(studio => <article className="portal-card studio-card" key={studio.id}>
      <h2>{studio.name}</h2>
      <Link className="secondary-button" to={`/estabelecimentos/${studio.slug}`}>
        Ver serviços e horários <ArrowUpRight size={16} aria-hidden="true" />
      </Link>
    </article>)}</div>
  </PortalLayout>
}

export function StudioBookingPage({ account, actions }) {
  const { slug } = useParams()
  const location = useLocation()
  const navigate = useNavigate()
  const [search, setSearch] = useSearchParams()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const intent = useRef(null)
  const path = `/web/public/establishments/${encodeURIComponent(slug)}`
  const catalog = useRemote(path)
  const data = catalog.data
  const branch = data?.branches.find(item => String(item.id) === search.get('unidade'))
  const service = branch && data?.services.find(item => branch.serviceIds.includes(item.id) && String(item.id) === search.get('servico'))
  const date = search.get('data') || ''
  const slots = useRemote(branch && service && date ? `${path}/slots?branchId=${branch.id}&serviceId=${service.id}&day=${encodeURIComponent(date)}` : null)
  const returnTo = location.pathname + location.search

  function select(key, value) {
    setError('')
    const next = new URLSearchParams(search)
    if (value) next.set(key, value)
    else next.delete(key)
    if (key === 'unidade') next.delete('servico')
    setSearch(next, { replace: true })
  }

  async function reserve(event) {
    event.preventDefault()
    const scheduledAt = new FormData(event.currentTarget).get('scheduledAt')
    const shot = `${branch.id}/${service.id}/${scheduledAt}`
    if (intent.current?.shot !== shot) intent.current = { shot, key: globalThis.crypto.randomUUID() }
    setError('')
    setBusy(true)
    try {
      await mutate('/web/appointments', { branchId: branch.id, serviceId: service.id, scheduledAt, requestKey: intent.current.key })
      navigate('/cliente', { state: { notice: 'Agendamento solicitado. Você pode acompanhar a confirmação nesta página.' } })
    } catch (failure) {
      setError(failure.message)
      if (failure.status === 409) slots.reload()
    } finally {
      setBusy(false)
    }
  }

  return <PortalLayout title={data?.studio.name || 'Agendar atendimento'}
    description="Escolha a unidade, o serviço e um dos horários livres."
    links={clientLinks.filter(item => account?.role === 'CLIENT' || item.to === '/estabelecimentos')}
    actions={<PublicActions account={account} actions={actions} />}>
    <RemoteStatus resource={catalog} label="catálogo" />
    {data?.branches.length === 0 && <p className="portal-note">Este estabelecimento ainda não publicou serviços para agendamento.</p>}
    {data?.branches.length > 0 && <div className="portal-grid">
      <section className="portal-card">
        <h2>Escolha o atendimento</h2>
        <form className="portal-form" onSubmit={reserve}>
          <label>Unidade<select value={branch?.id || ''} onChange={event => select('unidade', event.target.value)}>
            <option value="">Selecione uma unidade</option>
            {data.branches.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select></label>
          {branch?.address && <p>{branch.address}</p>}
          {branch && <label>Serviço<select value={service?.id || ''} onChange={event => select('servico', event.target.value)}>
            <option value="">Selecione um serviço</option>
            {data.services.filter(item => branch.serviceIds.includes(item.id)).map(item => <option value={item.id} key={item.id}>{item.name}</option>)}
          </select></label>}
          {service && <label>Data<input value={date} type="date" min={clinicToday()} onChange={event => select('data', event.target.value)} /></label>}
          <RemoteStatus resource={slots} label="horários" />
          {slots.data?.length === 0 && <p className="portal-note">Nenhum horário livre nesta data. Escolha outro dia.</p>}
          {slots.data?.length > 0 && <label>Horário<select key={`${branch.id}/${service.id}/${date}`} name="scheduledAt" defaultValue="" required>
            <option value="" disabled>Selecione um horário</option>
            {slots.data.map(slot => <option key={slot} value={slot}>{slot.slice(11, 16)}</option>)}
          </select></label>}
          {error && <p className="notice" role="alert">{error}</p>}
          {slots.data?.length > 0 && (account?.role === 'CLIENT'
            ? <button className="primary-button" disabled={busy}>{busy ? 'Reservando…' : 'Solicitar agendamento'}</button>
            : account ? <p className="portal-note">A reserva está disponível para contas de cliente.</p>
              : <Link className="secondary-button" to="/login" state={{ from: returnTo }}>Entrar para reservar</Link>)}
        </form>
      </section>
      <section className="portal-card">
        <h2>Resumo do atendimento</h2>
        {service ? <>
          <p><strong>{service.name}</strong></p>
          {service.description && <p>{service.description}</p>}
          <p>{formatPrice(service.price)} · {service.durationMinutes} min</p>
          <p className="portal-note">A solicitação fica pendente até o estabelecimento confirmar. Horários de Brasília.</p>
        </> : <p className="portal-note">Selecione um serviço para ver seu preço e duração.</p>}
      </section>
    </div>}
  </PortalLayout>
}
