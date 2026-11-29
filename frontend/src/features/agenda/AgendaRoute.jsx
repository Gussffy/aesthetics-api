import { useEffect, useState } from 'react'
import { getAgenda } from '../../api'
import { AccountScreen } from '../auth/AccountScreen'
import { AgendaPage } from './AgendaPage'

export function AgendaRoute({ onExpired, onSignOut, logoutPending, logoutError }) {
  const [result, setResult] = useState({ status: 'loading' })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    getAgenda(controller.signal).then(
      (appointments) => {
        if (!controller.signal.aborted) setResult({ status: 'ready', appointments, revision: attempt })
      },
      (error) => {
        if (controller.signal.aborted) return
        if (error.status === 401) {
          onExpired()
          return
        }
        setResult({ status: error.status === 403 ? 'forbidden' : 'error' })
      },
    )
    return () => controller.abort()
  }, [attempt, onExpired])

  if (result.status === 'loading') {
    return <AccountScreen title="Carregando agenda" message="Aguarde o carregamento dos agendamentos." busy />
  }

  if (result.status !== 'ready') {
    const forbidden = result.status === 'forbidden'
    return <AccountScreen title={forbidden ? 'Acesso restrito' : 'Não foi possível carregar a agenda'}
      message={forbidden ? 'Sua conta não tem acesso à agenda deste estabelecimento.' : 'Confira a conexão e tente novamente.'}>
      {!forbidden && <button type="button" className="primary-button" onClick={() => {
        setResult({ status: 'loading' })
        setAttempt((value) => value + 1)
      }}>Tentar novamente</button>}
      <button type="button" className="text-button" disabled={logoutPending} onClick={onSignOut}>
        {logoutPending ? 'Saindo…' : 'Sair'}
      </button>
      {logoutError && <p className="notice" role="alert">{logoutError}</p>}
    </AccountScreen>
  }

  return <AgendaPage appointments={result.appointments} onSignOut={onSignOut}
    logoutPending={logoutPending} logoutError={logoutError}
    refreshing={result.revision !== attempt} onRefresh={() => setAttempt(value => value + 1)}
    onChange={updated => setResult(previous => ({ ...previous,
      appointments: previous.appointments.map(item => item.id === updated.id ? updated : item),
    }))} />
}
