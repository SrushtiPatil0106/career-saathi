import { useState, useRef } from 'react'
import { ArrowRight, BookOpen, Clock3, Plus, X, ChevronRight, Check, Flag, ListChecks, TrendingUp, Compass } from 'lucide-react'
import { BarChart, Bar, XAxis, YAxis, ResponsiveContainer, Tooltip, CartesianGrid, Cell } from 'recharts'
import { duration, formatDay, indiaToday } from '../planner/common'
import { studySessions, pendingTime } from '../planner/sessions'

function StudyLog({plan,update}) {
  const dialog=useRef(null)
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  async function save(e) {
    e.preventDefault()
    setBusy(true)
    try {
      const minutes=Number(new FormData(e.currentTarget).get('minutes'))
      await update('post','/activity',{minutes})
      dialog.current.close()
    } catch(e) {setError(e.message)}
    finally{setBusy(false)}
  }
  return <>
    <button className="btn alt" onClick={()=>{setError('');dialog.current.showModal()}}><Plus size={17}/> Log time</button>
    <dialog ref={dialog} aria-labelledby="log-title" className="study-log">
      <button className="icon-button absolute top-3 right-3" onClick={()=>dialog.current.close()} aria-label="Close"><X size={18}/></button>
      <h2 id="log-title">Log study time</h2>
      <p>Record other study time here. Minutes saved in My roadmap are already included.</p>
      <form onSubmit={save} className="grid gap-4 mt-5">
        <label className="field">Minutes studied<input name="minutes" type="number" required defaultValue="30" min={1} max={1440}/></label>
        {error && <div className="error" role="alert">{error}</div>}
        <button className="btn" disabled={busy}>{busy?'Saving…':'Save study time'}</button>
      </form>
    </dialog>
  </>
}

function Weekly({plan,update}) {
  const total=plan.week.reduce((n,d)=>n+d.minutes,0)
  const chart=plan.week.map(d=>({...d,label:formatDay(d.date,{weekday:'short'})}))
  return <section className="panel">
    <div className="db-line"><h2>Study activity</h2><StudyLog plan={plan} update={update}/></div>
    <p className="db-note"><b>{duration(total)}</b> logged over the past 7 days</p>
    <div className="mt-5 h-44 min-w-0" role="img" aria-label={chart.map(d=>d.label+' '+d.minutes+' minutes').join(', ')}>
      <ResponsiveContainer width="100%" height="100%" minWidth={1}>
        <BarChart data={chart} margin={{top:8,right:3,left:-20,bottom:0}}>
          <CartesianGrid stroke="var(--line)" strokeDasharray="4 4" vertical={false}/>
          <XAxis dataKey="label" interval={0} axisLine={false} tickLine={false} tick={{fontSize:11,fill:'var(--secondary)'}} dy={5}/>
          <YAxis axisLine={false} tickLine={false} allowDecimals={false} tick={{fontSize:10,fill:'var(--secondary)'}} domain={[0,m=>Math.max(m,plan.profile.dailyMinutes)]}/>
          <Tooltip cursor={{fill:'var(--panel)'}} contentStyle={{borderRadius:14,border:'1px solid var(--line)',background:'var(--surface)'}} formatter={value=>[value+' min','Studied']}/>
          <Bar dataKey="minutes" fill="var(--accent)" radius={[6,6,0,0]} maxBarSize={30} isAnimationActive={false}>
            {chart.map((d,i)=><Cell key={d.date} fill={i===6?'var(--accent)':'#b4a4fa'}/>)}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
    <p className="db-note">{!total?'Use Log time to add your first session.':duration(plan.week.at(-1).minutes)+' of your '+duration(plan.profile.dailyMinutes)+' daily goal today.'}</p>
  </section>
}

function Metric({icon:Icon, label, value, caption, tone, onClick}){
  return <button className="panel metric" onClick={onClick}>
    <div className="db-line"><span className={'icon-box '+tone}><Icon size={21}/></span><ChevronRight size={17} className="secondary"/></div>
    <div className="metric-value">{value}</div><strong>{label}</strong>
    <p className="db-note">{caption}</p>
  </button>
}

