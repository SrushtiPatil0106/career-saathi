import { lazy, Suspense, useEffect, useRef, useState } from 'react'
import { useNavigate, useParams, Navigate } from 'react-router-dom'
import { LayoutDashboard, Compass, ChartNoAxesColumn, ChartSpline, Route, FileText, BriefcaseBusiness,
  FolderKanban, Mic, MessagesSquare, Settings, LogOut, PanelLeftClose, PanelLeftOpen,
  Moon, Sun, Menu, X, Download, Trash2 } from 'lucide-react'
import { Onboarding, Profile, Careers, Gaps, Roadmap } from '../planner'
import Quiz from '../Quiz'
import Dashboard from './Dashboard'
import Insights from '../insights'
import api from '../api/client'
import { Brand } from '../components/Header'

// Defer the document and coaching bundles until a student needs those tools.
const placement = name => lazy(() => import('../placement').then(m => ({default:m[name]})))
const coaching = name => lazy(() => import('../coach').then(m => ({default:m[name]})))
const pages = {
  dashboard: ['Dashboard', LayoutDashboard, Dashboard, 'My learning'],
  careers: ['Career explorer', Compass, Careers],
  gaps: ['Skill gaps', ChartNoAxesColumn, Gaps],
  roadmap: ['My roadmap', Route, Roadmap],
  insights: ['Study insights', ChartSpline, Insights],
  resume: ['Résumé analyser', FileText, placement('Resume'), 'Placement prep'],
  jobs: ['Job analyser', BriefcaseBusiness, placement('Jobs')],
  projects: ['Projects', FolderKanban, placement('Projects')],
  interview: ['Mock interview', Mic, coaching('Interview')],
  mentor: ['Career mentor', MessagesSquare, coaching('Mentor')],
  profile: ['Profile & settings', Settings, Profile, 'Account'],
}
function RemoveAccount({signOut,account}) {
  const [error,setError]=useState('')
  const [busy,setBusy]=useState(false)
  async function remove(event) {
    event.preventDefault()
    if (!window.confirm('Permanently delete your account and all your saved work?')) return
    setBusy(true)
    try {
      await api.delete('/me',{data:{password:new FormData(event.currentTarget).get('password')}})
      signOut()
    } catch(e) { setError(e.message) }
    finally { setBusy(false) }
  }
  return <details className="panel mt-6 max-w-[900px]">
    <summary className="!p-0">Account · {account.email}</summary>
    <p className="mt-3">Deleting your account permanently removes your profile, study plans, activity and private history.</p>
    <form onSubmit={remove} className="flex flex-wrap items-end gap-4">
      <label className="field">Confirm password<input required type="password" autoComplete="current-password" name="password"/></label>
      <button className="btn danger" disabled={busy}><Trash2 size={16}/> Delete my account</button>
    </form>
    {error && <div className="error mt-3" role="alert">{error}</div>}
  </details>
}

