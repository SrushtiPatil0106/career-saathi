import { useEffect, useRef, useState } from 'react'
import {
  ArrowRight, BookOpen, Bot, BriefcaseBusiness, Check, ChevronRight,
  CodeXml, CornerDownLeft, FileText, History, Lightbulb, LockKeyhole,
  MessagesSquare, MessageSquarePlus, RotateCcw, Send, Sparkles, Trash2, Users,
} from 'lucide-react'
import api from '../api/client'
import PracticeTimer from './PracticeTimer'
import './coach.css'

const kinds = [
  ['Technical', CodeXml, 'Reason through a role-specific problem.'],
  ['HR', Users, 'Discuss motivation and teamwork.'],
  ['Résumé', FileText, 'Defend one claim about your work.'],
  ['Project', BriefcaseBusiness, 'Explain design decisions and testing.'],
]
const prompts = [
  'What should I study today?',
  'Which skills am I missing?',
  'Help me prepare for an interview.',
  'How much progress have I made?',
]
const interviewPath = '/coach/interviews'
const generalPath = '/coach/chat'
const sessionsPath = generalPath+'/sessions'
const toolLabels = {
  studySchedule: 'Study schedule',
  roadmapProgress: 'Roadmap progress',
  skillGaps: 'Skill gaps',
  readingsOnly: 'Readings only',
}
const label = source => source === 'GEMINI' ? 'Gemini' : 'Rule-based guidance'
const shortDate = timestamp => new Date(timestamp).toLocaleString('en-IN', {
  day:'numeric', month:'short', year:'numeric', hour:'2-digit', minute:'2-digit',
})

function useCollection(path) {
  const [items, setItems] = useState(null)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    api.get(path, {signal:controller.signal}).then(({data}) => {
      if (!controller.signal.aborted) setItems(data)
    }).catch(err => {
      if (!controller.signal.aborted) setError(err.message)
    })
    return () => controller.abort()
  }, [path, attempt])
  const loading = error ? <div className="panel coach-inline">
    <span role="alert">{error}</span>
    <button className="btn alt" onClick={() => {setError(''); setAttempt(n => n + 1)}}>Retry</button>
  </div> : <div className="panel" role="status">Loading your history…</div>
  return [items, setItems, loading]
}

function Consent({checked, set, disabled=false, children}) {
  return <label className="coach-opt">
    <input type="checkbox" disabled={disabled} checked={checked} onChange={e => set(e.target.checked)} />
    <span>{children} Without a key or if Gemini is unavailable, local rules apply.</span>
  </label>
}

function useAiStatus() {
  const [status, setStatus] = useState(null)
  useEffect(() => {
    const ctrl = new AbortController()
    api.get('/ai/status', {signal:ctrl.signal}).then(({data}) => {
      if (!ctrl.signal.aborted) setStatus(data)
    }).catch(() => { if (!ctrl.signal.aborted) setStatus({unavailable:true}) })
    return () => ctrl.abort()
  }, [])
  return status
}