export default function Dashboard({plan,go,update}) {
  const {profile,selected,careers,tasks,nextId,week,finish,warning,progress}=plan
  const role=careers.find(r=>r.name===selected)
  const next=tasks.find(t=>t.id===nextId)
  const today=indiaToday()
  const daily=studySessions(tasks).filter(t=>t.date===today).sort((a,b)=>Number(a.completed)-Number(b.completed))
  const pending=tasks.filter(t=>!t.completed)
  const gaps=[...role.learning,...role.missing]
  const milestones=pending.filter(t=>t.date && /project|revision|review/i.test(t.kind)).slice(0,3)
  const [busy,setBusy]=useState(false)
  const [error,setError]=useState('')
  async function mark(task){
    setBusy(true); setError('')
    try {await update('put','/tasks/'+task.id,{completed:true})}
    catch(e){setError(e.message)}
    finally{setBusy(false)}
  }
  return <div className="db-grid">
    <div className="db-line db-greeting">
      <div><h2>Welcome, {profile.fullName.trim().split(/\s+/)[0]}!</h2>
        <p>Here’s your learning plan for {formatDay(today,{weekday:'long',day:'numeric',month:'long'})}.</p></div>
      <button className="btn alt" onClick={()=>go('careers')}><Compass size={18}/> Explore paths</button>
    </div>
    <section className="path-banner">
      <div>
        <div className="eyeline">Current career path</div>
        <h2>{selected}</h2>
        <p>{next?'Next up · '+next.title:!pending.length?'You’re all caught up. Try a mock interview.':profile.paused?'Your schedule is paused.':'You have no more tasks scheduled today.'}</p>
        <button onClick={()=>go(!pending.length?'interview':profile.paused?'profile':'roadmap')}>
          {!pending.length?'Practise an interview':profile.paused?'Edit study schedule':'Open my roadmap'} <ArrowRight size={16}/></button>
      </div>
      <svg className="banner-art" aria-hidden="true" viewBox="0 0 360 200" fill="none">
        <circle cx="205" cy="105" r="96" fill="#fff" opacity=".09"/>
        <circle cx="207" cy="112" r="128" stroke="#fff" opacity=".18"/>
        <path d="M-8 205 108 76 176 152 244 91 397 235" fill="#9c83fd"/>
        <path d="M28 203 83 133 130 174 231 59 369 194 381 210" fill="#d2caff"/>
        <path d="m231 59 3 38-14 4 17 30-26 12 35 61H94z" fill="#edeaff"/>
        <path d="M231 60V13" stroke="#292046" strokeWidth="5" strokeLinecap="round"/>
        <path d="M234 13q16 9 48 2l-10 13 10 13q-32 6-48-2" fill="#ffc641"/>
        <path d="M135 208C143 156 223 181 192 144S213 110 227 76" stroke="#7052e4" strokeWidth="4" strokeDasharray="6 6" strokeLinecap="round"/>
        <circle cx="192" cy="144" r="7" fill="#5f38e8" stroke="white" strokeWidth="4"/>
        <path d="M73 65h-27a8 8 0 1 1 4-15 15 15 0 0 1 29-2 9 9 0 1 1 0 17M282 92h-16a6 6 0 1 1 4-10 11 11 0 0 1 21-2 7 7 0 1 1 0 12" fill="white" opacity=".82"/>
        <path d="m144 21 4 10 10 4-10 4-4 10-4-10-10-4 10-4zM315 107l3 7 7 3-7 3-3 7-3-7-7-3 7-3z" fill="#ffd36a"/>
      </svg>
    </section>
    {warning && <div className="notice">{warning}</div>}
    <div className="db-metrics">
      <Metric icon={TrendingUp} tone="purple" label="Skill coverage" value={role.coverage+'%'} caption={role.learned.length+' of '+Object.keys(role.required).length+' requirements met'} onClick={()=>go('gaps')}/>
      <Metric icon={ListChecks} tone="green" label="Roadmap progress" value={tasks.length?progress+'%':'—'} caption={tasks.length?(tasks.length-pending.length)+' of '+tasks.length+' tasks complete':'No catch-up tasks'} onClick={()=>go('roadmap')}/>
      <Metric icon={Clock3} tone="blue" label="Studied today" value={duration(week.at(-1).minutes)} caption={duration(profile.dailyMinutes)+' daily target'} onClick={()=>go('profile')}/>
      <Metric icon={Flag} tone="orange" label="Estimated finish" value={finish?formatDay(finish,{day:'numeric',month:'short'}):profile.paused?'Paused':'Done'} caption={'Target · '+formatDay(profile.targetDate)} onClick={()=>go('roadmap')}/>
    </div>
    <div className="db-duo">
      <section className="panel">
        <div className="db-line"><h2>Today’s tasks</h2><button className="text-link" onClick={()=>go('roadmap')}>View plan <ArrowRight size={15}/></button></div>
        {pendingTime(daily)>0 && <p className="db-note">{duration(pendingTime(daily))} planned for the rest of today</p>}
        {!daily.length && <p className="mt-5">{pending.length?'No tasks today. Check your schedule for the next study day.':'All caught up. Explore a project to apply your skills.'}</p>}
        {daily.slice(0,5).map(t=><div key={t.id} className="study-row">
          <button className={'tick '+(t.completed?'done':'')} disabled={!t.ready || busy} aria-label={'Complete '+t.title} onClick={()=>mark(t)}>
            {t.completed && <Check size={13}/>}</button>
          <div className="grow"><b className={t.completed?'line-through':''}>{t.title}</b>
            <p className="db-note">{t.kind} · {t.completed?'Done':duration(t.sessionMinutes)}{t.parts>1?' today · '+duration(t.remainingMinutes)+' left on task':''}{!t.ready&&!t.completed?' · Locked':''}</p></div>
          <a href={t.url} target="_blank" rel="noreferrer" className="icon-button accent shrink-0" aria-label={'Study '+t.skill}><BookOpen size={18}/></a>
        </div>)}
        {daily.length>5 && <button className="text-link" onClick={()=>go('roadmap')}>See all {daily.length} tasks</button>}
        {error && <div role="alert" className="error">{error}</div>}
        <p className="db-note">Use My roadmap to log a study session. Checking a box only marks a task complete.</p>
      </section>
      <Weekly plan={plan} update={update}/>
      <section className="panel">
        <h2>Skills to work on</h2>
        <div className="flex flex-wrap gap-2 my-4">{gaps.length?gaps.map(s=><span key={s} className="skill-pill">{s}</span>):<p>All current requirements met.</p>}</div>
        <button className="text-link" onClick={()=>go('gaps')}>Check your skills <ArrowRight size={16}/></button>
      </section>
      <section className="panel"><h2>Upcoming milestones</h2>
        {milestones.length?milestones.map(t=><div key={t.id} className="study-row"><Flag size={16} className="accent shrink-0"/><b className="grow">{t.skill} · {t.kind}</b><span>{formatDay(t.sessions?.at(-1)?.date||t.date,{day:'numeric',month:'short'})}</span></div>):<p className="mt-4">No upcoming milestones scheduled.</p>}
      </section>
    </div>
  </div>
}
