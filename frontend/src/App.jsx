import { lazy, Suspense, useEffect, useState } from 'react'
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import Landing from './pages/Landing'
import Auth from './pages/Auth'
import { current, remember } from './api/client'
import './workspace.css'

const Workspace = lazy(() => import('./pages/Workspace'))

export default function App() {
  const [account, setAccount] = useState(current)
  const [expired, setExpired] = useState(false)
  const navigate = useNavigate()
  useEffect(() => {
    const endSession = () => { setAccount(null); setExpired(true); navigate('/login', { replace:true }) }
    window.addEventListener('preptoplaced-session-ended', endSession)
    return () => window.removeEventListener('preptoplaced-session-ended', endSession)
  }, [navigate])
  function signIn(user) {
    remember(user)
    // Recreate the application at an authentication boundary, clearing student state.
    window.location.replace(user ? '/app/dashboard' : '/')
  }
  return (
    <Suspense fallback={<div className="screen-state" role="status">Opening PrepToPlaced…</div>}>
      <Routes>
        <Route path="/" element={<Landing />} />
        {['login','register'].map(mode => <Route key={mode} path={'/'+mode}
          element={account ? <Navigate to="/app/dashboard" replace /> :
            <Auth key={mode} mode={mode} expired={expired} signIn={signIn} />} />)}
        <Route path="/app/:page?" element={account ?
          <Workspace account={account} signOut={() => signIn(null)} /> : <Navigate to="/login" replace />} />
        <Route path="*" element={
          <main className="grid min-h-screen place-content-center gap-6 text-center">
            <h1 className="text-3xl font-bold">Page not found</h1>
            <Link className="primary" to="/">Back to PrepToPlaced</Link>
          </main>
        } />
      </Routes>
    </Suspense>
  )
}