export function Mentor({plan}) {
  const [sessions, setSessions, loading] = useCollection(sessionsPath)
  const status = useAiStatus()
  const [selected,setSelected] = useState('')
  const [creating,setCreating] = useState(false)
  const [name,setName] = useState('')
  const [working,setWorking] = useState(false)
  const [error,setError] = useState('')
  const [sending,setSending] = useState(false)
  function cancel() {
    setCreating(false)
    setName('')
    setError('')
  }
  async function create(event) {
    event.preventDefault()
    if (working || !name.trim()) return
    setWorking(true)
    setError('')
    try {
      const {data} = await api.post(sessionsPath, {title:name.trim()})
      setSessions(list=>[data,...list])
      setSelected(data.id)
      cancel()
    } catch (err) { setError(err.message) }
    finally { setWorking(false) }
  }
  async function remove() {
    if (!selected || !window.confirm('Delete this conversation and its messages permanently?')) return
    setWorking(true)
    setError('')
    try {
      await api.delete(sessionsPath+'/'+selected)
      setSessions(list=>list.filter(item=>item.id!==selected))
      setSelected('')
      cancel()
    } catch (err) { setError(err.message) }
    finally { setWorking(false) }
  }
  if (!sessions) return loading
  return <section className="coach-area panel">
    <div className="coach-row coach-threads">
      <div className="coach-inline">
        <MessagesSquare size={20} className="accent"/>
        <select aria-label="Mentor conversation" value={selected} disabled={sending || working}
          onChange={e=>{cancel(); setSelected(e.target.value)}}>
          <option value="">General</option>
          {sessions.map(s=><option key={s.id} value={s.id}>{s.title}</option>)}
        </select>
      </div>
      <div className="coach-inline">
        <button className="btn alt" disabled={sending || working} aria-expanded={creating}
          onClick={()=>creating ? cancel() : setCreating(true)}>
          <MessageSquarePlus size={16}/> New chat
        </button>
        {selected && <button className="icon-button" aria-label="Delete conversation"
          disabled={working || sending} onClick={remove}><Trash2 size={17}/></button>}
      </div>
    </div>
    {creating && <form className="coach-thread-form" onSubmit={create}>
      <label className="field">Conversation name
        <input autoFocus required maxLength={60} autoComplete="off" placeholder="e.g. SQL interviews"
          value={name} onChange={e=>setName(e.target.value)} disabled={working}/>
      </label>
      <button className="btn" disabled={working || sending || !name.trim()}>Create chat</button>
      <button type="button" className="btn alt" disabled={working} onClick={cancel}>Cancel</button>
      <p className="coach-caption">Each chat has separate memory. Switching chats discards unsent drafts.</p>
    </form>}
    {error && <p role="alert" className="error">{error}</p>}
    <Conversation key={selected} plan={plan} status={status} setSending={setSending}
      disabled={working || creating} chatPath={selected ? sessionsPath+'/'+selected : generalPath}/>
  </section>
}

function Conversation({plan,status,chatPath,setSending,disabled}) {
  const [messages, setMessages, loading] = useCollection(chatPath)
  const [question, setQuestion] = useState('')
  const [consent, setConsent] = useState(false)
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const log = useRef(null)
  const input = useRef(null)

  useEffect(() => {
    if (log.current) log.current.scrollTop = log.current.scrollHeight
  }, [messages, busy])

  async function ask(e) {
    e.preventDefault()
    if (!question.trim() || busy || disabled) return
    setError('')
    setBusy('ask')
    setSending(true)
    try {
      const { data } = await api.post(chatPath, {question, consent: consent && status?.geminiConfigured === true}, {timeout:50000})
      setMessages(list => [...list.slice(-49),data])
      setQuestion('')
      setConsent(false)
    } catch (err) { setError(err.message) }
    finally { setBusy(''); setSending(false) }
  }

  async function clear() {
    if (!window.confirm('Delete all messages in your mentor conversation?')) return
    setBusy('delete')
    setSending(true)
    setError('')
    try {
      await api.delete(chatPath)
      setMessages([])
      setConsent(false)
    } catch (err) { setError(err.message) }
    finally { setBusy(''); setSending(false) }
  }

  if (!messages) return loading
  return <div>
    <div className="coach-row">
      <div className="coach-inline">
        <span className="coach-icon"><Bot size={24}/></span>
        <div><strong>{plan.selected}</strong>
          <div className="coach-caption"><LockKeyhole size={13}/> Private history · Last 50 replies in this chat</div>
        </div>
      </div>
      {chatPath===generalPath && messages.length > 0 && <button disabled={!!busy || disabled} className="btn alt" onClick={clear}>
        <Trash2 size={16}/> Clear chat
      </button>}
    </div>
    <div ref={log} className="coach-log" role="log" aria-label="Conversation" tabIndex={0}>
      {!messages.length && <div className="coach-welcome">
        <Sparkles size={29} className="accent" />
        <h2>What would you like to work on?</h2>
        <p>I can use your skill gaps, study time and completed tasks to suggest a next step.</p>
        <div className="coach-prompts">
          {prompts.map(text => <button key={text} type="button" onClick={() => {
            setQuestion(text)
            input.current.focus()
          }}>{text} <CornerDownLeft size={15}/></button>)}
        </div>
      </div>}
      {messages.map(m => <div className="coach-pair" key={m.id}>
        <div className="coach-human">{m.question}</div>
        <div className="coach-response">
          <div className="coach-caption"><Bot size={16} /> {label(m.source)} · {shortDate(m.sentAt)}</div>
          <div className="coach-prose">{m.answer}</div>
          {m.retrieval && <div className="coach-method">
            {m.retrieval === 'GEMINI_EMBEDDING' ? 'Gemini semantic search' : 'Local reading search'}
            {toolLabels[m.tool] && <> · Tool used — {toolLabels[m.tool]}</>}
          </div>}
          {m.sources.length > 0 && <div className="coach-reading">
            {m.sources.map(s => <a href={s.url} key={s.url} target="_blank" rel="noopener noreferrer">
              <BookOpen size={14}/>{s.title}</a>)}
          </div>}
        </div>
      </div>)}
      {busy === 'ask' && <div className="coach-caption">Reviewing your plan…</div>}
    </div>
    {error && <p role="alert" className="error">{error}</p>}
    <form onSubmit={ask} className="coach-compose">
      <div className="coach-write">
        <textarea ref={input} value={question} onChange={e=>setQuestion(e.target.value)}
          aria-label="Question for your mentor" rows={2} maxLength={1600} disabled={!!busy}
          placeholder="Ask about your roadmap, projects or placements…"
          onKeyDown={e=>{
            if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
              e.preventDefault()
              e.currentTarget.form.requestSubmit()
            }
          }} />
        <button type="submit" className="btn" disabled={disabled || !question.trim() || !!busy}><Send size={17}/> Send</button>
      </div>
      {status?.geminiConfigured ?
        <Consent checked={consent} set={setConsent}>
          Allow Google Gemini to use this question, career, current topic, readings and up to two earlier approved exchanges from this chat.
          It may read my schedule and next task, recent progress or skill gaps and levels.
          {status.neuralSearch ? ' This includes using Gemini to search readings by meaning.' : ''}
        </Consent> :
        <p className="coach-caption">{!status ? 'Checking mentor settings…' : status.unavailable ?
          'Using local guidance while mentor settings are unavailable.' :
          'Local guidance is active. Add a Gemini API key on the server to enable optional AI replies.'}</p>}
      <div className="coach-caption">
        {status?.readings && <span>{status.readings} readings{status.pgvector && ' · pgvector'} · </span>}
        Keep personal details out of chat.
      </div>
    </form>
  </div>
}

