import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, Eye, EyeOff, ShieldCheck } from 'lucide-react'
import { Brand } from '../components/Header'
import api from '../api/client'

export default function Auth({mode, signIn, expired}) {
  const register = mode === 'register'
  const [show, setShow] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      const data = Object.fromEntries(new FormData(e.currentTarget))
      signIn((await api.post('/auth/'+mode, data)).data)
    } catch (err) { setError(err.message) }
    finally { setBusy(false) }
  }
  return <main className="auth-surface">
    <div className="auth-pair">
      <div className="intro-art">
        <img src="/student.png" alt="" />
        <h2>One goal, one day at a time.</h2>
        <p>From your first skill to your next interview.</p>
      </div>
      <div className="auth-main">
        <Brand />
        <h1>{register ? 'Create your account' : 'Welcome back'}</h1>
        <p>{register ? 'Build a study plan around your college schedule.' : 'Sign in to continue with your learning plan.'}</p>
        <form onSubmit={submit} className="grid gap-5 mt-7">
          <label className="field">Email address
            <input type="email" name="email" autoComplete="email" required maxLength={254} placeholder="you@example.com" />
          </label>
          <div className="relative">
            <label className="field">Password
              <input name="password" style={{paddingRight:50}} type={show?'text':'password'} minLength={8} maxLength={72}
                required autoComplete={register?'new-password':'current-password'} placeholder="At least 8 characters" />
            </label>
            <button className="icon-button absolute bottom-0.5 right-1" type="button" onClick={()=>setShow(!show)}
              aria-label={show?'Hide password':'Show password'}>{show?<EyeOff size={18}/>:<Eye size={18}/>}</button>
          </div>
          {error ? <div className="error" role="alert">{error}</div> :
            expired && !register && <p className="notice">Session expired. Please sign in again.</p>}
          <button className="btn" type="submit" disabled={busy}>
            {busy?'Please wait…':register?'Create account':'Sign in'} <ArrowRight size={18} />
          </button>
        </form>
        <p className="mt-6 text-sm">{register?'Have an account? ':'New to PrepToPlaced? '}
          <Link className="accent font-bold" to={register?'/login':'/register'}>{register?'Sign in':'Create an account'}</Link>
        </p>
        <p className="text-xs mt-7 flex items-start gap-2"><ShieldCheck size={17} className="shrink-0" />
          Your account is saved on this server. Use sample details when trying the cloud preview.</p>
      </div>
    </div>
  </main>
}
