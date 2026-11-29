import { useCallback, useEffect, useState } from 'react'
import { Link, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { getSession, logout } from './api'
import { LoginPage } from './features/auth/LoginPage'
import { AccountScreen } from './features/auth/AccountScreen'
import { AgendaRoute } from './features/agenda/AgendaRoute'
import { AccountSetupPage } from './features/auth/AccountSetupPage'
import { AdminPage } from './features/admin/AdminPage'
import { OwnerSettingsPage } from './features/owner/OwnerSettingsPage'
import { StudioBookingPage, StudioDirectory } from './features/client/CatalogPages'
import { ClientAppointmentsPage } from './features/client/ClientAppointmentsPage'

const areas = {
  OWNER: { path: '/estabelecimento/agenda', title: 'Área do estabelecimento' },
  CLIENT: { path: '/cliente', title: 'Área do cliente' },
  EMPLOYEE: { path: '/equipe', title: 'Área da equipe' },
  SUPER_ADMIN: { path: '/admin', title: 'Administração da plataforma' },
}

export function App() {
  const location = useLocation()
  const [account, setAccount] = useState(null)
  const [restore, setRestore] = useState('loading')
  const [attempt, setAttempt] = useState(0)
  const [logoutPending, setLogoutPending] = useState(false)
  const [logoutError, setLogoutError] = useState('')
  const [loginNotice, setLoginNotice] = useState('')
  const home = areas[account?.role]?.path
  const returnTo = location.state?.from
  const afterClientLogin = account?.role === 'CLIENT' && typeof returnTo === 'string' &&
    returnTo.startsWith('/estabelecimentos/') ? returnTo : home

  useEffect(() => {
    const controller = new AbortController()
    getSession(controller.signal).then(
      (user) => {
        if (controller.signal.aborted) return
        setAccount(user)
        setRestore('ready')
      },
      (error) => {
        if (controller.signal.aborted) return
        setRestore(error.status === 401 ? 'ready' : 'error')
      },
    )
    return () => controller.abort()
  }, [attempt])

  function afterLogin(user) {
    setLoginNotice('')
    setAccount(user)
  }

  const expireSession = useCallback(() => {
    setLoginNotice('Sua sessão expirou. Entre novamente para continuar.')
    setAccount(null)
  }, [])

  async function signOut() {
    setLogoutPending(true)
    setLogoutError('')
    try {
      await logout()
      setAccount(null)
    } catch {
      setLogoutError('Não foi possível sair. Tente novamente.')
    } finally {
      setLogoutPending(false)
    }
  }

  const logoutButton = <>
    <button type="button" className="primary-button" disabled={logoutPending} onClick={signOut}>
      {logoutPending ? 'Saindo…' : 'Sair'}
    </button>
    {logoutError && <p className="notice" role="alert">{logoutError}</p>}
  </>
  const sessionStatus = restore === 'error'
    ? <AccountScreen title="Não foi possível verificar a sessão" message="Confira a conexão com o servidor e tente novamente.">
        <button type="button" className="primary-button" onClick={() => {
          setRestore('loading')
          setAttempt((value) => value + 1)
        }}>Tentar novamente</button>
      </AccountScreen>
    : <AccountScreen title="Verificando sessão" message="Aguarde o carregamento." busy />

  function renderArea(role, page) {
    if (restore !== 'ready') return sessionStatus
    if (!account) return <Navigate to="/login" replace />
    if (account.role !== role) {
      return <AccountScreen title="Acesso restrito" message="Sua conta não tem acesso a esta área.">
        {home && <Link className="text-button" to={home}>Voltar para minha área</Link>}
        {logoutButton}
      </AccountScreen>
    }
    if (role === 'SUPER_ADMIN') return <AdminPage actions={logoutButton} />
    if (role === 'CLIENT') return <ClientAppointmentsPage actions={logoutButton} />
    if (role === 'OWNER' && account.establishmentId != null) {
      if (page === 'settings') return <OwnerSettingsPage actions={logoutButton} />
      return <AgendaRoute key={account.id} onSignOut={signOut} onExpired={expireSession}
        logoutPending={logoutPending} logoutError={logoutError} />
    }
    const message = role === 'OWNER'
      ? 'Esta conta precisa estar vinculada a um estabelecimento para abrir a agenda.'
      : `Olá, ${account.name}. As funcionalidades desta área serão liberadas nas próximas etapas.`
    return <AccountScreen title={areas[role].title} message={message}>{logoutButton}</AccountScreen>
  }

  return (
    <Routes>
      <Route path="/" element={<Navigate to={home || '/login'} replace />} />
      <Route path="/login" element={restore !== 'ready' ? sessionStatus : home
        ? <Navigate to={afterClientLogin} replace />
        : <LoginPage onSignIn={afterLogin} notice={loginNotice || location.state?.notice} />} />
      <Route path="/cadastro" element={<AccountSetupPage />} />
      <Route path="/ativar" element={<AccountSetupPage invite />} />
      <Route path="/estabelecimentos" element={<StudioDirectory account={account} actions={logoutButton} />} />
      <Route path="/estabelecimentos/:slug" element={<StudioBookingPage account={account} actions={logoutButton} />} />
      <Route path="/estabelecimento/configuracao" element={renderArea('OWNER', 'settings')} />
      {Object.entries(areas).map(([role, { path }]) => <Route key={role} path={path} element={renderArea(role)} />)}
      <Route path="*" element={<AccountScreen title="Página não encontrada" message="O endereço informado não está disponível.">
        <Link className="text-button" to={home || '/login'}>Voltar ao início</Link>
      </AccountScreen>} />
    </Routes>
  )
}