function HistoryPanel({items, activeId, open, remove, busy}) {
  return <section className="panel">
    <div className="coach-inline"><History size={19} className="accent"/><h2>Practice history</h2></div>
    <p className="coach-note">Compare signals across your latest 100 sessions. A full round has 12 available points.</p>
    {!items.length && <p className="coach-empty">Your first round will appear here. You can resume it at any time.</p>}
    <div className="coach-list">
      {items.map(item => <div key={item.id} className={'coach-history '+(activeId===item.id?'coach-active':'')}>
        <button className="coach-open" disabled={busy} onClick={()=>open(item.id)}>
          <span className="coach-row"><b>{item.mode}</b><span className="coach-points">
            {item.completed===3 ? item.points+'/12' : 'Resume · '+item.completed+'/3'} <ChevronRight size={14}/>
          </span></span>
          <span>{item.career}</span>
          <span className="coach-caption">{shortDate(item.startedAt)}</span>
          <span className="coach-meter"><span style={{width:(100*item.points/12)+'%'}}/></span>
        </button>
        <button className="coach-delete" aria-label={'Delete '+item.mode+' interview from '+shortDate(item.startedAt)}
          disabled={busy} onClick={()=>remove(item.id)}><Trash2 size={16}/></button>
      </div>)}
    </div>
  </section>
}

function Result({result}) {
  return <div className="coach-result">
    <p><b>{result.question}</b></p>
    <p className="coach-prose">{result.answer}</p>
    <div className="coach-signals">
      {result.met.map(name => <span className="coach-hit" key={name}><Check size={14}/>{name}</span>)}
      {result.missing.map(name => <span key={name}>Review · {name}</span>)}
    </div>
    <div className="coach-advice">
      <strong>{label(result.source)}</strong>
      <p className="coach-prose">{result.guidance}</p>
    </div>
    <b>Example approach</b>
    <p>{result.example}</p>
  </div>
}

