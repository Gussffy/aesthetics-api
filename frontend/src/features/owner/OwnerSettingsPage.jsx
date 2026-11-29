import { useState } from 'react'
import { mutate } from '../../api'
import { useRemote } from '../../hooks/useRemote'
import { PortalLayout, RemoteStatus } from '../../components/PortalLayout'
import { formatPrice } from '../agenda/agendaData'

const days = ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom']
const clock = value => value.slice(0, 5)

function BranchForm({ branch, busy, onSave, onClear }) {
  return <form className="portal-form" onSubmit={event => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const workingDays = form.getAll('days').reduce((mask, day) => mask | (1 << Number(day)), 0)
    onSave('/web/owner/branches', branch, {
      name: form.get('name'), address: form.get('address'), opensAt: form.get('opensAt'),
      closesAt: form.get('closesAt'), workingDays, active: form.has('active'),
    })
  }}>
    <label>Nome da unidade<input name="name" required maxLength="120" defaultValue={branch?.name} /></label>
    <label>Endereço<input name="address" required maxLength="240" defaultValue={branch?.address} /></label>
    <div className="form-pair">
      <label>Abertura<input name="opensAt" type="time" required defaultValue={clock(branch?.opensAt || '09:00')} /></label>
      <label>Fechamento<input name="closesAt" type="time" required defaultValue={clock(branch?.closesAt || '18:00')} /></label>
    </div>
    <fieldset className="compact-fieldset"><legend>Dias de funcionamento</legend>
      <div className="day-options">{days.map((day, i) => <label key={day}>
        <input type="checkbox" name="days" value={i} defaultChecked={Boolean((branch?.workingDays ?? 63) & (1 << i))} /> {day}
      </label>)}</div>
    </fieldset>
    <label className="check-label"><input name="active" type="checkbox" defaultChecked={branch?.active ?? true} /> Unidade ativa</label>
    <div className="inline-actions"><button className="primary-button" disabled={busy}>Salvar unidade</button>
      {branch && <button className="secondary-button" type="button" onClick={onClear}>Cancelar edição</button>}</div>
  </form>
}

function ServiceForm({ service, busy, onSave, onClear }) {
  return <form className="portal-form" onSubmit={event => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    onSave('/web/owner/services', service, {
      name: form.get('name'), description: form.get('description'), category: form.get('category'),
      price: Number(form.get('price')), durationMinutes: Number(form.get('durationMinutes')), active: form.has('active'),
    })
  }}>
    <label>Nome do serviço<input name="name" required maxLength="120" defaultValue={service?.name} /></label>
    <label>Categoria<input name="category" required maxLength="80" defaultValue={service?.category} /></label>
    <label>Descrição<textarea name="description" maxLength="1000" rows="2" defaultValue={service?.description || ''} /></label>
    <div className="form-pair">
      <label>Preço (R$)<input name="price" type="number" required min="0" max="99999999.99" step="0.01" defaultValue={service?.price} /></label>
      <label>Duração (min)<input name="durationMinutes" type="number" required min="15" max="480" defaultValue={service?.durationMinutes || 30} /></label>
    </div>
    <label className="check-label"><input name="active" type="checkbox" defaultChecked={service?.active ?? true} /> Serviço ativo</label>
    <div className="inline-actions"><button className="primary-button" disabled={busy}>Salvar serviço</button>
      {service && <button className="secondary-button" type="button" onClick={onClear}>Cancelar edição</button>}</div>
  </form>
}

export function OwnerSettingsPage({ actions }) {
  const settings = useRemote('/web/owner/settings')
  const [editBranch, setEditBranch] = useState(null)
  const [editService, setEditService] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [revision, setRevision] = useState(0)
  const config = settings.data

  async function save(path, item, body) {
    await update(async () => {
      await mutate(item ? `${path}/${item.id}` : path, body, item ? 'PUT' : 'POST')
      if (path.endsWith('/branches')) setEditBranch(null)
      else setEditService(null)
      setRevision(value => value + 1)
    })
  }

  async function update(operation) {
    setBusy(true)
    setError('')
    setMessage('')
    try {
      await operation()
      settings.reload()
      setMessage('Alterações salvas.')
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  return <PortalLayout title="Unidades e serviços" description="Configure os horários e escolha quais serviços cada unidade oferece."
    links={[{ to: '/estabelecimento/agenda', label: 'Agenda' }, { to: '/estabelecimento/configuracao', label: 'Configuração' }]} actions={actions}>
    <RemoteStatus resource={settings} label="configurações" />
    {error && <p className="notice" role="alert">{error}</p>}
    {message && <p className="portal-note" role="status">{message}</p>}
    {config && <>
      <div className="portal-grid">
        <section className="portal-card">
          <h2>{editBranch ? 'Editar unidade' : 'Nova unidade'}</h2>
          <BranchForm key={`${editBranch?.id}/${revision}`} branch={editBranch} busy={busy} onSave={save} onClear={() => setEditBranch(null)} />
          <ul className="portal-list">{config.branches.map(branch => <li key={branch.id}>
            <div><strong>{branch.name}</strong><p>{branch.address} · {clock(branch.opensAt)}–{clock(branch.closesAt)}</p>
              {!branch.active && <p>Unidade inativa</p>}</div>
            <button type="button" className="secondary-button" disabled={busy} onClick={() => setEditBranch(branch)}>Editar unidade</button>
          </li>)}</ul>
        </section>
        <section className="portal-card">
          <h2>{editService ? 'Editar serviço' : 'Novo serviço'}</h2>
          <ServiceForm key={`${editService?.id}/${revision}`} service={editService} busy={busy} onSave={save} onClear={() => setEditService(null)} />
          <ul className="portal-list">{config.services.map(service => <li key={service.id}>
            <div><strong>{service.name}</strong><p>{formatPrice(service.price)} · {service.durationMinutes} min{service.active ? '' : ' · Inativo'}</p></div>
            <button type="button" className="secondary-button" disabled={busy} onClick={() => setEditService(service)}>Editar serviço</button>
          </li>)}</ul>
        </section>
      </div>
      <section className="portal-card">
        <h2>Serviços por unidade</h2>
        {!config.branches.length || !config.services.length ? <p className="portal-note">Cadastre pelo menos uma unidade e um serviço para vinculá-los.</p> :
          <div className="portal-grid assignment-grid">{config.branches.map(branch =>
            <fieldset key={branch.id} className="compact-fieldset"><legend>{branch.name}</legend>
              {config.services.map(service => <label className="check-label" key={service.id}>
                <input type="checkbox" disabled={busy} checked={branch.serviceIds.includes(service.id)} onChange={event => {
                  const active = event.target.checked
                  void update(() => mutate(`/web/owner/branches/${branch.id}/services/${service.id}`, { active }, 'PUT'))
                }} /> {service.name}{service.active ? '' : ' (inativo)'}
              </label>)}
            </fieldset>)}</div>}
      </section>
    </>}
  </PortalLayout>
}