export default function Workspace({account,signOut}) {
  const [plan,setPlan]=useState(null)
  const [error,setError]=useState('')
  const [retry,setRetry]=useState(0)
  const [open,setOpen]=useState(false)
  const [mini,setMini]=useState(false)
  const [dark,setDark]=useState(()=>localStorage.getItem('theme')==='dark')
  const [leaving,setLeaving]=useState(false)
  const {page='dashboard'}=useParams()
  const navigate=useNavigate()
  const drawer=useRef(null)
  // Keep the project draft in memory only. Do not put personal text in URLs or browser history.
  const [practiceBullet,setPracticeBullet]=useState(null)
  const [practiceProject,setPracticeProject]=useState('')
  useEffect(()=>{
    document.documentElement.dataset.theme=dark?'dark':'light'
    localStorage.setItem('theme',dark?'dark':'light')
  },[dark])
  useEffect(()=>{
    const ctrl=new AbortController()
    api.get('/plan',{signal:ctrl.signal}).then(r=>setPlan(r.data))
      .catch(e=>{if(!ctrl.signal.aborted)setError(e.message)})
    return ()=>ctrl.abort()
  },[retry])
  useEffect(()=>{
    if(page!=='interview') { setPracticeProject(''); setPracticeBullet(null) }
    window.scrollTo(0,0)
    setOpen(false)
  },[page])
  useEffect(()=>{
    if (!drawer.current) return
    if(open) drawer.current.showModal()
    else drawer.current.close()
  },[open])

  function go(target, options) {
    setOpen(false)
    if (target==='interview' && typeof options?.bullet==='string') {
      setPracticeBullet(options.bullet.trim().slice(0,400))
    }
    if (target==='interview' && typeof options?.project==='string') {
      setPracticeProject(options.project.trim().slice(0,375))
    }
    navigate('/app/'+target)
  }
  async function update(method,path,body){
    const {data}=await api.request({method,url:path,data:body})
    setPlan(data)
    return data
  }
  async function logout(){
    setLeaving(true)
    try {await api.post('/auth/logout');signOut()}
    catch(e) { setOpen(false);setError('Could not sign out. '+e.message) }
    finally {setLeaving(false)}
  }
  const theme=<button className="icon-button" onClick={()=>setDark(!dark)}
    aria-label={dark?'Switch to light mode':'Switch to dark mode'}>{dark?<Sun size={20}/>:<Moon size={20}/>}</button>
  const props={plan,go,update,practiceProject,practiceBullet}
  if(!plan) return <main className="screen-state" role="status">
    {error?<><p className="error">{error}</p><button className="btn" onClick={()=>{setError('');setRetry(retry+1)}}>Try again</button></>:'Loading your study plan…'}
  </main>
  if(!plan.profile) return <div className="onboard-bg">
    <div className="wrap flex items-center justify-between py-5"><Brand/>
      <div className="flex gap-2 items-center">{theme}<button className="text-link" onClick={logout}>Sign out</button></div>
    </div>
    {error && <div role="alert" className="error">{error}</div>}
    <main className="mx-auto p-4"><Onboarding {...props}/></main>
  </div>
  if(!Object.hasOwn(pages,page)) return <Navigate to="/app/dashboard" replace/>
  const [title,,Page]=pages[page]
  function links(compact=false){
    return <>
      {Object.entries(pages).map(([id,[name,Icon,,group]])=>
        <div key={id}>
          {group && <div className="rail-label">{compact?'':group}</div>}
          <button aria-label={name} title={name} className="rail-link" aria-current={id===page?'page':undefined} onClick={()=>go(id)}>
            <Icon size={19}/>{!compact && name}
          </button>
        </div>
      )}
      <a className="rail-link" aria-label="Downloads and guide" href="/guide/index.html" title="Downloads and guide">
        <Download size={19}/>{!compact && 'Downloads & guide'}</a>
      <button className="rail-link mt-auto" disabled={leaving} aria-label="Sign out" title="Sign out" onClick={logout}>
        <LogOut size={19}/>{!compact && 'Sign out'}</button>
    </>
  }
  return <div className={'desk '+(mini?'is-mini':'')}>
    <a className="skip" href="#desk-main">Skip to content</a>
    <aside className="rail" aria-label="Student navigation">
      {mini?<a href="/" aria-label="Home"><img className="mx-auto my-3" src="/mark.svg" alt="" width="37"/></a>:<Brand/>}
      {links(mini)}
    </aside>
    <dialog className="drawer" ref={drawer} onClose={()=>setOpen(false)}>
      <div className="flex items-center justify-between"><Brand/>
        <button className="icon-button" onClick={()=>setOpen(false)} aria-label="Close menu"><X size={19}/></button></div>
      {links()}
    </dialog>
    <div className="min-w-0">
      <div className="desk-bar">
        <button className="icon-button wide-toggle" aria-label={mini?'Expand sidebar':'Collapse sidebar'} onClick={()=>setMini(!mini)}>
          {mini?<PanelLeftOpen size={20}/>:<PanelLeftClose size={20}/>}</button>
        <button className="icon-button narrow-toggle" aria-label="Open menu" onClick={()=>setOpen(true)}><Menu size={21}/></button>
        <h1>{title}</h1>
        {theme}
        <button className="avatar" title="My profile" aria-label="Open my profile" onClick={()=>go('profile')}>
          {plan.profile.fullName.trim().split(/\s+/).slice(0,2).map(word=>word[0]).join('').toUpperCase()}</button>
      </div>
      <main id="desk-main" className="desk-main" key={page}>
        {error && <div role="alert" className="error mb-4">{error}</div>}
        <Suspense fallback={<div role="status">Opening {title}…</div>}>
          <Page {...props}/>
        </Suspense>
        {page==='gaps' && <div className="mt-6"><Quiz {...props}/></div>}
        {page==='profile' && <RemoveAccount signOut={signOut} account={account}/>}
      </main>
    </div>
  </div>
}