export function Interview({plan,go,practiceProject='',practiceBullet=null}) {
  const [history, setHistory, loading] = useCollection(interviewPath)
  const status = useAiStatus()
  const available = status?.geminiConfigured === true
  const [mode, setMode] = useState(practiceBullet!==null?'Résumé':practiceProject?'Project':'Technical')
  const [detail, setDetail] = useState(practiceBullet || practiceProject)
  const [proposed, setProposed] = useState(Boolean(practiceProject))
  const [questionConsent, setQuestionConsent] = useState(false)
  const [reply, setReply] = useState('')
  const [consent, setConsent] = useState(false)
  const [attempt, setAttempt] = useState(null)
  const [review, setReview] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const top = useRef(null)
  const needsDetail = mode==='Project' || mode==='Résumé'
  const session = attempt?.session
  const q = attempt?.question
  const last = attempt?.answers.at(-1)

  const proposal = mode==='Project' && proposed
  const prefix = proposal ? 'Proposed project: ' : ''
  const heading = useRef(null)
  useEffect(() => {
    if (!attempt || !heading.current) return
    heading.current.focus({preventScroll:true})
    top.current?.scrollIntoView?.({block:'start'})
  },[attempt,review])

  function reset() {
    setProposed(false)
    setQuestionConsent(false)
    setReply('')
    setDetail('')
    setConsent(false)
    setAttempt(null)
    setReview(false)
    setError('')
  }
  async function run(action, showResult=false) {
    setBusy(true)
    setError('')
    try {
      const {data} = await action()
      setReply('')
      setDetail('')
      setConsent(false)
      setQuestionConsent(false)
      setReview(showResult)
      setAttempt(data)
      setHistory(items => [data.session,...items.filter(x=>x.id!==data.session.id)]
        .sort((a,b)=>b.startedAt.localeCompare(a.startedAt)).slice(0,100))

    } catch (err) { setError(err.message) }
    finally { setBusy(false) }
  }
  function begin(event) {
    event.preventDefault()
    if (busy) return
    run(()=>api.post(interviewPath,{
      mode,detail:needsDetail?prefix+detail.trim():'',consent:available && questionConsent,
    }))
  }
  function send(event) {
    event.preventDefault()
    if (busy) return
    run(()=>api.post(interviewPath+'/'+session.id+'/answers',{
      turnNo:session.completed+1,answer:reply,consent:available && consent,
    }),true)
  }
  async function remove(id) {
    if (!window.confirm('Delete this interview and all its answers?')) return
    setBusy(true)
    setError('')
    try {
      await api.delete(interviewPath+'/'+id)
      setHistory(items => items.filter(item => item.id !== id))
      if (id===session?.id) reset()
    } catch (err) { setError(err.message) }
    finally { setBusy(false) }
  }

  if (!history) return loading
  return <div className="coach-area coach-columns">
    <div ref={top} className="coach-work">
      {error && <p role="alert" className="error">{error}</p>}
      {!attempt && <form onSubmit={begin} className="panel">
        <div className="coach-inline"><MessagesSquare className="accent" size={21}/><h2>Choose a practice round</h2></div>
        <p className="coach-note">{plan.selected} · Three questions, one at a time. Get feedback after each answer.</p>
        <div className="coach-options" role="group" aria-label="Interview type">
          {kinds.map(([name,Icon,hint])=><button type="button" key={name} aria-pressed={name===mode}
            onClick={()=>{
              if (name===mode) return
              setMode(name);setDetail('');setQuestionConsent(false);setProposed(false)
            }} disabled={busy}>
            <Icon size={22}/><strong>{name}</strong><span>{hint}</span>
          </button>)}
        </div>
        {mode==='Project' && <label className="coach-opt">
          <input type="checkbox" checked={proposed} disabled={busy}
            onChange={e=>{setProposed(e.target.checked);setQuestionConsent(false);setDetail(d=>d.slice(0,382))}}/>
          <span>This project is a proposal. Ask how I would build it.</span>
        </label>}
        {mode==='Résumé' && <p className="coach-note">Review the wording and remove personal details. Starting stores this bullet in your encrypted interview history. Delete the round to remove it.</p>}
        {needsDetail && <label className="field">
          {mode==='Résumé'?'One résumé bullet':'Project name and a short description'}
          <textarea rows={3} minLength={5} maxLength={400-prefix.length} required value={detail} disabled={busy}
            placeholder="Use your own work. Leave out names and contact details."
            onChange={e=>{setDetail(e.target.value);setQuestionConsent(false)}} />
        </label>}
        <div className="coach-tip"><Lightbulb size={19}/><p>Each answer earns up to four points for keywords in the rubric. Check technical accuracy against the example after you answer.</p></div>
        {available ? <Consent checked={questionConsent} set={setQuestionConsent} disabled={busy}>
          Let Google Gemini write this round’s questions using my career, next skill, practice level, interview type,
          sample questions and rubric headings{needsDetail ? ' and the text I entered above' : ''}.
          I’ll decide separately whether to share each answer.
        </Consent> : status && <p className="coach-note">Using the local question bank. New rounds rotate through practice scenarios.</p>}
        <button className="btn" disabled={busy || needsDetail && detail.trim().length<5}>
          {busy?'Opening…':'Start interview'} <ArrowRight size={17}/>
        </button>
      </form>}
      {attempt && <div className="panel">
        <div className="coach-row">
          <strong className="accent">{session.mode} · {session.career}</strong>
          <button type="button" className="btn alt" onClick={reset} disabled={busy}><RotateCcw size={15}/> New round</button>
        </div>
        <div className="coach-method">{attempt.questionSource==='GEMINI' ? 'Questions by Gemini' : 'Questions from the local bank'}</div>
        <div className="coach-steps" aria-label={session.completed+' of 3 questions answered'} role="group">
          {[0,1,2].map(i=><span key={i} className={i<session.completed?'finished':i===session.completed && !review?'active':''}/>)}
        </div>
        {q && !review && <form onSubmit={send} key={session.id+'-'+session.completed}>
          <div className="coach-caption">Question {session.completed+1} of 3 · {q.topic}</div>
          <h2 className="coach-question" ref={heading} tabIndex={-1}>{q.prompt}</h2>
          <PracticeTimer/>
          <details className="coach-rubric">
            <summary>View scoring rubric</summary>
            <p>One point per row for using any listed word or phrase. Use these ideas in context and explain your reasoning.</p>
            {q.criteria.map(c=><p key={c.name}><b>{c.name}</b> · {c.words.split('|').join(', ')}</p>)}
          </details>
          <label className="field">Your answer
            <textarea value={reply} onChange={e=>{setReply(e.target.value);setConsent(false)}}
              rows={6} maxLength={3000} placeholder="Walk through the situation and explain your reasoning…" required disabled={busy}/>
          </label>
          {available ? <Consent checked={consent} set={setConsent} disabled={busy}>Allow Google Gemini to review this question, including any résumé or project excerpt shown, my role, a sample answer and this answer for optional feedback.</Consent> :
            <p className="coach-note">Local feedback · Your answer stays on this server.</p>}
          <button type="submit" className="btn" disabled={busy || !reply.trim()}>{busy?'Reviewing…':'Submit answer'} <Send size={16}/></button>
        </form>}
        {review && q && <div>
          <h3 ref={heading} tabIndex={-1}>{last.topic} · {last.met.length}/4 signals</h3>
          <Result result={last}/>
          <button type="button" className="btn" onClick={()=>setReview(false)}>Next question <ArrowRight size={16}/></button>
        </div>}
        {!q && <section className="coach-summary">
          <h2 ref={heading} tabIndex={-1}>Round complete · {session.points}/12</h2>
          <p>These points reflect keyword coverage only. Use the feedback to prepare your next attempt.</p>
          <div className="coach-tip"><Lightbulb size={18}/><p>{attempt.answers.some(a=>a.missing.length)
            ? 'Revisit '+attempt.answers.filter(a=>a.missing.length).map(a=>a.topic+' ('+a.missing.join(', ')+')').join(' · ')
            : 'All signals detected. Check your examples for accuracy and practise answering aloud.'}</p></div>
          <button type="button" className="text-link" onClick={()=>go('insights')}>Compare practice results <ArrowRight size={15}/></button>
        </section>}
        {attempt.answers.length>0 && !(q && review) && <div>
          <h3>Reviewed answers</h3>
          {attempt.answers.map((result,i)=><details key={session.id+'-'+i} open={!q && i===2}>
            <summary>{i+1}. {result.topic} · {result.met.length}/4</summary>
            <Result result={result}/>
          </details>)}
        </div>}
      </div>}
    </div>
    <HistoryPanel items={history} activeId={session?.id} open={id=>run(()=>api.get(interviewPath+'/'+id))}
      remove={remove} busy={busy} />
  </div>
}
